package dev.tommyjs.craftreel.platform.v26_3.record;

import dev.tommyjs.craftreel.platform.record.WorldListener;
import dev.tommyjs.craftreel.protocol.world.ExplosionEvent;
import dev.tommyjs.craftreel.protocol.world.SoundEvent;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EffectRouterTest {

    private static final Object KEY = new CapturedEffect.Sound("block.note_block.pling", 1, 2, 3, 1f, 1f, 7L);
    private static final Object EFFECT = new SoundEvent("block.note_block.pling", 1, 2, 3, 1f, 1f);

    private final Player red = player();
    private final Player blue = player();

    @Test
    void recordsAnEffectSentToSeveralPlayersOnce() {
        Recorder listener = new Recorder(null);
        EffectRouter router = router(listener);

        router.route(List.of(listener), KEY, red, EFFECT, 1, this::fail);
        router.route(List.of(listener), KEY, blue, EFFECT, 1, this::fail);

        assertEquals(1, listener.sounds);
    }

    @Test
    void recordsTheSameEffectAgainWhenOnePlayerGetsItTwice() {
        Recorder listener = new Recorder(null);
        EffectRouter router = router(listener);

        router.route(List.of(listener), KEY, red, EFFECT, 1, this::fail);
        router.route(List.of(listener), KEY, red, EFFECT, 1, this::fail);
        router.route(List.of(listener), KEY, blue, EFFECT, 1, this::fail);

        assertEquals(2, listener.sounds);
    }

    @Test
    void skipsCopiesThatAListenerRejects() {
        Recorder filtered = new Recorder(red);
        Recorder everything = new Recorder(null);
        EffectRouter router = router(filtered, everything);
        List<WorldListener> listeners = List.of(filtered, everything);

        router.route(listeners, KEY, red, EFFECT, 1, this::fail);
        assertEquals(0, filtered.sounds);
        assertEquals(1, everything.sounds);

        router.route(listeners, KEY, blue, EFFECT, 1, this::fail);
        assertEquals(1, filtered.sounds);
        assertEquals(1, everything.sounds);
        assertEquals(List.of(red, blue), filtered.offered);
        assertEquals(List.of(red, blue), everything.offered);
    }

    @Test
    void recordsAgainAfterTheWindow() {
        Recorder listener = new Recorder(null);
        EffectRouter router = router(listener);

        router.route(List.of(listener), KEY, red, EFFECT, 1, this::fail);
        router.expire(4);
        router.route(List.of(listener), KEY, blue, EFFECT, 4, this::fail);

        assertEquals(2, listener.sounds);
    }

    @Test
    void reportsListenerFailures() {
        WorldListener broken = new WorldListener() {
            @Override
            public void onExplosion(double x, double y, double z, float strength) {
                throw new IllegalStateException("broken");
            }
        };
        EffectRouter router = router(broken);
        List<Throwable> failures = new ArrayList<>();

        router.route(List.of(broken), new CapturedEffect.Explosion(0, 0, 0, 4f), red,
            new ExplosionEvent(0, 0, 0, 4f), 1, (listener, t) -> {
                assertSame(broken, listener);
                failures.add(t);
            });

        assertEquals(1, failures.size());
        assertTrue(failures.getFirst() instanceof IllegalStateException);
    }

    @Test
    void ignoresListenersItWasNotGiven() {
        Recorder listener = new Recorder(null);
        EffectRouter router = new EffectRouter(3);

        router.route(List.of(listener), KEY, red, EFFECT, 1, this::fail);

        assertEquals(0, listener.sounds);
    }

    private static EffectRouter router(WorldListener... listeners) {
        EffectRouter router = new EffectRouter(3);
        for (WorldListener listener : listeners) {
            router.add(listener);
        }
        return router;
    }

    private void fail(WorldListener listener, Throwable t) {
        throw new AssertionError(t);
    }

    private static Player player() {
        UUID id = UUID.randomUUID();
        return (Player) Proxy.newProxyInstance(EffectRouterTest.class.getClassLoader(), new Class<?>[]{Player.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "getUniqueId" -> id;
                case "hashCode" -> id.hashCode();
                case "equals" -> proxy == args[0];
                case "toString" -> "player " + id;
                default -> throw new UnsupportedOperationException(method.getName());
            });
    }

    private static final class Recorder implements WorldListener {

        private final @Nullable Player rejected;
        private final List<Player> offered = new ArrayList<>();
        private int sounds;

        private Recorder(@Nullable Player rejected) {
            this.rejected = rejected;
        }

        @Override
        public boolean acceptEffect(@Nullable Player recipient, @NotNull Object effect) {
            offered.add(recipient);
            return recipient != rejected;
        }

        @Override
        public void onSound(@NotNull String sound, double x, double y, double z, float volume, float pitch) {
            sounds++;
        }

    }

}
