package dev.tommyjs.craftreel.converter.translate;

import dev.tommyjs.arcade.mcv.mappings.ConversionReport;
import dev.tommyjs.craftreel.converter.MinecraftVersion;
import dev.tommyjs.craftreel.converter.data.DataConverter;
import dev.tommyjs.reel.recorder.ReelRecorder;
import org.jetbrains.annotations.NotNull;

public record TranslationContext(@NotNull ReelRecorder recorder, @NotNull DataConverter converter,
                                 @NotNull ConversionReport report, @NotNull MinecraftVersion target,
                                 boolean legacySource) {
}
