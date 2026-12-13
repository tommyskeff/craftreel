package dev.tommyjs.craftreel.record.entity;

import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.entity.PlayerMeta;
import dev.tommyjs.craftreel.record.MinecraftRecording;
import dev.tommyjs.craftreel.record.TestPacketEvents;
import dev.tommyjs.craftreel.record.TestReel;
import dev.tommyjs.craftreel.record.TestServer;
import dev.tommyjs.craftreel.record.event.EntityRecordStartEvent;
import dev.tommyjs.craftreel.record.world.ChunkBounds;
import dev.tommyjs.craftreel.util.Identifier;
import dev.tommyjs.reel.replay.ReplayCursor;
import dev.tommyjs.reel.replay.update.EntityUpdate;
import dev.tommyjs.reel.replay.update.TrackUpdate;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class EntityCaptureRegistryTest {

    private static final Identifier WORLD = Identifier.of("test", "arena");

    @TempDir
    Path directory;

    @Test
    void givesTheRecordedIdOfEachCapturedEntity() {
        TestPacketEvents.start();
        Path file = directory.resolve("ids.reel");
        MinecraftRecording recording = MinecraftRecording.builder()
            .setPlugin(TestServer.plugin())
            .setRecorder(TestReel.recorder(file))
            .build();
        EntityCaptureRegistry registry = new EntityCaptureRegistry(recording, WORLD, ChunkBounds.unbounded());
        Player alice = player("alice");
        Player bob = player("bob");
        List<EntityRecordStartEvent> started = new ArrayList<>();
        Runnable unregister = TestServer.listen(EntityRecordStartEvent.getHandlerList(),
            EntityRecordStartEvent.class, started::add);
        try {
            registry.add(alice);
            registry.add(bob);
            registry.add(alice);
        } finally {
            unregister.run();
        }

        UUID aliceId = registry.byEntity(alice).id();
        UUID bobId = registry.byEntity(bob).id();
        assertEquals(2, started.size());
        assertSame(alice, started.get(0).getEntity());
        assertEquals(aliceId, started.get(0).getRecordedId());
        assertEquals(bobId, started.get(1).getRecordedId());
        assertNotEquals(alice.getUniqueId(), aliceId);
        assertEquals(2, registry.size());

        recording.start();
        TestServer.runTasks();
        registry.release(alice);
        assertNull(registry.byEntity(alice));
        registry.add(alice);
        UUID rejoinedId = registry.byEntity(alice).id();
        assertNotEquals(aliceId, rejoinedId);
        TestServer.runTasks();
        recording.stop();

        assertEquals(List.of(aliceId, bobId, rejoinedId), recordedPlayerIds(file));
    }

    private static List<UUID> recordedPlayerIds(Path file) {
        List<UUID> ids = new ArrayList<>();
        try (ReplayCursor cursor = ReplayCursor.fromFile(file, CraftReelProtocol.defaultTrackRegistry().build())) {
            cursor.addListener(update -> {
                for (EntityUpdate entity : update.getEntities()) {
                    for (TrackUpdate<PlayerMeta, Void> step : entity.getUpdatesFor(CraftReelProtocol.Tracks.PLAYER_META)) {
                        if (step instanceof TrackUpdate.Snapshot<PlayerMeta, Void> snapshot) {
                            if (!ids.contains(snapshot.state().id())) {
                                ids.add(snapshot.state().id());
                            }
                        }
                    }
                }
            });
            for (long frame = 0; frame < cursor.totalFrames(); frame++) {
                cursor.seek(frame);
            }
        }
        return ids;
    }

    private static Player player(String name) {
        UUID id = UUID.randomUUID();
        return TestServer.stub(Player.class, (method, args) -> switch (method) {
            case "getUniqueId" -> id;
            case "getName" -> name;
            case "getLocation" -> new Location(null, 0, 64, 0);
            default -> null;
        });
    }

}
