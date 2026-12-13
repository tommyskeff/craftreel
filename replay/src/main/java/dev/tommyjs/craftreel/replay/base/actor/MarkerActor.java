package dev.tommyjs.craftreel.replay.base.actor;

import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.marker.Marker;
import dev.tommyjs.craftreel.replay.base.BaseResources;
import dev.tommyjs.craftreel.replay.base.ReplayMarkers;
import dev.tommyjs.craftreel.replay.handler.SpectatorRegistry;
import dev.tommyjs.craftreel.replay.reference.ViewerContext;
import dev.tommyjs.craftreel.replay.reference.ViewerSet;
import dev.tommyjs.craftreel.util.Identifier;
import dev.tommyjs.reel.scene.AbstractActor;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class MarkerActor extends AbstractActor implements ViewerContext {

    private Identifier id;
    private final ViewerSet viewers = new ViewerSet();

    @Override
    protected void configure() {
        onCreate(CraftReelProtocol.Tracks.MARKERS_META, meta -> {
            id = meta.id();
            scene.getResourceManager().publish(BaseResources.MARKERS, id, this);
        });

        onState(CraftReelProtocol.Tracks.MARKER_LIST, true, list -> markers().update(list.markers()));
        onEvent(CraftReelProtocol.Tracks.MARKER, true, this::reached);

        onDestroy(() -> {
            if (id != null) {
                for (SpectatorRegistry registry : scene.getResourceManager().getResources(BaseResources.SPECTATORS)) {
                    registry.purge(this);
                }
                scene.getResourceManager().unpublish(BaseResources.MARKERS, id);
            }
            viewers.clear();
        });
    }

    @Override
    public @NotNull Identifier id() {
        return id;
    }

    @Override
    public void addViewer(@NotNull Player player) {
        viewers.add(player);
    }

    @Override
    public void removeViewer(@NotNull Player player) {
        viewers.remove(player);
    }

    private ReplayMarkers markers() {
        return ReplayMarkers.of(scene.getResourceManager());
    }

    private void reached(Marker marker) {
        String message = ChatColor.GRAY + "Marker: " + marker.name();
        for (Player viewer : viewers.online()) {
            viewer.sendMessage(message);
        }
        markers().reached(marker);
    }

}
