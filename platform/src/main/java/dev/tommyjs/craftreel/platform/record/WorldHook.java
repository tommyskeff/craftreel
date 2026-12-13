package dev.tommyjs.craftreel.platform.record;

import org.jetbrains.annotations.NotNull;

public interface WorldHook {

    void addListener(@NotNull WorldListener listener);

    void removeListener(@NotNull WorldListener listener);

    default boolean capturesExplosions() {
        return false;
    }

    default long busyNanos() {
        return 0;
    }

}
