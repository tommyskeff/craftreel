package dev.tommyjs.craftreel.platform.v26_3.record;

import dev.tommyjs.craftreel.protocol.block.BlockBreakProgress;
import dev.tommyjs.craftreel.protocol.world.ExplosionEvent;
import dev.tommyjs.craftreel.protocol.world.ParticleEvent;
import dev.tommyjs.craftreel.protocol.world.SoundEvent;
import dev.tommyjs.craftreel.protocol.world.WorldEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.ByteBuffer;

sealed interface CapturedEffect {

    @Nullable Object resolve(@NotNull ServerLevel level);

    record Sound(String sound, double x, double y, double z, float volume, float pitch, long seed)
        implements CapturedEffect {

        @Override
        public @NotNull Object resolve(@NotNull ServerLevel level) {
            return new SoundEvent(sound, x, y, z, volume, pitch);
        }

    }

    record EntitySound(String sound, int entityId, float volume, float pitch, long seed) implements CapturedEffect {

        @Override
        public @Nullable Object resolve(@NotNull ServerLevel level) {
            Entity entity = level.getEntity(entityId);
            if (entity == null) {
                return null;
            }
            return new SoundEvent(sound, entity.getX(), entity.getY(), entity.getZ(), volume, pitch);
        }

    }

    record Particle(String particle, @Nullable ByteBuffer data, double x, double y, double z, float offsetX,
                    float offsetY, float offsetZ, float speed, int count) implements CapturedEffect {

        @Override
        public @NotNull Object resolve(@NotNull ServerLevel level) {
            byte[] bytes = null;
            if (data != null) {
                bytes = new byte[data.remaining()];
                data.duplicate().get(bytes);
            }
            return new ParticleEvent(particle, bytes, x, y, z, offsetX, offsetY, offsetZ, speed, count);
        }

    }

    record LevelEvent(int type, int x, int y, int z, int data, boolean global) implements CapturedEffect {

        @Override
        public @NotNull Object resolve(@NotNull ServerLevel level) {
            return new WorldEvent(type, x, y, z, data);
        }

    }

    record BlockBreak(int entityId, int x, int y, int z, int progress) implements CapturedEffect {

        @Override
        public @NotNull Object resolve(@NotNull ServerLevel level) {
            return new BlockBreakProgress(entityId, x, y, z, progress);
        }

    }

    record Explosion(double x, double y, double z, float strength) implements CapturedEffect {

        @Override
        public @NotNull Object resolve(@NotNull ServerLevel level) {
            return new ExplosionEvent(x, y, z, strength);
        }

    }

}
