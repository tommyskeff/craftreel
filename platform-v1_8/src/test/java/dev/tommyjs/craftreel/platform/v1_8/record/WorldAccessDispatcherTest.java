package dev.tommyjs.craftreel.platform.v1_8.record;

import dev.tommyjs.craftreel.platform.record.WorldListener;
import dev.tommyjs.craftreel.protocol.block.BlockBreakProgress;
import dev.tommyjs.craftreel.protocol.world.SoundEvent;
import dev.tommyjs.craftreel.protocol.world.WorldEvent;
import net.minecraft.server.v1_8_R3.BlockPosition;
import net.minecraft.server.v1_8_R3.EntityHuman;
import net.minecraft.server.v1_8_R3.IWorldAccess;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldAccessDispatcherTest {

    @Test
    void offersEachEffectBeforeDeliveringIt() {
        Recorder listener = new Recorder(effect -> true);
        IWorldAccess access = access(listener);

        access.a("random.click", 1, 2, 3, 0.5f, 1.5f);
        access.a(new EntityHuman(), "step.stone", 4, 5, 6, 1f, 1f);
        access.a(2001, new BlockPosition(7, 8, 9), 1);
        access.a(new EntityHuman(), 1003, new BlockPosition(1, 1, 1), 0);
        access.b(12, new BlockPosition(3, 4, 5), 6);

        List<Object> expected = List.of(
            new SoundEvent("random.click", 1, 2, 3, 0.5f, 1.5f),
            new SoundEvent("step.stone", 4, 5, 6, 1f, 1f),
            new WorldEvent(2001, 7, 8, 9, 1),
            new WorldEvent(1003, 1, 1, 1, 0),
            new BlockBreakProgress(12, 3, 4, 5, 6));
        assertEquals(expected, listener.offered);
        assertEquals(expected, listener.delivered);
        assertFalse(listener.recipients.isEmpty());
        for (Player recipient : listener.recipients) {
            assertNull(recipient);
        }
    }

    @Test
    void skipsEffectsTheListenerRejects() {
        Recorder listener = new Recorder(effect -> !(effect instanceof SoundEvent sound)
            || !sound.sound().equals("note.pling"));
        IWorldAccess access = access(listener);

        access.a("note.pling", 0, 0, 0, 1f, 1f);
        access.a("random.click", 0, 0, 0, 1f, 1f);

        assertEquals(List.of(new SoundEvent("random.click", 0, 0, 0, 1f, 1f)), listener.delivered);
    }

    @Test
    void stillDeliversBlockChanges() {
        List<String> changes = new ArrayList<>();
        WorldAccessDispatcher dispatcher = new WorldAccessDispatcher(IWorldAccess.class);
        dispatcher.addListener(new WorldListener() {
            @Override
            public boolean acceptEffect(@Nullable Player recipient, @NotNull Object effect) {
                return false;
            }

            @Override
            public void onBlockChange(int x, int y, int z) {
                changes.add(x + "," + y + "," + z);
            }
        });

        proxy(dispatcher).a(new BlockPosition(1, 2, 3));

        assertEquals(List.of("1,2,3"), changes);
    }

    @Test
    void passesListenerFailuresToTheListener() {
        List<Throwable> errors = new ArrayList<>();
        IllegalStateException failure = new IllegalStateException("broken");
        WorldAccessDispatcher dispatcher = new WorldAccessDispatcher(IWorldAccess.class);
        dispatcher.addListener(new WorldListener() {
            @Override
            public void onBlockChange(int x, int y, int z) {
                throw failure;
            }

            @Override
            public void onError(@NotNull Throwable error) {
                errors.add(error);
            }
        });

        proxy(dispatcher).a(new BlockPosition(0, 0, 0));

        assertEquals(List.of(failure), errors);
    }

    @Test
    void countsTimeSpentDispatching() {
        WorldAccessDispatcher dispatcher = new WorldAccessDispatcher(IWorldAccess.class);
        dispatcher.addListener(new WorldListener() {
            @Override
            public void onBlockChange(int x, int y, int z) {
                long until = System.nanoTime() + 1_000_000;
                while (System.nanoTime() < until) {
                    Thread.onSpinWait();
                }
            }
        });
        assertEquals(0, dispatcher.busyNanos());

        proxy(dispatcher).a(new BlockPosition(0, 0, 0));

        assertTrue(dispatcher.busyNanos() >= 1_000_000, String.valueOf(dispatcher.busyNanos()));
    }

    private static IWorldAccess access(WorldListener listener) {
        WorldAccessDispatcher dispatcher = new WorldAccessDispatcher(IWorldAccess.class);
        dispatcher.addListener(listener);
        return proxy(dispatcher);
    }

    private static IWorldAccess proxy(WorldAccessDispatcher dispatcher) {
        return (IWorldAccess) Proxy.newProxyInstance(IWorldAccess.class.getClassLoader(),
            new Class<?>[]{IWorldAccess.class}, dispatcher);
    }

    private interface Filter {

        boolean accept(Object effect);

    }

    private static final class Recorder implements WorldListener {

        private final Filter filter;
        private final List<Object> offered = new ArrayList<>();
        private final List<Player> recipients = new ArrayList<>();
        private final List<Object> delivered = new ArrayList<>();

        private Recorder(Filter filter) {
            this.filter = filter;
        }

        @Override
        public boolean acceptEffect(@Nullable Player recipient, @NotNull Object effect) {
            offered.add(effect);
            recipients.add(recipient);
            return filter.accept(effect);
        }

        @Override
        public void onSound(@NotNull String sound, double x, double y, double z, float volume, float pitch) {
            delivered.add(new SoundEvent(sound, x, y, z, volume, pitch));
        }

        @Override
        public void onWorldEvent(int type, int x, int y, int z, int data) {
            delivered.add(new WorldEvent(type, x, y, z, data));
        }

        @Override
        public void onBlockBreak(int sourceEntityId, int x, int y, int z, int progress) {
            delivered.add(new BlockBreakProgress(sourceEntityId, x, y, z, progress));
        }

    }

}
