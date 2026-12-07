package dev.tommyjs.craftreel.replay.base.handler;

import dev.tommyjs.craftreel.platform.MinecraftPlatform;
import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.recording.RecordingMeta;
import dev.tommyjs.craftreel.replay.base.BaseResources;
import dev.tommyjs.reel.replay.update.EntityUpdate;
import dev.tommyjs.reel.replay.update.ReplayUpdate;
import dev.tommyjs.reel.replay.update.TrackUpdate;
import dev.tommyjs.reel.scene.ReplayScene;
import dev.tommyjs.reel.scene.SceneHandler;
import dev.tommyjs.reel.scene.SceneHandlerContext;
import dev.tommyjs.reel.scene.SceneTransition;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class RecordingVersionHandler implements SceneHandler {

    public static final String KEY = "recording";

    private String failure;

    @Override
    public void load(@NotNull SceneHandlerContext ctx) {
        ctx.registerProvider(BaseResources.RECORDING);
    }

    @Override
    public void run(@NotNull ReplayUpdate update, @NotNull SceneTransition transition, @NotNull ReplayScene scene) {
        for (EntityUpdate entity : update.getEntities()) {
            if (!entity.getEntityType().equals(CraftReelProtocol.Entities.RECORDING)) {
                continue;
            }
            for (TrackUpdate<RecordingMeta, Void> step : entity.getUpdatesFor(CraftReelProtocol.Tracks.RECORDING_META)) {
                if (step instanceof TrackUpdate.Snapshot<RecordingMeta, Void> snapshot) {
                    accept(snapshot.state(), scene);
                }
            }
        }
    }

    @Override
    public void stop(@NotNull ReplayScene scene) {
        scene.getResourceManager().unpublish(BaseResources.RECORDING, KEY);
    }

    public @Nullable String failure() {
        return failure;
    }

    private void accept(RecordingMeta meta, ReplayScene scene) {
        MinecraftPlatform platform = MinecraftPlatform.get();
        if (meta.protocolVersion() != platform.protocolVersion()) {
            failure = "This reel was recorded on Minecraft " + meta.minecraftVersion() + " (protocol "
                + meta.protocolVersion() + ") and this server runs " + platform.minecraftVersion() + " (protocol "
                + platform.protocolVersion() + "). Convert it with the craftreel converter first.";
            throw new IllegalStateException(failure);
        }
        scene.getResourceManager().publish(BaseResources.RECORDING, KEY, meta);
    }

}
