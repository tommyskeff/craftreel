package dev.tommyjs.craftreel.platform.record;

import dev.tommyjs.craftreel.protocol.block.BlockBreakProgress;
import dev.tommyjs.craftreel.protocol.world.ExplosionEvent;
import dev.tommyjs.craftreel.protocol.world.ParticleEvent;
import dev.tommyjs.craftreel.protocol.world.SoundEvent;
import dev.tommyjs.craftreel.protocol.world.WorldEvent;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldListenerTest {

    @Test
    void deliversEachEffectToItsCallback() {
        List<String> calls = new ArrayList<>();
        WorldListener listener = new WorldListener() {
            @Override
            public void onSound(@NotNull String sound, double x, double y, double z, float volume, float pitch) {
                calls.add("sound " + sound + " " + x + " " + volume + " " + pitch);
            }

            @Override
            public void onParticle(@NotNull ParticleEvent particle) {
                calls.add("particle " + particle.particle());
            }

            @Override
            public void onWorldEvent(int type, int x, int y, int z, int data) {
                calls.add("world " + type + " " + x + " " + data);
            }

            @Override
            public void onBlockBreak(int sourceEntityId, int x, int y, int z, int progress) {
                calls.add("break " + sourceEntityId + " " + progress);
            }

            @Override
            public void onExplosion(double x, double y, double z, float strength) {
                calls.add("explosion " + x + " " + strength);
            }
        };

        WorldListener.deliver(listener, new SoundEvent("random.click", 1, 2, 3, 0.5f, 2f));
        WorldListener.deliver(listener, new ParticleEvent("flame", null, 0, 0, 0, 0, 0, 0, 0, 1));
        WorldListener.deliver(listener, new WorldEvent(2001, 4, 5, 6, 1));
        WorldListener.deliver(listener, new BlockBreakProgress(7, 0, 0, 0, 3));
        WorldListener.deliver(listener, new ExplosionEvent(8, 9, 10, 4f));
        WorldListener.deliver(listener, "not an effect");

        assertEquals(List.of("sound random.click 1.0 0.5 2.0", "particle flame", "world 2001 4 1", "break 7 3",
            "explosion 8.0 4.0"), calls);
    }

    @Test
    void acceptsEveryEffectByDefault() {
        assertTrue(new WorldListener() {
        }.acceptEffect(null, new ExplosionEvent(0, 0, 0, 1f)));
    }

}
