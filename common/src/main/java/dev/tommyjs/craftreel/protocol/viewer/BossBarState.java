package dev.tommyjs.craftreel.protocol.viewer;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

public record BossBarState(boolean shown, @NotNull Component text, float progress, @NotNull BossBar.Color colour) {

    public static final BossBarState HIDDEN = new BossBarState(false, Component.empty(), 1, BossBar.Color.WHITE);

    public BossBarState {
        progress = Math.max(0, Math.min(1, progress));
    }

    public static @NotNull BossBarState shown(@NotNull Component text, float progress, @NotNull BossBar.Color colour) {
        return new BossBarState(true, text, progress, colour);
    }

}
