package dev.tommyjs.craftreel.record.world;

import dev.tommyjs.craftreel.platform.record.WorldListener;
import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.block.BlockBreakProgress;
import dev.tommyjs.craftreel.protocol.world.ExplosionEvent;
import dev.tommyjs.craftreel.protocol.world.ParticleEvent;
import dev.tommyjs.craftreel.protocol.world.SoundEvent;
import dev.tommyjs.craftreel.protocol.world.WorldEvent;
import dev.tommyjs.craftreel.record.MinecraftRecording;
import dev.tommyjs.craftreel.record.RecordingError;
import dev.tommyjs.craftreel.record.event.EffectCaptureEvent;
import dev.tommyjs.reel.recorder.EntityRecorder;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class WorldEffect implements WorldListener {

    private static final String SILENT_SOUND = "none";

    private final @Nullable MinecraftRecording recording;
    private final @Nullable World world;
    private final EntityRecorder recorder;
    private volatile boolean capturing = true;

    public WorldEffect(EntityRecorder recorder) {
        this(null, null, recorder);
    }

    public WorldEffect(@Nullable MinecraftRecording recording, @Nullable World world, EntityRecorder recorder) {
        this.recording = recording;
        this.world = world;
        this.recorder = recorder;
    }

    public boolean isCapturing() {
        return capturing;
    }

    public void setCapturing(boolean capturing) {
        this.capturing = capturing;
    }

    @Override
    public boolean acceptEffect(@Nullable Player recipient, @NotNull Object effect) {
        if (!capturing) {
            return false;
        }
        if (recording == null || world == null
            || EffectCaptureEvent.getHandlerList().getRegisteredListeners().length == 0) {
            return true;
        }
        EffectCaptureEvent event = new EffectCaptureEvent(recording, world, recipient, effect);
        Bukkit.getPluginManager().callEvent(event);
        return !event.isCancelled();
    }

    @Override
    public void onSound(@NotNull String sound, double x, double y, double z, float volume, float pitch) {
        if (sound == null || sound.isEmpty() || sound.equals(SILENT_SOUND)) {
            return;
        }
        recorder.recordEvent(CraftReelProtocol.Tracks.SOUND, new SoundEvent(sound, x, y, z, volume, pitch));
    }

    @Override
    public void onParticle(@NotNull ParticleEvent particle) {
        recorder.recordEvent(CraftReelProtocol.Tracks.PARTICLE, particle);
    }

    @Override
    public void onWorldEvent(int type, int x, int y, int z, int data) {
        recorder.recordEvent(CraftReelProtocol.Tracks.WORLD_EVENT, new WorldEvent(type, x, y, z, data));
    }

    @Override
    public void onBlockBreak(int sourceEntityId, int x, int y, int z, int progress) {
        recorder.recordEvent(CraftReelProtocol.Tracks.BLOCK_BREAK,
            new BlockBreakProgress(sourceEntityId, x, y, z, progress));
    }

    @Override
    public void onExplosion(double x, double y, double z, float strength) {
        recordExplosion(x, y, z, strength);
    }

    @Override
    public void onError(@NotNull Throwable error) {
        if (recording != null) {
            recording.reportError(new RecordingError(RecordingError.Stage.WORLD, error));
        }
    }

    public void recordExplosion(double x, double y, double z, float strength) {
        recorder.recordEvent(CraftReelProtocol.Tracks.EXPLOSION, new ExplosionEvent(x, y, z, strength));
    }

}
