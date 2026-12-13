package dev.tommyjs.craftreel.replay.base.actor;

import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.block.BlockOverlays;
import dev.tommyjs.craftreel.replay.base.BaseResources;
import dev.tommyjs.craftreel.replay.reference.WorldContext;
import dev.tommyjs.craftreel.util.Identifier;
import dev.tommyjs.reel.scene.AbstractActor;

import java.util.Map;

public final class BlockOverlayActor extends AbstractActor {

    private Identifier world;
    private Map<Long, Integer> blocks = Map.of();
    private boolean changed;
    private WorldContext painted;
    private Map<Long, Integer> shown = Map.of();

    @Override
    protected void configure() {
        onCreate(CraftReelProtocol.Tracks.BLOCK_OVERLAY_META, meta -> world = meta.id());
        onState(CraftReelProtocol.Tracks.BLOCK_OVERLAYS, true, overlays -> {
            blocks = overlays.blocks();
            changed = true;
        });
        onFrame(this::paint);
        onDestroy(this::clear);
    }

    private void paint() {
        WorldContext context = world == null ? null : scene.getResourceManager().find(BaseResources.WORLD, world);
        if (context != painted) {
            painted = context;
            shown = Map.of();
            changed = true;
        }
        if (context == null || !changed) {
            return;
        }
        changed = false;
        Map<Long, Integer> wanted = blocks;
        shown.keySet().stream().filter(position -> !wanted.containsKey(position))
            .forEach(position -> context.removeBlockOverlay(BlockOverlays.unpackX(position),
                BlockOverlays.unpackY(position), BlockOverlays.unpackZ(position)));
        wanted.forEach((position, state) -> {
            if (!state.equals(shown.get(position))) {
                context.setBlockOverlay(BlockOverlays.unpackX(position), BlockOverlays.unpackY(position),
                    BlockOverlays.unpackZ(position), state);
            }
        });
        shown = wanted;
    }

    private void clear() {
        if (painted == null || !painted.world().isActive()) {
            return;
        }
        shown.keySet().forEach(position -> painted.removeBlockOverlay(BlockOverlays.unpackX(position),
            BlockOverlays.unpackY(position), BlockOverlays.unpackZ(position)));
        shown = Map.of();
    }

}
