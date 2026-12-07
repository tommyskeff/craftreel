package dev.tommyjs.craftreel.replay.base.actor;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.manager.server.ServerVersion;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

interface SidebarBoard {

    static @NotNull SidebarBoard create(@NotNull Player player) {
        if (PacketEvents.getAPI().getServerManager().getVersion().isNewerThanOrEquals(ServerVersion.V_1_20_3)) {
            return new PacketSidebarBoard(player);
        }
        return new FastSidebarBoard(player);
    }

    void update(@NotNull String title, @NotNull List<String> lines);

    void delete();

    boolean isDeleted();

}
