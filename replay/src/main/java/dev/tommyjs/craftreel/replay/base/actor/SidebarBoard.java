package dev.tommyjs.craftreel.replay.base.actor;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

interface SidebarBoard {

    static @NotNull SidebarBoard create(@NotNull Player player) {
        if (PacketEvents.getAPI().getServerManager().getVersion().isNewerThanOrEquals(ServerVersion.V_1_20_3)) {
            // the viewer may be on an older client through ViaVersion; packetevents reports its real version
            ClientVersion client = PacketEvents.getAPI().getPlayerManager().getClientVersion(player);
            return new PacketSidebarBoard(player, legacyClient(client));
        }
        return new FastSidebarBoard(player);
    }

    /** Whether the client can't render score display names and needs lines drawn with team prefixes. */
    static boolean legacyClient(@Nullable ClientVersion client) {
        return client == null || !client.isRelease() || client.isOlderThan(ClientVersion.V_1_20_3);
    }

    void update(@NotNull String title, @NotNull List<String> lines);

    void delete();

    boolean isDeleted();

}
