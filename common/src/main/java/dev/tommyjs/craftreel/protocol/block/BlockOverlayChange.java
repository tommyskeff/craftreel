package dev.tommyjs.craftreel.protocol.block;

import org.jetbrains.annotations.NotNull;

import java.util.OptionalInt;

public record BlockOverlayChange(long position, @NotNull OptionalInt previous, @NotNull OptionalInt next) {

    public @NotNull BlockOverlayChange reverse() {
        return new BlockOverlayChange(position, next, previous);
    }

}
