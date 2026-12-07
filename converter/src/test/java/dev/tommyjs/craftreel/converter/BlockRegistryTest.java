package dev.tommyjs.craftreel.converter;

import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.protocol.world.states.WrappedBlockState;
import dev.tommyjs.arcade.mcv.mappings.registry.BlockStateRegistry;
import dev.tommyjs.craftreel.converter.data.PacketEventsRuntime;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class BlockRegistryTest {

    @Test
    void mcvStateIdsMatchThe26_3ProtocolIds() {
        PacketEventsRuntime.start();
        BlockStateRegistry registry = BlockStateRegistry.instance();
        int facingStates = 0;
        for (int state = 0; state < registry.stateCount(); state++) {
            WrappedBlockState protocol = WrappedBlockState.getByGlobalId(ClientVersion.V_26_3, state, false);
            assertNotNull(protocol, "packetevents has no 26.3 block state " + state);
            assertEquals(registry.blockName(state), "minecraft:" + protocol.getType().getName(),
                "block state " + state);
            String facing = registry.property(state, "facing");
            if (facing != null && registry.blockName(state).endsWith("_stairs")) {
                assertEquals(facing, protocol.getFacing().name().toLowerCase(Locale.ROOT), "block state " + state);
                facingStates++;
            }
        }
        assertEquals(true, facingStates > 0);
    }

}
