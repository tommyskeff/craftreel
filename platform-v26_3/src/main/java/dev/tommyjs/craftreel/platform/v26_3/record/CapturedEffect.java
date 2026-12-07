package dev.tommyjs.craftreel.platform.v26_3.record;

import dev.tommyjs.craftreel.platform.record.WorldListener;
import dev.tommyjs.craftreel.protocol.world.ParticleEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.ByteBuffer;
import java.util.function.Consumer;

sealed interface CapturedEffect {

    void dispatch(@NotNull ServerLevel level, @NotNull Consumer<Consumer<WorldListener>> listeners);

    record Sound(String sound, double x, double y, double z, float volume, float pitch, long seed)
        implements CapturedEffect {

        @Override
        public void dispatch(@NotNull ServerLevel level, @NotNull Consumer<Consumer<WorldListener>> listeners) {
            listeners.accept(listener -> listener.onSound(sound, x, y, z, volume, pitch));
        }

    }

    record EntitySound(String sound, int entityId, float volume, float pitch, long seed) implements CapturedEffect {

        @Override
        public void dispatch(@NotNull ServerLevel level, @NotNull Consumer<Consumer<WorldListener>> listeners) {
            Entity entity = level.getEntity(entityId);
            if (entity != null) {
                listeners.accept(listener -> listener.onSound(sound, entity.getX(), entity.getY(), entity.getZ(),
                    volume, pitch));
            }
        }

    }

    record Particle(String particle, @Nullable ByteBuffer data, double x, double y, double z, float offsetX,
                    float offsetY, float offsetZ, float speed, int count) implements CapturedEffect {

        @Override
        public void dispatch(@NotNull ServerLevel level, @NotNull Consumer<Consumer<WorldListener>> listeners) {
            byte[] bytes = null;
            if (data != null) {
                bytes = new byte[data.remaining()];
                data.duplicate().get(bytes);
            }
            ParticleEvent event = new ParticleEvent(particle, bytes, x, y, z, offsetX, offsetY, offsetZ, speed, count);
            listeners.accept(listener -> listener.onParticle(event));
        }

    }

    record LevelEvent(int type, int x, int y, int z, int data, boolean global) implements CapturedEffect {

        @Override
        public void dispatch(@NotNull ServerLevel level, @NotNull Consumer<Consumer<WorldListener>> listeners) {
            listeners.accept(listener -> listener.onWorldEvent(type, x, y, z, data));
        }

    }

    record BlockBreak(int entityId, int x, int y, int z, int progress) implements CapturedEffect {

        @Override
        public void dispatch(@NotNull ServerLevel level, @NotNull Consumer<Consumer<WorldListener>> listeners) {
            listeners.accept(listener -> listener.onBlockBreak(entityId, x, y, z, progress));
        }

    }

}
