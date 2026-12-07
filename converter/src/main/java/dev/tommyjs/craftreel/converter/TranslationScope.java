package dev.tommyjs.craftreel.converter;

import dev.tommyjs.arcade.mcv.mappings.ConversionReport;
import org.jetbrains.annotations.NotNull;

public record TranslationScope(@NotNull MinecraftVersion source, @NotNull MinecraftVersion target,
                               @NotNull ConversionReport report) {
}
