package dev.tommyjs.craftreel.replay.base.handler;

import dev.tommyjs.craftreel.replay.base.BaseResources;
import dev.tommyjs.craftreel.replay.entity.EntityTracker;
import dev.tommyjs.craftreel.replay.handler.ReplayHandler;
import dev.tommyjs.craftreel.replay.reference.WorldContext;
import dev.tommyjs.reel.scene.player.PlaybackListener;
import dev.tommyjs.reel.scene.player.PlaybackState;
import dev.tommyjs.reel.scene.player.ScenePlayer;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;

public class WorldFreezeHandler extends ReplayHandler {

    private static final long VISIBILITY_INTERVAL_TICKS = 5L;

    private BukkitTask visibilityTask;

    @Override
    public void onPlayerReady(@NotNull ScenePlayer player) {
        player.subscribe(new PlaybackListener() {
            @Override
            public void onState(@NotNull PlaybackState state) {
                boolean frozen = state != PlaybackState.PLAYING;
                for (WorldContext world : getReplay().getScene().getResourceManager().getResources(BaseResources.WORLD)) {
                    EntityTracker tracker = world.tracker();
                    if (frozen) {
                        tracker.freeze();
                        tracker.tick();
                    } else {
                        tracker.unfreeze();
                    }
                }
            }
        });
        visibilityTask = Bukkit.getScheduler().runTaskTimer(getReplay().getPlugin(), () -> refreshWhilePaused(player),
            VISIBILITY_INTERVAL_TICKS, VISIBILITY_INTERVAL_TICKS);
    }

    @Override
    protected void onStop() {
        if (visibilityTask != null) {
            visibilityTask.cancel();
            visibilityTask = null;
        }
    }

    private void refreshWhilePaused(ScenePlayer player) {
        if (player.isPlaying()) {
            return;
        }
        for (WorldContext world : getReplay().getScene().getResourceManager().getResources(BaseResources.WORLD)) {
            world.tracker().refreshVisibility();
        }
    }

}
