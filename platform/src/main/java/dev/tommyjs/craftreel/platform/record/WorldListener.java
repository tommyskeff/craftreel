package dev.tommyjs.craftreel.platform.record;

import dev.tommyjs.craftreel.protocol.world.ParticleEvent;
import org.bukkit.entity.Entity;
import org.jetbrains.annotations.NotNull;

public interface WorldListener {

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

}
