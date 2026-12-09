package dev.tommyjs.craftreel.replay.entity;

import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.entity.EntityPositionData;
import com.github.retrooper.packetevents.protocol.world.Location;
import com.github.retrooper.packetevents.util.Vector3d;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityPositionSync;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityTeleport;
import org.jetbrains.annotations.NotNull;

final class EntityPositionPackets {

    private EntityPositionPackets() {
    }

    /**
     * An absolute position update. From 1.21.2 the client decodes relative moves against a base
     * that {@code teleport_entity} leaves untouched; only spawning and {@code entity_position_sync}
     * reset it. Teleporting a replayed entity there made its next relative move snap it back
     * relative to where it was before the seek, so newer servers send a position sync instead.
     */
    static @NotNull PacketWrapper<?> absolute(@NotNull ServerVersion version, int entityId, @NotNull Location at) {
        if (usesPositionSync(version)) {
            return new WrapperPlayServerEntityPositionSync(entityId,
                new EntityPositionData(at.getPosition(), new Vector3d(), at.getYaw(), at.getPitch()), true);
        }
        return new WrapperPlayServerEntityTeleport(entityId, at, true);
    }

    static boolean usesPositionSync(@NotNull ServerVersion version) {
        return version.isNewerThanOrEquals(ServerVersion.V_1_21_2);
    }

}
