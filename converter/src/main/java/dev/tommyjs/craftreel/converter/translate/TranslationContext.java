package dev.tommyjs.craftreel.converter.translate;

import dev.tommyjs.craftreel.converter.TrackTranslator;
import dev.tommyjs.craftreel.converter.TranslationScope;
import dev.tommyjs.reel.track.TrackHandle;
import org.jetbrains.annotations.Nullable;
import java.util.Map;
import dev.tommyjs.arcade.mcv.mappings.ConversionReport;
import dev.tommyjs.craftreel.converter.MinecraftVersion;
import dev.tommyjs.craftreel.converter.data.DataConverter;
import dev.tommyjs.reel.recorder.ReelRecorder;
import org.jetbrains.annotations.NotNull;

public record TranslationContext(@NotNull ReelRecorder recorder, @NotNull DataConverter converter,
                                 @NotNull ConversionReport report, @NotNull MinecraftVersion target,
                                 boolean legacySource,
                                 @NotNull Map<TrackHandle<?, ?>, TrackTranslator<?, ?>> translators,
                                 @NotNull TranslationScope scope) {

    @SuppressWarnings("unchecked")
    public <S, D> @Nullable TrackTranslator<S, D> translator(@NotNull TrackHandle<S, D> track) {
        return (TrackTranslator<S, D>) translators.get(track);
    }
}
