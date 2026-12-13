package dev.tommyjs.craftreel.platform.record;

import dev.tommyjs.craftreel.protocol.block.BlockBreakProgress;
import dev.tommyjs.craftreel.protocol.world.ExplosionEvent;
import dev.tommyjs.craftreel.protocol.world.ParticleEvent;
import dev.tommyjs.craftreel.protocol.world.SoundEvent;
import dev.tommyjs.craftreel.protocol.world.WorldEvent;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public interface WorldListener {

    static void deliver(@NotNull WorldListener listener, @NotNull Object effect) {
        if (effect instanceof SoundEvent sound) {
            listener.onSound(sound.sound(), sound.x(), sound.y(), sound.z(), sound.volume(), sound.pitch());
        } else if (effect instanceof ParticleEvent particle) {
            listener.onParticle(particle);
        } else if (effect instanceof WorldEvent event) {
            listener.onWorldEvent(event.type(), event.x(), event.y(), event.z(), event.data());
        } else if (effect instanceof BlockBreakProgress progress) {
            listener.onBlockBreak(progress.sourceEntityId(), progress.x(), progress.y(), progress.z(),
                progress.progress());
        } else if (effect instanceof ExplosionEvent explosion) {
            listener.onExplosion(explosion.x(), explosion.y(), explosion.z(), explosion.strength());
        }
    }

    default boolean acceptEffect(@Nullable Player recipient, @NotNull Object effect) {
        return true;
    }

    default void onBlockChange(int x, int y, int z) {
    }

    default void onSound(@NotNull String sound, double x, double y, double z, float volume, float pitch) {
    }

    default void onParticle(@NotNull ParticleEvent particle) {
    }

    default void onEntityAdd(@NotNull Entity entity) {
    }

    default void onEntityRemove(@NotNull Entity entity) {
    }

    default void onWorldEvent(int type, int x, int y, int z, int data) {
    }

    default void onBlockBreak(int sourceEntityId, int x, int y, int z, int progress) {
    }

    default void onExplosion(double x, double y, double z, float strength) {
    }

    default void onError(@NotNull Throwable error) {
    }

}
