package dev.tommyjs.craftreel.protocol.block;

import dev.tommyjs.reel.track.TrackModel;
import org.jetbrains.annotations.NotNull;

public class BlockOverlaysModel implements TrackModel<BlockOverlays, BlockOverlayChange> {

    @Override
    public @NotNull BlockOverlays applyDelta(@NotNull BlockOverlays state, @NotNull BlockOverlayChange delta) {
        return state.apply(delta);
    }

    @Override
    public @NotNull BlockOverlays cloneState(@NotNull BlockOverlays state) {
        return state;
    }

    @Override
    public @NotNull BlockOverlayChange reverse(@NotNull BlockOverlayChange delta) {
        return delta.reverse();
    }

}
