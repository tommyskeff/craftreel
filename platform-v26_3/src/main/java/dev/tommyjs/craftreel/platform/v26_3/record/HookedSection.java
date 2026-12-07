package dev.tommyjs.craftreel.platform.v26_3.record;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;

final class HookedSection extends LevelChunkSection {

    private final ModernWorldHook hook;
    private final int originX;
    private final int originY;
    private final int originZ;

    @SuppressWarnings("unchecked")
    HookedSection(LevelChunkSection section, ModernWorldHook hook, int originX, int originY, int originZ) {
        super(section.getStates(), (PalettedContainer<Holder<Biome>>) section.getBiomes());
        this.hook = hook;
        this.originX = originX;
        this.originY = originY;
        this.originZ = originZ;
    }

    ModernWorldHook hook() {
        return hook;
    }

    @Override
    public BlockState setBlockState(int sectionX, int sectionY, int sectionZ, BlockState state, boolean checkThreading) {
        BlockState previous = super.setBlockState(sectionX, sectionY, sectionZ, state, checkThreading);
        if (previous != state) {
            hook.blockChanged(originX + sectionX, originY + sectionY, originZ + sectionZ);
        }
        return previous;
    }

}
