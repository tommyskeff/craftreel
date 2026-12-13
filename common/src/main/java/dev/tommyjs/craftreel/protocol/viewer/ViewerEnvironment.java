package dev.tommyjs.craftreel.protocol.viewer;

import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.OptionalLong;

public record ViewerEnvironment(@NotNull OptionalLong time, @NotNull Optional<ViewerBorder> border) {

    public static final ViewerEnvironment NONE = new ViewerEnvironment(OptionalLong.empty(), Optional.empty());

    public @NotNull ViewerEnvironment withTime(@NotNull OptionalLong time) {
        return new ViewerEnvironment(time, border);
    }

    public @NotNull ViewerEnvironment withBorder(@NotNull Optional<ViewerBorder> border) {
        return new ViewerEnvironment(time, border);
    }

}
