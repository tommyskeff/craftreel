package dev.tommyjs.craftreel.replay.base.actor;

import dev.tommyjs.craftreel.platform.replay.ReplayWorld;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class BlockOverlayWorldTest {

    private static final int STONE = 16;
    private static final int GLASS = 320;
    private static final int GOLD = 656;
    private static final int CHEST = 864;

    private final MemoryWorld memory = new MemoryWorld();
    private final BlockOverlayWorld world = new BlockOverlayWorld(memory);

    @Test
    void showsTheOverlayAndRestoresTheRecordedBlock() {
        world.setBlock(-5, 70, 20, STONE);
        world.setOverlay(-5, 70, 20, GLASS);

        assertEquals(GLASS, memory.block(-5, 70, 20));
        assertEquals(STONE, world.recordedBlock(-5, 70, 20));
        assertEquals(GLASS, world.overlayAt(-5, 70, 20));

        world.removeOverlay(-5, 70, 20);

        assertEquals(STONE, memory.block(-5, 70, 20));
        assertNull(world.overlayAt(-5, 70, 20));
    }

    @Test
    void keepsTheOverlayWhenTheRecordedBlockChanges() {
        world.setOverlay(1, 64, 1, GLASS);
        world.setBlock(1, 64, 1, STONE);

        assertEquals(GLASS, memory.block(1, 64, 1));
        assertEquals(STONE, world.recordedBlock(1, 64, 1));

        world.removeOverlay(1, 64, 1);
        assertEquals(STONE, memory.block(1, 64, 1));
    }

    @Test
    void appliesOverlaysToEveryWholeSection() {
        world.setOverlay(17, 65, -3, GLASS);
        int[] states = new int[4096];
        Arrays.fill(states, STONE);

        world.setSection(1, 4, -1, states);

        assertEquals(GLASS, memory.block(17, 65, -3));
        assertEquals(STONE, memory.block(16, 65, -3));
        assertEquals(STONE, world.recordedBlock(17, 65, -3));
        assertEquals(STONE, states[1 << 8 | 13 << 4 | 1]);

        world.setSection(1, 4, -1, new int[4096]);
        assertEquals(GLASS, memory.block(17, 65, -3));
        world.removeOverlay(17, 65, -3);
        assertEquals(0, memory.block(17, 65, -3));
    }

    @Test
    void restoresTheRecordedBlockEntity() {
        byte[] nbt = {1, 2, 3};
        world.setBlock(0, 64, 0, CHEST);
        world.setBlockEntity(0, 64, 0, nbt);
        world.setOverlay(0, 64, 0, GOLD);
        memory.blockEntities.clear();

        world.setBlockEntity(0, 64, 0, new byte[]{4});
        assertEquals(Map.of(), memory.blockEntities);

        world.removeOverlay(0, 64, 0);
        assertEquals(CHEST, memory.block(0, 64, 0));
        assertArrayEquals(new byte[]{4}, memory.blockEntities.get(List.of(0, 64, 0)));
    }

    @Test
    void clearsEveryOverlay() {
        world.setBlock(-40, -60, 300, STONE);
        world.setOverlay(-40, -60, 300, GLASS);
        world.setOverlay(2, 100, 2, GOLD);

        world.clearOverlays();

        assertEquals(STONE, memory.block(-40, -60, 300));
        assertEquals(0, memory.block(2, 100, 2));
        assertNull(world.overlayAt(2, 100, 2));
    }

    private static final class MemoryWorld implements ReplayWorld {

        private final Map<List<Integer>, Integer> blocks = new HashMap<>();
        private final Map<List<Integer>, byte[]> blockEntities = new HashMap<>();

        int block(int x, int y, int z) {
            return blocks.getOrDefault(List.of(x, y, z), 0);
        }

        @Override
        public @NotNull World bukkitWorld() {
            throw new UnsupportedOperationException();
        }

        @Override
        public int minSectionY() {
            return -4;
        }

        @Override
        public int maxSectionY() {
            return 20;
        }

        @Override
        public void setSection(int chunkX, int sectionY, int chunkZ, int @NotNull [] states) {
            for (int i = 0; i < states.length; i++) {
                setBlock((chunkX << 4) + (i & 15), (sectionY << 4) + (i >> 8 & 15), (chunkZ << 4) + (i >> 4 & 15),
                    states[i]);
            }
        }

        @Override
        public int getBlock(int x, int y, int z) {
            return block(x, y, z);
        }

        @Override
        public void setBlock(int x, int y, int z, int state) {
            blocks.put(List.of(x, y, z), state);
        }

        @Override
        public void setBlockEntity(int x, int y, int z, byte @NotNull [] nbt) {
            blockEntities.put(List.of(x, y, z), nbt);
        }

        @Override
        public void removeBlockEntity(int x, int y, int z) {
            blockEntities.remove(List.of(x, y, z));
        }

        @Override
        public boolean isActive() {
            return true;
        }

        @Override
        public void close() {
        }

    }

}
