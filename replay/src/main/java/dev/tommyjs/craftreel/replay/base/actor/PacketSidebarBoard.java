package dev.tommyjs.craftreel.replay.base.actor;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.protocol.score.ScoreFormat;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDisplayScoreboard;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerResetScore;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerScoreboardObjective.ObjectiveMode;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerScoreboardObjective.RenderType;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerScoreboardObjective;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerUpdateScore;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

final class PacketSidebarBoard implements SidebarBoard {

    private static final int SIDEBAR_SLOT = 1;

    private final Player player;
    private final String objective;
    private String title;
    private List<String> lines = new ArrayList<>();
    private boolean created;
    private boolean deleted;

    PacketSidebarBoard(@NotNull Player player) {
        this.player = player;
        this.objective = "craftreel-" + Integer.toHexString(System.identityHashCode(this));
    }

    @Override
    public void update(@NotNull String title, @NotNull List<String> lines) {
        if (deleted) {
            return;
        }
        if (!created) {
            send(new WrapperPlayServerScoreboardObjective(objective, ObjectiveMode.CREATE, text(title),
                RenderType.INTEGER, ScoreFormat.blankScore()));
            send(new WrapperPlayServerDisplayScoreboard(SIDEBAR_SLOT, objective));
            created = true;
        } else if (!title.equals(this.title)) {
            send(new WrapperPlayServerScoreboardObjective(objective, ObjectiveMode.UPDATE, text(title),
                RenderType.INTEGER, ScoreFormat.blankScore()));
        }
        this.title = title;

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            boolean moved = lines.size() != this.lines.size();
            if (moved || i >= this.lines.size() || !Objects.equals(line, this.lines.get(i))) {
                send(new WrapperPlayServerUpdateScore(entry(i), WrapperPlayServerUpdateScore.Action.CREATE_OR_UPDATE_ITEM,
                    objective, lines.size() - i, text(line), null));
            }
        }
        for (int i = lines.size(); i < this.lines.size(); i++) {
            send(new WrapperPlayServerResetScore(entry(i), objective));
        }
        this.lines = new ArrayList<>(lines);
    }

    @Override
    public void delete() {
        if (deleted) {
            return;
        }
        deleted = true;
        if (created && player.isOnline()) {
            send(new WrapperPlayServerScoreboardObjective(objective, ObjectiveMode.REMOVE, Component.empty(), null));
        }
    }

    @Override
    public boolean isDeleted() {
        return deleted;
    }

    private static String entry(int line) {
        return "line-" + line;
    }

    private static Component text(String legacy) {
        return LegacyComponentSerializer.legacySection().deserialize(legacy);
    }

    private void send(PacketWrapper<?> packet) {
        PacketEvents.getAPI().getPlayerManager().sendPacket(player, packet);
    }

}
