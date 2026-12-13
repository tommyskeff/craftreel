package dev.tommyjs.craftreel.platform.v1_8.replay;

import dev.tommyjs.craftreel.platform.replay.ReplayWorld;
import dev.tommyjs.craftreel.platform.v1_8.dynworld.block.BlockState;
import dev.tommyjs.craftreel.platform.v1_8.dynworld.region.CapturedRegion;
import dev.tommyjs.craftreel.platform.v1_8.dynworld.region.PasteOptions;
import dev.tommyjs.craftreel.platform.v1_8.dynworld.world.DynamicWorld;
import dev.tommyjs.craftreel.platform.v1_8.dynworld.world.DynamicWorldManager;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

final class LegacyReplayWorld implements ReplayWorld {

    private static final int SECTIONS = 16;
    private static final int SECTION_SIZE = 16;

    private final DynamicWorld world;

    LegacyReplayWorld(@NotNull World.Environment environment) {
        this.world = DynamicWorld.builder()
            .setName("replay-" + UUID.randomUUID())
            .setEnvironment(environment)
            .setGameMode(GameMode.CREATIVE)
            .create();
    }

    @Override
    public @NotNull World bukkitWorld() {
        return world.getBukkitWorld();
    }

    @Override
    public int minSectionY() {
        return 0;
    }

    @Override
    public int maxSectionY() {
        return SECTIONS;
    }

    @Override
    public void setSection(int chunkX, int sectionY, int chunkZ, int @NotNull [] states) {
        char[] blocks = new char[states.length];
        for (int index = 0; index < states.length; index++) {
            blocks[index] = (char) states[index];
        }
        CapturedRegion region = CapturedRegion.empty(SECTION_SIZE, SECTION_SIZE, SECTION_SIZE, 0, 0, 0);
        region.setSection(0, 0, 0, blocks);
        world.setRegion(region, chunkX << 4, sectionY << 4, chunkZ << 4, PasteOptions.create());
    }

    @Override
    public int getBlock(int x, int y, int z) {
        BlockState block = world.getBlock(x, y, z);
        return block.getId() << 4 | block.getData();
    }

    @Override
    public void setBlock(int x, int y, int z, int state) {
        world.setBlock(x, y, z, BlockState.of(state >> 4, state & 15));
    }

    @Override
    public void setBlockEntity(int x, int y, int z, byte @NotNull [] nbt) {
        BlockEntityAccess.load(world.getBukkitWorld(), x, y, z, nbt);
    }

    @Override
    public void removeBlockEntity(int x, int y, int z) {
        BlockEntityAccess.remove(world.getBukkitWorld(), x, y, z);
    }

    @Override
    public boolean isActive() {
        return world.isActive();
    }

    @Override
    public void close() {
        DynamicWorldManager.DEFAULT.unload(world);
    }

}
