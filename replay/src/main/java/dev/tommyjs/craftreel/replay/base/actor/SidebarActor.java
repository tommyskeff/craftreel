package dev.tommyjs.craftreel.replay.base.actor;

import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.replay.ViewerHandover;
import dev.tommyjs.craftreel.replay.base.BaseResources;
import dev.tommyjs.craftreel.replay.base.ViewerContexts;
import dev.tommyjs.craftreel.replay.handler.SpectatorRegistry;
import dev.tommyjs.craftreel.replay.reference.ViewerContext;
import dev.tommyjs.craftreel.util.Identifier;
import dev.tommyjs.reel.scene.AbstractActor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class SidebarActor extends AbstractActor implements ViewerContext {

    private Identifier id;
    private boolean published;
    private List<Component> content = new ArrayList<>();
    private final Map<UUID, SidebarBoard> boards = new LinkedHashMap<>();

    @Override
    protected void configure() {
        onCreate(CraftReelProtocol.Tracks.SIDEBAR_META, meta -> id = meta.id());

        onState(CraftReelProtocol.Tracks.SIDEBAR, true, state -> {
            content = new ArrayList<>(state.lines());
            if (!published && id != null) {
                scene.getResourceManager().publish(BaseResources.SIDEBAR, id, this);
                published = true;
            }
        });

        onFrame(this::refreshBoards);

        onDestroy(() -> {
            if (id != null && published) {
                for (SpectatorRegistry registry : scene.getResourceManager().getResources(BaseResources.SPECTATORS)) {
                    registry.purge(this);
                }
                scene.getResourceManager().unpublish(BaseResources.SIDEBAR, id);
            }
            for (SidebarBoard board : boards.values()) {
                board.delete();
            }
            boards.clear();
        });
    }

    @Override
    public @NotNull Identifier id() {
        return id;
    }

    @Override
    public void addViewer(@NotNull Player player) {
        ViewerContexts.makeExclusive(scene.getResourceManager(), BaseResources.SIDEBAR, this, player);
        SidebarBoard board = boards.computeIfAbsent(player.getUniqueId(), id -> SidebarBoard.create(player));
        paint(board);
    }

    @Override
    public void removeViewer(@NotNull Player player) {
        SidebarBoard board = boards.remove(player.getUniqueId());
        if (board != null) {
            board.delete();
        }
    }

    @Override
    public void handOff(@NotNull Player player, @NotNull ViewerHandover handover) {
        SidebarBoard board = boards.remove(player.getUniqueId());
        if (board != null) {
            handover.hold(SidebarActor.class, board, board::delete);
        }
    }

    @Override
    public void takeOver(@NotNull Player player, @NotNull ViewerHandover handover) {
        SidebarBoard board = handover.take(SidebarActor.class, SidebarBoard.class);
        if (board == null || board.isDeleted()) {
            addViewer(player);
            return;
        }
        ViewerContexts.makeExclusive(scene.getResourceManager(), BaseResources.SIDEBAR, this, player);
        boards.put(player.getUniqueId(), board);
        paint(board);
    }

    private void refreshBoards() {
        Iterator<Map.Entry<UUID, SidebarBoard>> it = boards.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, SidebarBoard> entry = it.next();
            SidebarBoard board = entry.getValue();
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player == null || !player.isOnline() || board.isDeleted()) {
                board.delete();
                it.remove();
                continue;
            }
            paint(board);
        }
    }

    private void paint(SidebarBoard board) {
        if (board.isDeleted()) {
            return;
        }
        board.update(title(content), render(content));
    }

    protected @NotNull String title(@NotNull List<Component> content) {
        return content.isEmpty() ? "" : LegacyComponentSerializer.legacySection().serialize(content.get(0));
    }

    protected @NotNull List<String> render(@NotNull List<Component> content) {
        List<String> lines = new ArrayList<>(Math.max(0, content.size() - 1));
        for (int i = 1; i < content.size(); i++) {
            lines.add(LegacyComponentSerializer.legacySection().serialize(content.get(i)));
        }
        return lines;
    }

}
