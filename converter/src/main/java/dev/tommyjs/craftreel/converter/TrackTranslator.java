package dev.tommyjs.craftreel.converter;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public interface TrackTranslator<S, D> {

    default @Nullable S state(@NotNull S state, @NotNull TranslationScope scope) {
        return state;
    }

    default @Nullable D delta(@NotNull D delta, @NotNull TranslationScope scope) {
        return delta;
    }

    default @Nullable D event(@NotNull D event, @NotNull TranslationScope scope) {
        return event;
    }

}
