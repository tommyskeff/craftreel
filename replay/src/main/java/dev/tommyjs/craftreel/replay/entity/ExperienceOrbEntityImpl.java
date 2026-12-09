package dev.tommyjs.craftreel.replay.entity;

import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes;
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes;
import com.github.retrooper.packetevents.util.Vector3d;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDestroyEntities;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityMetadata;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSpawnEntity;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSpawnExperienceOrb;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

class ExperienceOrbEntityImpl extends AbstractVirtualEntity implements ExperienceOrbEntity {

    private static final int VALUE_METADATA_INDEX = 8;

    private final int amount;

    ExperienceOrbEntityImpl(@NotNull EntityTrackerImpl tracker, int entityId, @NotNull EntityPose pose, int amount) {
        super(tracker, entityId, pose);
        this.amount = amount;
    }

    @Override
    public int amount() {
        return amount;
    }

    @Override
    protected void sendSpawn(@NotNull Player viewer) {
        if (serverVersion().isNewerThanOrEquals(ServerVersion.V_1_21_5)) {
            send(viewer, new WrapperPlayServerSpawnEntity(entityId, Optional.of(UUID.randomUUID()),
                EntityTypes.EXPERIENCE_ORB, new Vector3d(pose().x(), pose().y(), pose().z()), 0f, 0f, 0f, 0,
                Optional.empty()));
            send(viewer, new WrapperPlayServerEntityMetadata(entityId,
                List.of(new EntityData<>(VALUE_METADATA_INDEX, EntityDataTypes.INT, amount))));
            return;
        }
        send(viewer, new WrapperPlayServerSpawnExperienceOrb(entityId, pose().x(), pose().y(), pose().z(), (short) amount));
    }

    @Override
    protected void sendDestroy(@NotNull Player viewer) {
        send(viewer, new WrapperPlayServerDestroyEntities(entityId));
    }

    @Override
    protected boolean pinWhileFrozen() {
        return true;
    }

    @Override
    protected boolean retainsVelocity() {
        return true;
    }

}
