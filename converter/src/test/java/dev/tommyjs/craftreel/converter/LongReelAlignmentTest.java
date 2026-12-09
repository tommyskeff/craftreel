package dev.tommyjs.craftreel.converter;

import dev.tommyjs.arcade.mcv.mappings.ConversionReport;
import dev.tommyjs.craftreel.converter.data.PacketEventsRuntime;
import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.entity.EntityPose;
import dev.tommyjs.craftreel.protocol.entity.EntityPoseDelta;
import dev.tommyjs.craftreel.protocol.entity.EntityPresence;
import dev.tommyjs.craftreel.protocol.entity.PlayerMeta;
import dev.tommyjs.reel.recorder.EntityRecorder;
import dev.tommyjs.reel.recorder.ReelRecorder;
import dev.tommyjs.reel.replay.ReplayCursor;
import dev.tommyjs.reel.replay.update.EntityUpdate;
import dev.tommyjs.reel.replay.update.TrackUpdate;
import dev.tommyjs.reel.storage.writer.LayerStrategy;
import dev.tommyjs.reel.track.TrackRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LongReelAlignmentTest {

    static final long TOTAL = 32000;
    static final UUID A = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    static final UUID B = UUID.fromString("00000000-0000-0000-0000-00000000000b");

    @TempDir
    Path dir;

    static void write(Path file, TrackRegistry registry, boolean meta) throws Exception {
        PacketEventsRuntime.start();
        try (ReelRecorder recorder = ReelRecorder.builder().setTrackRegistry(registry)
            .setSegmentLength(2400).setWriter(w -> w.setFile(file).setLayerStrategy(new LayerStrategy(new long[]{1, 16, 256}))).build()) {
            if (meta) {
                recorder.createEntity(CraftReelProtocol.Entities.RECORDING)
                    .recordState(CraftReelProtocol.Tracks.RECORDING_META, MinecraftVersion.V1_8.recordingMeta());
            }
            EntityRecorder a = player(recorder, A);
            EntityRecorder b = null;
            for (long frame = 1; frame < TOTAL; frame++) {
                recorder.advanceFrame();
                boolean idle = frame >= 1500 && frame < 2300;
                if (!idle) {
                    a.recordDelta(CraftReelProtocol.Tracks.ENTITY_POSE,
                        new EntityPoseDelta(0.1, (frame % 7) * 0.01, -0.05, 1, 0, 1));
                }
                if (frame == 1000 || frame == 4100) {
                    b = player(recorder, B);
                }
                if (b != null && !idle) {
                    b.recordDelta(CraftReelProtocol.Tracks.ENTITY_POSE, new EntityPoseDelta(-0.2, 0, 0.3, 2, 1, 2));
                }
                if (frame == 3000 || frame == 5000) {
                    b.close();
                    b = null;
                }
            }
        }
    }

    static EntityRecorder player(ReelRecorder recorder, UUID id) {
        EntityRecorder player = recorder.createEntity(CraftReelProtocol.Entities.PLAYER);
        player.recordState(CraftReelProtocol.Tracks.PLAYER_META,
            new PlayerMeta(id, TestReels.WORLD_ID, id, "p", null, null));
        player.recordState(CraftReelProtocol.Tracks.ENTITY_POSE, new EntityPose(0.5, 65, 0.5, 0, 0, 0));
        player.recordState(CraftReelProtocol.Tracks.ENTITY_PRESENCE, new EntityPresence(true));
        return player;
    }

    /** Frame by frame, the pose of every live player, keyed by UUID. */
    static List<Map<UUID, EntityPose>> poses(Path file, TrackRegistry registry) {
        List<Map<UUID, EntityPose>> frames = new ArrayList<>();
        Map<Long, UUID> ids = new HashMap<>();
        Map<Long, EntityPose> live = new HashMap<>();
        try (ReplayCursor cursor = ReplayCursor.fromFile(file, registry)) {
            cursor.addListener(update -> {
                for (EntityUpdate entity : update.getEntities()) {
                    for (TrackUpdate<PlayerMeta, Void> s : entity.getUpdatesFor(CraftReelProtocol.Tracks.PLAYER_META)) {
                        if (s instanceof TrackUpdate.Snapshot<PlayerMeta, Void> snap) ids.put(entity.getEntityId(), snap.state().id());
                    }
                    for (TrackUpdate<EntityPose, EntityPoseDelta> s : entity.getUpdatesFor(CraftReelProtocol.Tracks.ENTITY_POSE)) {
                        EntityPose now = live.get(entity.getEntityId());
                        if (s instanceof TrackUpdate.Snapshot<EntityPose, EntityPoseDelta> snap) now = snap.state();
                        else if (s instanceof TrackUpdate.Delta<EntityPose, EntityPoseDelta> d) now = apply(now, d.delta());
                        live.put(entity.getEntityId(), now);
                    }
                }
                for (long removed : update.getRemoved()) {
                    live.remove(removed);
                }
            });
            for (long frame = 0; frame < cursor.totalFrames(); frame++) {
                cursor.seek(frame);
                Map<UUID, EntityPose> snapshot = new TreeMap<>();
                live.forEach((id, pose) -> snapshot.put(ids.get(id), round(pose)));
                frames.add(snapshot);
            }
        }
        return frames;
    }

    static EntityPose apply(EntityPose p, EntityPoseDelta d) {
        return new EntityPose(p.x() + d.dx(), p.y() + d.dy(), p.z() + d.dz(), p.yaw() + d.dyaw(),
            p.pitch() + d.dpitch(), p.headYaw() + d.dheadYaw());
    }

    static EntityPose round(EntityPose p) {
        return new EntityPose(Math.round(p.x() * 1000) / 1000.0, Math.round(p.y() * 1000) / 1000.0,
            Math.round(p.z() * 1000) / 1000.0, Math.round(p.yaw()), Math.round(p.pitch()), Math.round(p.headYaw()));
    }

    static void check(Path source, TrackRegistry sourceRegistry, Path converted) {
        List<Map<UUID, EntityPose>> expected = poses(source, sourceRegistry);
        List<Map<UUID, EntityPose>> actual = poses(converted, ReelRegistries.DEFAULT.current());
        assertEquals(expected.size(), actual.size(), "frame count");
        for (int frame = 0; frame < expected.size(); frame++) {
            assertEquals(expected.get(frame), actual.get(frame), "frame " + frame);
        }
    }

    @Test
    void legacy09To18() throws Exception {
        Path in = dir.resolve("in.reel");
        Path out = dir.resolve("out.reel");
        write(in, ReelRegistries.DEFAULT.legacy(), false);
        new ReelConverter(MinecraftVersion.V1_8, new ConversionReport()).convert(in, out);
        check(in, ReelRegistries.DEFAULT.legacy(), out);
    }

    @Test
    void legacy09To26() throws Exception {
        Path in = dir.resolve("in.reel");
        Path out = dir.resolve("out.reel");
        write(in, ReelRegistries.DEFAULT.legacy(), false);
        new ReelConverter(MinecraftVersion.V26_3, new ConversionReport()).convert(in, out);
        check(in, ReelRegistries.DEFAULT.legacy(), out);
    }

    @Test
    void current18To26() throws Exception {
        Path in = dir.resolve("in.reel");
        Path out = dir.resolve("out.reel");
        write(in, ReelRegistries.DEFAULT.current(), true);
        new ReelConverter(MinecraftVersion.V26_3, new ConversionReport()).convert(in, out);
        check(in, ReelRegistries.DEFAULT.current(), out);
    }
}
