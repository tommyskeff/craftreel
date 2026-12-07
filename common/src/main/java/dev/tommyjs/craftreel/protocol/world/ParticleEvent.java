package dev.tommyjs.craftreel.protocol.world;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public record ParticleEvent(@NotNull String particle, byte @Nullable [] data, double x, double y, double z,
                            float offsetX, float offsetY, float offsetZ, float speed, int count) {
}
