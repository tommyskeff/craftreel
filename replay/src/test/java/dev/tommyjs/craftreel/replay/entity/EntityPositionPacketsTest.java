package dev.tommyjs.craftreel.replay.entity;

import com.github.retrooper.packetevents.manager.server.ServerVersion;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntityPositionPacketsTest {

    @Test
    void legacyServersKeepTeleportEntity() {
        assertFalse(EntityPositionPackets.usesPositionSync(ServerVersion.V_1_8_8));
        assertFalse(EntityPositionPackets.usesPositionSync(ServerVersion.V_1_21_1));
    }

    @Test
    void newerServersResetTheClientBaseWithPositionSync() {
        assertTrue(EntityPositionPackets.usesPositionSync(ServerVersion.V_1_21_2));
        assertTrue(EntityPositionPackets.usesPositionSync(ServerVersion.V_26_3));
    }

}
