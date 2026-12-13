package dev.tommyjs.craftreel.protocol.title;

import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

public sealed interface TitleUpdate {

    record Text(@NotNull Component title) implements TitleUpdate {
    }

    record Subtitle(@NotNull Component subtitle) implements TitleUpdate {
    }

    record Times(int fadeIn, int stay, int fadeOut) implements TitleUpdate {
    }

    record Clear(boolean reset) implements TitleUpdate {
    }

}
