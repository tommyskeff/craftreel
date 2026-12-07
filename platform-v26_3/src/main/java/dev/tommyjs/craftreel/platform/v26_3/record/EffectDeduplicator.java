package dev.tommyjs.craftreel.platform.v26_3.record;

import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

final class EffectDeduplicator {

    private final int windowTicks;
    private final Map<Object, Seen> seen = new HashMap<>();

    EffectDeduplicator(int windowTicks) {
        this.windowTicks = windowTicks;
    }

    boolean accept(@NotNull Object effect, @NotNull UUID viewer, long tick) {
        Seen entry = seen.computeIfAbsent(effect, ignored -> new Seen(tick));
        int count = entry.counts.merge(viewer, 1, Integer::sum);
        if (count <= entry.emitted) {
            return false;
        }
        entry.emitted = count;
        return true;
    }

    void expire(long tick) {
        seen.values().removeIf(entry -> tick - entry.firstTick >= windowTicks);
    }

    private static final class Seen {

        private final long firstTick;
        private final Map<UUID, Integer> counts = new HashMap<>();
        private int emitted;

        private Seen(long firstTick) {
            this.firstTick = firstTick;
        }

    }

}
