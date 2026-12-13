package dev.tommyjs.craftreel.record;

import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.block.BlockOverlays;
import dev.tommyjs.craftreel.protocol.entity.EntityAppearance;
import dev.tommyjs.craftreel.protocol.entity.EntityOverrideTarget;
import dev.tommyjs.craftreel.protocol.marker.Marker;
import dev.tommyjs.craftreel.protocol.marker.MarkerList;
import dev.tommyjs.craftreel.protocol.viewer.ActionBar;
import dev.tommyjs.craftreel.protocol.viewer.ViewerSound;
import dev.tommyjs.craftreel.util.Identifier;
import dev.tommyjs.reel.recorder.ReelRecorder;
import dev.tommyjs.reel.replay.ReplayCursor;
import dev.tommyjs.reel.replay.update.EntityUpdate;
import dev.tommyjs.reel.replay.update.TrackUpdate;
import dev.tommyjs.reel.track.TrackHandle;
import dev.tommyjs.reel.track.TrackModel;
import dev.tommyjs.reel.track.TrackRegistry;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ViewerTracksRecorderTest {

    @TempDir
    Path directory;

    @Test
    void recordsViewerEvents() throws IOException {
        Path file = directory.resolve("viewer.reel");
        try (ReelRecorder recorder = TestReel.recorder(file)) {
            ViewerRecorder viewer = ViewerRecorder.attachDefault(recording(recorder));
            viewer.recordActionBar(Component.text("+1 kill"));
            recorder.advanceFrame();
            viewer.recordSound("minecraft:entity.player.levelup", 1, 2);
            recorder.advanceFrame();
        }

        assertEquals(List.of(new ActionBar(Component.text("+1 kill"))),
            TestReel.events(file, CraftReelProtocol.Tracks.ACTION_BAR));
        assertEquals(List.of(new ViewerSound("minecraft:entity.player.levelup", 1, 2)),
            TestReel.events(file, CraftReelProtocol.Tracks.VIEWER_SOUND));
    }

    @Test
    void recordsMarkersWithTheirFrames() throws IOException {
        Path file = directory.resolve("markers.reel");
        try (ReelRecorder recorder = TestReel.recorder(file)) {
            MarkerRecorder markers = MarkerRecorder.attachDefault(recording(recorder));
            recorder.advanceFrame();
            markers.recordMarker("round_start", Optional.of("{\"round\":1}"));
            recorder.advanceFrame();
            recorder.advanceFrame();
            markers.recordMarker("bed_broken", Optional.empty());
            recorder.advanceFrame();
        }

        List<Marker> expected = List.of(new Marker(1, "round_start", Optional.of("{\"round\":1}")),
            new Marker(3, "bed_broken", Optional.empty()));
        assertEquals(expected, TestReel.events(file, CraftReelProtocol.Tracks.MARKER));
        assertEquals(new MarkerList(expected), lastState(file, CraftReelProtocol.Tracks.MARKER_LIST));
    }

    @Test
    void recordsBlockOverlaysAsChanges() throws IOException {
        Path file = directory.resolve("overlays.reel");
        try (ReelRecorder recorder = TestReel.recorder(file)) {
            BlockOverlayRecorder overlays = BlockOverlayRecorder.attach(recording(recorder),
                Identifier.of("test", "arena"));
            overlays.setBlock(1, 64, 2, 42);
            overlays.setBlock(3, 64, 4, 7);
            recorder.advanceFrame();
            overlays.removeBlock(3, 64, 4);
            recorder.advanceFrame();
        }

        assertEquals(new BlockOverlays(Map.of(BlockOverlays.pack(1, 64, 2), 42)),
            lastState(file, CraftReelProtocol.Tracks.BLOCK_OVERLAYS));
    }

    @Test
    void recordsOneOverrideEntityPerTarget() throws IOException {
        Path file = directory.resolve("appearance.reel");
        UUID target = UUID.randomUUID();
        EntityAppearance glowing = EntityAppearance.NONE.withGlowing(Optional.of(true));
        try (ReelRecorder recorder = TestReel.recorder(file)) {
            EntityAppearanceRecorder appearances = EntityAppearanceRecorder.attachDefault(recording(recorder));
            appearances.recordAppearance(target, glowing);
            recorder.advanceFrame();
        }

        assertEquals(new EntityOverrideTarget(target), lastState(file, CraftReelProtocol.Tracks.ENTITY_OVERRIDE_TARGET));
        assertEquals(glowing, lastState(file, CraftReelProtocol.Tracks.ENTITY_APPEARANCE));
    }

    private static <S, D> S lastState(Path file, TrackHandle<S, D> track) {
        List<S> states = new ArrayList<>();
        TrackRegistry registry = CraftReelProtocol.defaultTrackRegistry().build();
        TrackModel<S, D> model = registry.getModel(track);
        try (ReplayCursor cursor = ReplayCursor.fromFile(file, registry)) {
            cursor.addListener(update -> {
                for (EntityUpdate entity : update.getEntities()) {
                    for (TrackUpdate<S, D> step : entity.getUpdatesFor(track)) {
                        if (step instanceof TrackUpdate.Snapshot<S, D> snapshot) {
                            states.add(snapshot.state());
                        } else if (step instanceof TrackUpdate.Delta<S, D> delta) {
                            states.add(model.applyDelta(states.get(states.size() - 1), delta.delta()));
                        }
                    }
                }
            });
            cursor.seek(cursor.totalFrames() - 1);
        }
        return states.get(states.size() - 1);
    }

    @SuppressWarnings("unchecked")
    private static MinecraftRecording recording(ReelRecorder recorder) {
        Map<Class<?>, Object> defaults = new HashMap<>();
        MinecraftRecording[] self = new MinecraftRecording[1];
        self[0] = (MinecraftRecording) Proxy.newProxyInstance(ViewerTracksRecorderTest.class.getClassLoader(),
            new Class<?>[]{MinecraftRecording.class}, (proxy, method, args) -> switch (method.getName()) {
                case "getRecorder" -> recorder;
                case "getCurrentFrame" -> recorder.currentFrame();
                case "getDefault" -> defaults.computeIfAbsent((Class<?>) args[0],
                    type -> ((Function<MinecraftRecording, ?>) args[1]).apply(self[0]));
                default -> throw new UnsupportedOperationException(method.getName());
            });
        return self[0];
    }

}
