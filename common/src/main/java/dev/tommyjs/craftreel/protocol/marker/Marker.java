package dev.tommyjs.craftreel.protocol.marker;

import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public record Marker(long frame, @NotNull String name, @NotNull Optional<String> data) {
}
