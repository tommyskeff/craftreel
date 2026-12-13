package dev.tommyjs.craftreel.platform.v26_3.record;

import dev.tommyjs.craftreel.platform.record.WorldListener;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

final class EffectRouter {

    private final int windowTicks;
    private final Map<WorldListener, EffectDeduplicator> deduplicators = new ConcurrentHashMap<>();

    EffectRouter(int windowTicks) {
        this.windowTicks = windowTicks;
    }

    void add(@NotNull WorldListener listener) {
        deduplicators.putIfAbsent(listener, new EffectDeduplicator(windowTicks));
    }

    void remove(@NotNull WorldListener listener) {
        deduplicators.remove(listener);
    }

    void route(@NotNull Iterable<WorldListener> listeners, @NotNull Object key, @NotNull Player viewer,
               @NotNull Object effect, long tick, @NotNull BiConsumer<WorldListener, Throwable> failure) {
        for (WorldListener listener : listeners) {
            EffectDeduplicator deduplicator = deduplicators.get(listener);
            if (deduplicator == null) {
                continue;
            }
            try {
                if (listener.acceptEffect(viewer, effect) && deduplicator.accept(key, viewer.getUniqueId(), tick)) {
                    WorldListener.deliver(listener, effect);
                }
            } catch (Throwable t) {
                failure.accept(listener, t);
            }
        }
    }

    void expire(long tick) {
        for (EffectDeduplicator deduplicator : deduplicators.values()) {
            deduplicator.expire(tick);
        }
    }

}
