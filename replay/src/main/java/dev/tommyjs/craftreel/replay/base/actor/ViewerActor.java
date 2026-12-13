package dev.tommyjs.craftreel.replay.base.actor;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.chat.ChatTypes;
import com.github.retrooper.packetevents.protocol.chat.message.ChatMessageLegacy;
import com.github.retrooper.packetevents.protocol.chat.message.ChatMessage_v1_16;
import com.github.retrooper.packetevents.protocol.sound.SoundCategory;
import com.github.retrooper.packetevents.protocol.sound.Sounds;
import com.github.retrooper.packetevents.util.Vector3d;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerActionBar;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerBossBar;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerChatMessage;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerInitializeWorldBorder;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSoundEffect;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerWorldBorder;
import dev.tommyjs.craftreel.platform.MinecraftPlatform;
import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.viewer.BossBarState;
import dev.tommyjs.craftreel.protocol.viewer.ViewerBorder;
import dev.tommyjs.craftreel.protocol.viewer.ViewerEnvironment;
import dev.tommyjs.craftreel.protocol.viewer.ViewerSound;
import dev.tommyjs.craftreel.replay.base.BaseResources;
import dev.tommyjs.craftreel.replay.handler.SpectatorRegistry;
import dev.tommyjs.craftreel.replay.reference.ViewerContext;
import dev.tommyjs.craftreel.replay.reference.ViewerSet;
import dev.tommyjs.craftreel.util.Identifier;
import dev.tommyjs.reel.scene.AbstractActor;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.WorldBorder;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class ViewerActor extends AbstractActor implements ViewerContext {

    private static final int PORTAL_TELEPORT_BOUNDARY = 29999984;

    private final UUID bossBarId = UUID.randomUUID();
    private final ViewerSet viewers = new ViewerSet();
    private final Set<UUID> showingBossBar = new HashSet<>();
    private Identifier id;
    private BossBarState bossBar = BossBarState.HIDDEN;
    private ViewerEnvironment environment = ViewerEnvironment.NONE;

    @Override
    protected void configure() {
        onCreate(CraftReelProtocol.Tracks.VIEWER_META, meta -> {
            id = meta.id();
            scene.getResourceManager().publish(BaseResources.VIEWER, id, this);
        });

        onState(CraftReelProtocol.Tracks.BOSS_BAR, true, state -> {
            bossBar = state;
            viewers.online().forEach(this::paintBossBar);
        });
        onEvent(CraftReelProtocol.Tracks.ACTION_BAR, true, bar ->
            viewers.online().forEach(viewer -> send(viewer, actionBar(bar.text(), serverVersion()))));
        onState(CraftReelProtocol.Tracks.VIEWER_ENVIRONMENT, true, next -> {
            ViewerEnvironment previous = environment;
            environment = next;
            viewers.online().forEach(viewer -> applyEnvironment(viewer, previous));
        });
        onEvent(CraftReelProtocol.Tracks.VIEWER_SOUND, true, this::playSound);

        onDestroy(() -> {
            if (id != null) {
                for (SpectatorRegistry registry : scene.getResourceManager().getResources(BaseResources.SPECTATORS)) {
                    registry.purge(this);
                }
                scene.getResourceManager().unpublish(BaseResources.VIEWER, id);
            }
            viewers.online().forEach(this::reset);
            viewers.clear();
            showingBossBar.clear();
        });
    }

    @Override
    public @NotNull Identifier id() {
        return id;
    }

    @Override
    public void addViewer(@NotNull Player player) {
        if (viewers.add(player)) {
            paintBossBar(player);
            applyEnvironment(player, ViewerEnvironment.NONE);
        }
    }

    @Override
    public void removeViewer(@NotNull Player player) {
        if (viewers.remove(player) && player.isOnline()) {
            reset(player);
        }
    }

    private void paintBossBar(Player viewer) {
        if (serverVersion().isOlderThan(ServerVersion.V_1_9)) {
            return;
        }
        boolean showing = showingBossBar.contains(viewer.getUniqueId());
        if (bossBar.shown() && !showing) {
            showingBossBar.add(viewer.getUniqueId());
            send(viewer, bossBarPacket(WrapperPlayServerBossBar.Action.ADD));
        } else if (bossBar.shown()) {
            send(viewer, bossBarPacket(WrapperPlayServerBossBar.Action.UPDATE_TITLE));
            send(viewer, bossBarPacket(WrapperPlayServerBossBar.Action.UPDATE_HEALTH));
            send(viewer, bossBarPacket(WrapperPlayServerBossBar.Action.UPDATE_STYLE));
        } else if (showing) {
            hideBossBar(viewer);
        }
    }

    private void hideBossBar(Player viewer) {
        if (showingBossBar.remove(viewer.getUniqueId())) {
            send(viewer, bossBarPacket(WrapperPlayServerBossBar.Action.REMOVE));
        }
    }

    private WrapperPlayServerBossBar bossBarPacket(WrapperPlayServerBossBar.Action action) {
        WrapperPlayServerBossBar packet = new WrapperPlayServerBossBar(bossBarId, action);
        packet.setTitle(bossBar.text());
        packet.setHealth(bossBar.progress());
        packet.setColor(bossBar.colour());
        packet.setOverlay(BossBar.Overlay.PROGRESS);
        packet.setFlags(EnumSet.noneOf(BossBar.Flag.class));
        return packet;
    }

    private void applyEnvironment(Player viewer, ViewerEnvironment previous) {
        if (environment.time().isPresent()) {
            viewer.setPlayerTime(environment.time().getAsLong(), false);
        } else if (previous.time().isPresent()) {
            viewer.resetPlayerTime();
        }
        if (environment.border().isPresent()) {
            send(viewer, border(environment.border().get(), serverVersion()));
        } else if (previous.border().isPresent()) {
            send(viewer, border(worldBorder(viewer), serverVersion()));
        }
    }

    private void reset(Player viewer) {
        hideBossBar(viewer);
        if (environment.time().isPresent()) {
            viewer.resetPlayerTime();
        }
        if (environment.border().isPresent()) {
            send(viewer, border(worldBorder(viewer), serverVersion()));
        }
    }

    private void playSound(ViewerSound sound) {
        for (Player viewer : viewers.online()) {
            Location location = viewer.getLocation();
            PacketWrapper<?> packet;
            try {
                String name = MinecraftPlatform.get().replay().soundName(sound.sound());
                packet = new WrapperPlayServerSoundEffect(Sounds.getByNameOrCreate(name), SoundCategory.MASTER,
                    new Vector3d(location.getX(), location.getY(), location.getZ()), sound.volume(), sound.pitch());
            } catch (RuntimeException e) {
                return;
            }
            send(viewer, packet);
        }
    }

    static @NotNull PacketWrapper<?> actionBar(@NotNull Component text, @NotNull ServerVersion version) {
        if (version.isNewerThanOrEquals(ServerVersion.V_1_17)) {
            return new WrapperPlayServerActionBar(text);
        }
        if (version.isNewerThanOrEquals(ServerVersion.V_1_16)) {
            return new WrapperPlayServerChatMessage(new ChatMessage_v1_16(text, ChatTypes.GAME_INFO, new UUID(0, 0)));
        }
        return new WrapperPlayServerChatMessage(new ChatMessageLegacy(text, ChatTypes.GAME_INFO));
    }

    static @NotNull PacketWrapper<?> border(@NotNull ViewerBorder border, @NotNull ServerVersion version) {
        if (version.isNewerThanOrEquals(ServerVersion.V_1_17)) {
            return new WrapperPlayServerInitializeWorldBorder(border.centerX(), border.centerZ(), border.size(),
                border.size(), 0, PORTAL_TELEPORT_BOUNDARY, 5, 15);
        }
        return new WrapperPlayServerWorldBorder(border.centerX(), border.centerZ(), border.size(), border.size(), 0,
            PORTAL_TELEPORT_BOUNDARY, 15, 5);
    }

    private static ViewerBorder worldBorder(Player viewer) {
        WorldBorder border = viewer.getWorld().getWorldBorder();
        return new ViewerBorder(border.getCenter().getX(), border.getCenter().getZ(), border.getSize());
    }

    private static void send(Player viewer, PacketWrapper<?> packet) {
        PacketEvents.getAPI().getPlayerManager().sendPacket(viewer, packet);
    }

    private static ServerVersion serverVersion() {
        return PacketEvents.getAPI().getServerManager().getVersion();
    }

}
