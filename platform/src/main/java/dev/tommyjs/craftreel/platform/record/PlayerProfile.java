package dev.tommyjs.craftreel.platform.record;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public record PlayerProfile(@NotNull UUID id, @NotNull String name, @Nullable String skinValue,
                            @Nullable String skinSignature) {
}
