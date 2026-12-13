package dev.tommyjs.craftreel.record;

import org.jetbrains.annotations.NotNull;

public record RecordingError(@NotNull Stage stage, @NotNull Throwable cause) {

    public enum Stage {
        TICK,
        POST_TICK,
        WRITE,
        WORLD,
        STOP,
        CLOSE
    }

}
