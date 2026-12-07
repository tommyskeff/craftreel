package dev.tommyjs.craftreel.replay.base.actor;

import fr.mrmicky.fastboard.FastBoard;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

final class FastSidebarBoard implements SidebarBoard {

    private final FastBoard board;

    FastSidebarBoard(@NotNull Player player) {
        this.board = new FastBoard(player);
    }

    @Override
    public void update(@NotNull String title, @NotNull List<String> lines) {
        board.updateTitle(title);
        board.updateLines(lines);
    }

    @Override
    public void delete() {
        board.delete();
    }

    @Override
    public boolean isDeleted() {
        return board.isDeleted();
    }

}
