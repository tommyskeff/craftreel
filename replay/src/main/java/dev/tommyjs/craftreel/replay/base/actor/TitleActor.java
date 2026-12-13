package dev.tommyjs.craftreel.replay.base.actor;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerClearTitles;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetTitleSubtitle;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetTitleText;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetTitleTimes;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTitle.TitleAction;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTitle;
import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.title.Title;
import dev.tommyjs.craftreel.protocol.title.TitleUpdate;
import dev.tommyjs.craftreel.replay.base.BaseResources;
import dev.tommyjs.craftreel.replay.handler.SpectatorRegistry;
import dev.tommyjs.craftreel.replay.reference.ViewerContext;
import dev.tommyjs.craftreel.replay.reference.ViewerSet;
import dev.tommyjs.craftreel.util.Identifier;
import dev.tommyjs.reel.scene.AbstractActor;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public final class TitleActor extends AbstractActor implements ViewerContext {

    private Identifier id;
    private final ViewerSet viewers = new ViewerSet();

    @Override
    protected void configure() {
        onCreate(CraftReelProtocol.Tracks.TEXT_META, meta -> {
            id = meta.id();
            scene.getResourceManager().publish(BaseResources.TITLE, id, this);
        });

        onEvent(CraftReelProtocol.Tracks.TITLE, this::broadcast);
        onEvent(CraftReelProtocol.Tracks.TITLE_UPDATE, this::update);

        onDestroy(() -> {
            if (id != null) {
                for (SpectatorRegistry registry : scene.getResourceManager().getResources(BaseResources.SPECTATORS)) {
                    registry.purge(this);
                }
                scene.getResourceManager().unpublish(BaseResources.TITLE, id);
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

    private void broadcast(Title title) {
        send(packets(title, serverVersion()));
    }

    private void update(TitleUpdate update) {
        send(packets(update, serverVersion()));
    }

    private void send(List<PacketWrapper<?>> packets) {
        for (Player viewer : viewers.online()) {
            for (PacketWrapper<?> packet : packets) {
                PacketEvents.getAPI().getPlayerManager().sendPacket(viewer, packet);
            }
        }
    }

    static @NotNull List<PacketWrapper<?>> packets(@NotNull Title title, @NotNull ServerVersion version) {
        if (version.isNewerThanOrEquals(ServerVersion.V_1_17)) {
            return List.of(
                new WrapperPlayServerSetTitleTimes(title.fadeIn(), title.stay(), title.fadeOut()),
                new WrapperPlayServerSetTitleSubtitle(title.subtitle()),
                new WrapperPlayServerSetTitleText(title.title()));
        }
        return List.of(
            new WrapperPlayServerTitle(TitleAction.SET_TIMES_AND_DISPLAY,
                (Component) null, null, null, title.fadeIn(), title.stay(), title.fadeOut()),
            new WrapperPlayServerTitle(TitleAction.SET_SUBTITLE, null, title.subtitle(), null, 0, 0, 0),
            new WrapperPlayServerTitle(TitleAction.SET_TITLE, title.title(), null, null, 0, 0, 0));
    }

    static @NotNull List<PacketWrapper<?>> packets(@NotNull TitleUpdate update, @NotNull ServerVersion version) {
        boolean modern = version.isNewerThanOrEquals(ServerVersion.V_1_17);
        if (update instanceof TitleUpdate.Text text) {
            return List.of(modern
                ? new WrapperPlayServerSetTitleText(text.title())
                : new WrapperPlayServerTitle(TitleAction.SET_TITLE, text.title(), null, null, 0, 0, 0));
        }
        if (update instanceof TitleUpdate.Subtitle subtitle) {
            return List.of(modern
                ? new WrapperPlayServerSetTitleSubtitle(subtitle.subtitle())
                : new WrapperPlayServerTitle(TitleAction.SET_SUBTITLE, null, subtitle.subtitle(), null, 0, 0, 0));
        }
        if (update instanceof TitleUpdate.Times times) {
            return List.of(modern
                ? new WrapperPlayServerSetTitleTimes(times.fadeIn(), times.stay(), times.fadeOut())
                : new WrapperPlayServerTitle(TitleAction.SET_TIMES_AND_DISPLAY, (Component) null, null, null,
                    times.fadeIn(), times.stay(), times.fadeOut()));
        }
        if (update instanceof TitleUpdate.Clear clear) {
            return List.of(modern
                ? new WrapperPlayServerClearTitles(clear.reset())
                : new WrapperPlayServerTitle(clear.reset() ? TitleAction.RESET : TitleAction.HIDE,
                    (Component) null, null, null, 0, 0, 0));
        }
        return List.of();
    }

    private static ServerVersion serverVersion() {
        return PacketEvents.getAPI().getServerManager().getVersion();
    }

}
