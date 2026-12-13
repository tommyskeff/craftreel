package dev.tommyjs.craftreel.record.world;

import dev.tommyjs.craftreel.platform.record.WorldListener;
import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.world.ExplosionEvent;
import dev.tommyjs.craftreel.protocol.world.SoundEvent;
import dev.tommyjs.craftreel.record.MinecraftRecording;
import dev.tommyjs.craftreel.record.RecordingError;
import dev.tommyjs.craftreel.record.TestReel;
import dev.tommyjs.craftreel.record.TestServer;
import dev.tommyjs.craftreel.record.event.EffectCaptureEvent;
import dev.tommyjs.reel.recorder.ReelRecorder;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldEffectTest {

    @TempDir
    Path directory;

    @Test
    void recordsDeliveredExplosions() throws IOException {
        Path file = directory.resolve("explosion.reel");
        try (ReelRecorder recorder = TestReel.recorder(file)) {
            WorldEffect effect = new WorldEffect(recorder.createEntity(CraftReelProtocol.Entities.WORLD));
            recorder.advanceFrame();
            WorldListener.deliver(effect, new ExplosionEvent(1, 64, 2, 4f));
            effect.recordExplosion(5, 70, 6, 2f);
            recorder.advanceFrame();
        }

        assertEquals(List.of(new ExplosionEvent(1, 64, 2, 4f), new ExplosionEvent(5, 70, 6, 2f)),
            TestReel.events(file, CraftReelProtocol.Tracks.EXPLOSION));
    }

    @Test
    void rejectsEveryEffectWhileNotCapturing() {
        WorldEffect effect = new WorldEffect(null);
        assertTrue(effect.acceptEffect(null, new ExplosionEvent(0, 0, 0, 1f)));

        effect.setCapturing(false);

        assertFalse(effect.isCapturing());
        assertFalse(effect.acceptEffect(null, new ExplosionEvent(0, 0, 0, 1f)));
    }

    @Test
    void reportsListenerErrorsToTheRecording() {
        List<RecordingError> errors = new ArrayList<>();
        MinecraftRecording recording = TestServer.stub(MinecraftRecording.class, (method, args) -> {
            if (method.equals("reportError")) {
                errors.add((RecordingError) args[0]);
            }
            return null;
        });
        IllegalStateException failure = new IllegalStateException("broken");

        new WorldEffect(recording, TestServer.world("arena"), null).onError(failure);

        assertEquals(List.of(new RecordingError(RecordingError.Stage.WORLD, failure)), errors);
    }

    @Test
    void asksPluginsAboutEachCapturedEffect() {
        TestServer.plugin();
        MinecraftRecording recording = TestServer.stub(MinecraftRecording.class, (method, args) -> null);
        World world = TestServer.world("arena");
        Player red = TestServer.stub(Player.class, (method, args) -> "getName".equals(method) ? "red" : null);
        Player blue = TestServer.stub(Player.class, (method, args) -> "getName".equals(method) ? "blue" : null);
        SoundEvent sound = new SoundEvent("note.pling", 0, 64, 0, 1f, 1f);
        List<EffectCaptureEvent> seen = new ArrayList<>();
        Runnable unregister = TestServer.listen(EffectCaptureEvent.getHandlerList(), EffectCaptureEvent.class,
            event -> {
                seen.add(event);
                event.setCancelled(event.getRecipient() == red);
            });
        try {
            WorldEffect effect = new WorldEffect(recording, world, null);

            assertFalse(effect.acceptEffect(red, sound));
            assertTrue(effect.acceptEffect(blue, sound));
            assertTrue(effect.acceptEffect(null, sound));
        } finally {
            unregister.run();
        }

        assertEquals(3, seen.size());
        assertSame(recording, seen.get(0).getRecording());
        assertSame(world, seen.get(0).getWorld());
        assertSame(sound, seen.get(0).getEffect());
        assertSame(blue, seen.get(1).getRecipient());
    }

}
