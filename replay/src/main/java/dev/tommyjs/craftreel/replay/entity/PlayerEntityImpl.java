package dev.tommyjs.craftreel.replay.entity;

import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes;
import com.github.retrooper.packetevents.protocol.player.GameMode;
import com.github.retrooper.packetevents.protocol.player.UserProfile;
import com.github.retrooper.packetevents.util.Vector3d;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDestroyEntities;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfo.Action;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfo.PlayerData;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfo;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfoRemove;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfoUpdate;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSpawnEntity;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSpawnPlayer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

class PlayerEntityImpl extends AbstractVirtualEntity implements PlayerEntity {

    private final UserProfile profile;
    private @Nullable Duration tablistLinger = Duration.ofSeconds(3);
    private boolean tablistManaged = true;
    private final Map<UUID, Long> lingerDeadlines = new ConcurrentHashMap<>();

    PlayerEntityImpl(@NotNull EntityTrackerImpl tracker, int entityId, @NotNull UserProfile profile, @NotNull EntityPose pose) {
        super(tracker, entityId, pose);
        this.profile = profile;
    }

    @Override
    public void setTablistLinger(@Nullable Duration linger) {
        this.tablistLinger = linger;
    }

    @Override
    public void setTablistManaged(boolean managed) {
        this.tablistManaged = managed;
    }

    @Override
    protected void sendSpawn(@NotNull Player viewer) {
        if (tablistManaged) {
            send(viewer, addInfo());
        }
        if (serverVersion().isNewerThanOrEquals(ServerVersion.V_1_20_2)) {
            send(viewer, new WrapperPlayServerSpawnEntity(entityId, Optional.of(profile.getUUID()), EntityTypes.PLAYER,
                new Vector3d(pose().x(), pose().y(), pose().z()), pose().pitch(), pose().yaw(), pose().headYaw(), 0,
                Optional.empty()));
        } else {
            send(viewer, new WrapperPlayServerSpawnPlayer(entityId, profile.getUUID(), location(), Collections.emptyList()));
        }
        if (tablistManaged && tablistLinger != null) {
            lingerDeadlines.put(viewer.getUniqueId(), System.currentTimeMillis() + tablistLinger.toMillis());
        }
    }

    @Override
    protected void sendDestroy(@NotNull Player viewer) {
        send(viewer, new WrapperPlayServerDestroyEntities(entityId));
        UUID uuid = viewer.getUniqueId();
        if (lingerDeadlines.remove(uuid) != null) {
            send(viewer, removeInfo());
        }
    }

    @Override
    protected @NotNull Object spawnIdentity() {
        return List.of(PlayerEntityImpl.class, profile.getUUID());
    }

    @Override
    protected void onHandOff(@NotNull Player viewer, @NotNull AbstractVirtualEntity successor) {
        Long deadline = lingerDeadlines.remove(viewer.getUniqueId());
        if (deadline == null) {
            return;
        }
        if (successor instanceof PlayerEntityImpl player && player.tablistManaged) {
            player.lingerDeadlines.put(viewer.getUniqueId(), deadline);
            return;
        }
        send(viewer, removeInfo());
    }

    @Override
    protected void onTick() {
        long now = System.currentTimeMillis();
        for (Map.Entry<UUID, Long> entry : lingerDeadlines.entrySet()) {
            if (entry.getValue() <= now) {
                UUID uuid = entry.getKey();
                lingerDeadlines.remove(uuid);
                Player player = Bukkit.getPlayer(uuid);
                if (player == null || !player.isOnline()) continue;
                send(player, removeInfo());
            }
        }
    }

    private @NotNull PacketWrapper<?> addInfo() {
        if (serverVersion().isNewerThanOrEquals(ServerVersion.V_1_19_3)) {
            return new WrapperPlayServerPlayerInfoUpdate(WrapperPlayServerPlayerInfoUpdate.Action.ADD_PLAYER,
                new WrapperPlayServerPlayerInfoUpdate.PlayerInfo(profile, false, 0, GameMode.SURVIVAL, null, null));
        }
        return new WrapperPlayServerPlayerInfo(Action.ADD_PLAYER, List.of(new PlayerData(null, profile, GameMode.SURVIVAL, 0)));
    }

    private @NotNull PacketWrapper<?> removeInfo() {
        if (serverVersion().isNewerThanOrEquals(ServerVersion.V_1_19_3)) {
            return new WrapperPlayServerPlayerInfoRemove(profile.getUUID());
        }
        return new WrapperPlayServerPlayerInfo(Action.REMOVE_PLAYER, List.of(new PlayerData(null, profile, GameMode.SURVIVAL, 0)));
    }

    @Override
    protected boolean pinWhileFrozen() {
        return false;
    }

    @Override
    protected boolean tracksHealth() {
        return true;
    }

}
