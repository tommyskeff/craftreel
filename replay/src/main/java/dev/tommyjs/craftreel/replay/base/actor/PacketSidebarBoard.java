package dev.tommyjs.craftreel.replay.base.actor;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.protocol.score.ScoreFormat;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDisplayScoreboard;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerResetScore;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerScoreboardObjective.ObjectiveMode;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerScoreboardObjective.RenderType;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerScoreboardObjective;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams.CollisionRule;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams.NameTagVisibility;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams.OptionData;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams.ScoreBoardTeamInfo;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams.TeamMode;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerUpdateScore;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * A sidebar drawn with packets on 1.20.3+ servers.
 *
 * <p>Clients on 1.20.3+ get one score per line whose display name carries the text. Older clients
 * connected through ViaVersion cannot render score display names, so for them each line is an
 * invisible, unique colour-code entry in its own team, with the text in the team prefix and suffix
 * (16 characters each on 1.8-1.12).</p>
 */
final class PacketSidebarBoard implements SidebarBoard {

    private static final int SIDEBAR_SLOT = 1;
    private static final int LEGACY_PART_LENGTH = 16;
    private static final String HEX = "0123456789abcdef";

    private final Player player;
    private final boolean legacy;
    private final String objective;
    private String title;
    private List<String> lines = new ArrayList<>();
    private boolean created;
    private boolean deleted;

    PacketSidebarBoard(@NotNull Player player, boolean legacy) {
        this.player = player;
        this.legacy = legacy;
        // objective and team names are limited to 16 characters on 1.8 clients
        this.objective = "cr-" + Integer.toHexString(System.identityHashCode(this));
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

        boolean moved = lines.size() != this.lines.size();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            boolean added = i >= this.lines.size();
            boolean changed = added || !Objects.equals(line, this.lines.get(i));
            if (legacy) {
                if (added) {
                    send(new WrapperPlayServerTeams(team(i), TeamMode.CREATE, teamInfo(line), legacyEntry(i)));
                } else if (changed) {
                    send(new WrapperPlayServerTeams(team(i), TeamMode.UPDATE, teamInfo(line)));
                }
                if (moved) {
                    send(new WrapperPlayServerUpdateScore(legacyEntry(i), WrapperPlayServerUpdateScore.Action.CREATE_OR_UPDATE_ITEM,
                        objective, lines.size() - i, null, null));
                }
            } else if (moved || changed) {
                send(new WrapperPlayServerUpdateScore(entry(i), WrapperPlayServerUpdateScore.Action.CREATE_OR_UPDATE_ITEM,
                    objective, lines.size() - i, text(line), null));
            }
        }
        for (int i = lines.size(); i < this.lines.size(); i++) {
            if (legacy) {
                send(new WrapperPlayServerResetScore(legacyEntry(i), objective));
                send(new WrapperPlayServerTeams(team(i), TeamMode.REMOVE, Optional.empty()));
            } else {
                send(new WrapperPlayServerResetScore(entry(i), objective));
            }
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
            if (legacy) {
                for (int i = 0; i < lines.size(); i++) {
                    send(new WrapperPlayServerTeams(team(i), TeamMode.REMOVE, Optional.empty()));
                }
            }
        }
    }

    @Override
    public boolean isDeleted() {
        return deleted;
    }

    private String team(int line) {
        return objective + "-" + Integer.toHexString(line);
    }

    private static ScoreBoardTeamInfo teamInfo(String line) {
        String[] parts = splitLegacy(line);
        return new ScoreBoardTeamInfo(Component.empty(), text(parts[0]), text(parts[1]),
            NameTagVisibility.ALWAYS, CollisionRule.ALWAYS, NamedTextColor.WHITE, OptionData.NONE);
    }

    private static String entry(int line) {
        return "line-" + line;
    }

    /**
     * A unique entry that renders as nothing: colour codes spelling out the line number, then a
     * reset so the suffix starts from the default style.
     */
    static @NotNull String legacyEntry(int line) {
        StringBuilder entry = new StringBuilder();
        for (char digit : Integer.toHexString(line).toCharArray()) {
            entry.append('§').append(digit);
        }
        return entry.append("§r").toString();
    }

    /**
     * Splits a legacy-formatted line into a prefix and suffix of at most 16 characters each, never
     * cutting a colour code in half and carrying the prefix's active colour and formatting over to
     * the suffix.
     */
    static @NotNull String[] splitLegacy(@NotNull String line) {
        if (line.length() <= LEGACY_PART_LENGTH) {
            return new String[]{line, ""};
        }
        int cut = line.charAt(LEGACY_PART_LENGTH - 1) == '§' ? LEGACY_PART_LENGTH - 1 : LEGACY_PART_LENGTH;
        String prefix = line.substring(0, cut);
        String suffix = lastColors(prefix) + line.substring(cut);
        if (suffix.length() > LEGACY_PART_LENGTH) {
            suffix = suffix.substring(0, LEGACY_PART_LENGTH);
            if (suffix.charAt(LEGACY_PART_LENGTH - 1) == '§') {
                suffix = suffix.substring(0, LEGACY_PART_LENGTH - 1);
            }
        }
        return new String[]{prefix, suffix};
    }

    /** The colour and formatting codes in effect at the end of {@code text}, like Bukkit's ChatColor.getLastColors. */
    static @NotNull String lastColors(@NotNull String text) {
        StringBuilder codes = new StringBuilder();
        for (int i = text.length() - 2; i >= 0; i--) {
            if (text.charAt(i) != '§') {
                continue;
            }
            char code = Character.toLowerCase(text.charAt(i + 1));
            boolean color = HEX.indexOf(code) >= 0 || code == 'r';
            boolean format = code >= 'k' && code <= 'o';
            if (color || format) {
                codes.insert(0, "§" + code);
            }
            if (color) {
                break;
            }
        }
        return codes.toString();
    }

    private static Component text(String legacy) {
        return LegacyComponentSerializer.legacySection().deserialize(legacy);
    }

    private void send(PacketWrapper<?> packet) {
        PacketEvents.getAPI().getPlayerManager().sendPacket(player, packet);
    }

}
