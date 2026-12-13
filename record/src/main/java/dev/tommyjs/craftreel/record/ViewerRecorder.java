package dev.tommyjs.craftreel.record;

import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.viewer.ActionBar;
import dev.tommyjs.craftreel.protocol.viewer.BossBarState;
import dev.tommyjs.craftreel.protocol.viewer.ViewerEnvironment;
import dev.tommyjs.craftreel.protocol.viewer.ViewerMeta;
import dev.tommyjs.craftreel.protocol.viewer.ViewerSound;
import dev.tommyjs.craftreel.util.Identifier;
import dev.tommyjs.reel.recorder.EntityRecorder;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

public final class ViewerRecorder {

    private final EntityRecorder recorder;

    private ViewerRecorder(EntityRecorder recorder) {
        this.recorder = recorder;
    }

    public static @NotNull ViewerRecorder attach(@NotNull MinecraftRecording recording, @NotNull Identifier identifier) {
        EntityRecorder recorder = recording.getRecorder().createEntity(CraftReelProtocol.Entities.VIEWER);
        recorder.recordState(CraftReelProtocol.Tracks.VIEWER_META, new ViewerMeta(identifier));
        return new ViewerRecorder(recorder);
    }

    public static @NotNull ViewerRecorder attachDefault(@NotNull MinecraftRecording recording) {
        return recording.getDefault(ViewerRecorder.class, r -> attach(r, CraftReelProtocol.Defaults.VIEWER));
    }

    public void recordBossBar(@NotNull BossBarState bossBar) {
        recorder.recordState(CraftReelProtocol.Tracks.BOSS_BAR, bossBar);
    }

    public void recordActionBar(@NotNull Component text) {
        recorder.recordEvent(CraftReelProtocol.Tracks.ACTION_BAR, new ActionBar(text));
    }

    public void recordEnvironment(@NotNull ViewerEnvironment environment) {
        recorder.recordState(CraftReelProtocol.Tracks.VIEWER_ENVIRONMENT, environment);
    }

    public void recordSound(@NotNull String sound, float volume, float pitch) {
        recorder.recordEvent(CraftReelProtocol.Tracks.VIEWER_SOUND, new ViewerSound(sound, volume, pitch));
    }

}
