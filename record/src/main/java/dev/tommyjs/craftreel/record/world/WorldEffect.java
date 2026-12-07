package dev.tommyjs.craftreel.record.world;

import dev.tommyjs.craftreel.platform.record.WorldListener;
import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.block.BlockBreakProgress;
import dev.tommyjs.craftreel.protocol.world.ExplosionEvent;
import dev.tommyjs.craftreel.protocol.world.ParticleEvent;
import dev.tommyjs.craftreel.protocol.world.SoundEvent;
import dev.tommyjs.craftreel.protocol.world.WorldEvent;
import dev.tommyjs.reel.recorder.EntityRecorder;
import org.jetbrains.annotations.NotNull;

public final class WorldEffect implements WorldListener {

    private static final String SILENT_SOUND = "none";

    private final EntityRecorder recorder;

    public WorldEffect(EntityRecorder recorder) {
        this.recorder = recorder;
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

    public void recordExplosion(double x, double y, double z, float strength) {
        recorder.recordEvent(CraftReelProtocol.Tracks.EXPLOSION, new ExplosionEvent(x, y, z, strength));
    }

}
