package dev.tommyjs.craftreel.platform.v26_3.replay;

import dev.tommyjs.arcade.mcv.paper.PooledWorld;
import dev.tommyjs.arcade.mcv.paper.WorldPool;
import dev.tommyjs.craftreel.platform.replay.ReplayWorld;
import dev.tommyjs.craftreel.platform.v26_3.NmsCodecs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.level.storage.TagValueInput;
import org.bukkit.Bukkit;
import org.bukkit.GameRules;
import org.bukkit.World;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class ModernReplayWorld implements ReplayWorld {

    private static final int SECTION_SIZE = 16 * 16 * 16;
    private static final int BLOCK_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE
        | Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS | Block.UPDATE_SKIP_ON_PLACE;

    private final Plugin plugin;
    private final WorldPool pool;
    private final PooledWorld pooled;
    private final World world;
    private final ServerLevel level;
    private final Set<Long> ticketedChunks = new HashSet<>();
    private boolean closed;

    ModernReplayWorld(@NotNull Plugin plugin, @NotNull WorldPool pool, @NotNull PooledWorld pooled) {
        this.plugin = plugin;
        this.pool = pool;
        this.pooled = pooled;
        this.world = pooled.world();
        this.level = ((CraftWorld) world).getHandle();
        world.setGameRule(GameRules.RANDOM_TICK_SPEED, 0);
        world.setGameRule(GameRules.SPREAD_VINES, false);
        world.setGameRule(GameRules.SPAWNER_BLOCKS_WORK, false);
    }

    @Override
    public @NotNull World bukkitWorld() {
        return world;
    }

    @Override
    public int minSectionY() {
        return world.getMinHeight() >> 4;
    }

    @Override
    public int maxSectionY() {
        return world.getMaxHeight() >> 4;
    }

    @Override
    public void setSection(int chunkX, int sectionY, int chunkZ, int @NotNull [] states) {
        LevelChunk chunk = chunk(chunkX, chunkZ);
        int index = chunk.getSectionIndexFromSectionY(sectionY);
        if (index < 0 || index >= chunk.getSectionsCount()) {
            return;
        }
        LevelChunkSection section = chunk.getSection(index);
        ServerChunkCache source = level.getChunkSource();
        Collection<Map.Entry<Heightmap.Types, Heightmap>> heightmaps = chunk.getHeightmaps();
        List<BlockPos> lightChecks = new ArrayList<>();
        List<BlockPos> blockEntities = new ArrayList<>();
        boolean wasEmpty = section.hasOnlyAir();
        int originX = chunkX << 4;
        int originY = sectionY << 4;
        int originZ = chunkZ << 4;
        for (int i = 0; i < SECTION_SIZE; i++) {
            int x = i & 15;
            int y = i >> 8 & 15;
            int z = i >> 4 & 15;
            BlockState state = Block.stateById(states[i]);
            BlockState previous = section.setBlockState(x, y, z, state, false);
            if (previous == state) {
                continue;
            }
            BlockPos pos = new BlockPos(originX + x, originY + y, originZ + z);
            for (Map.Entry<Heightmap.Types, Heightmap> heightmap : heightmaps) {
                heightmap.getValue().update(x, pos.getY(), z, state);
            }
            if (LightEngine.hasDifferentLightProperties(previous, state)) {
                lightChecks.add(pos);
            }
            if (previous.hasBlockEntity() && !previous.is(state.getBlock())) {
                chunk.removeBlockEntity(pos);
            }
            if (state.hasBlockEntity()) {
                blockEntities.add(pos);
            }
            source.blockChanged(pos);
        }
        boolean isEmpty = section.hasOnlyAir();
        if (wasEmpty != isEmpty) {
            source.getLightEngine().updateSectionStatus(SectionPos.of(chunkX, sectionY, chunkZ), isEmpty);
            source.onSectionEmptinessChanged(chunkX, sectionY, chunkZ, isEmpty);
        }
        for (BlockPos pos : lightChecks) {
            source.getLightEngine().checkBlock(pos);
        }
        for (BlockPos pos : blockEntities) {
            BlockEntity blockEntity = chunk.getBlockEntity(pos, LevelChunk.EntityCreationType.IMMEDIATE);
            if (blockEntity != null) {
                blockEntity.setBlockState(chunk.getBlockState(pos));
            }
        }
    }

    @Override
    public int getBlock(int x, int y, int z) {
        chunk(x >> 4, z >> 4);
        return Block.getId(level.getBlockState(new BlockPos(x, y, z)));
    }

    @Override
    public void setBlock(int x, int y, int z, int state) {
        chunk(x >> 4, z >> 4);
        level.setBlock(new BlockPos(x, y, z), Block.stateById(state), BLOCK_FLAGS);
    }

    @Override
    public void setBlockEntity(int x, int y, int z, byte @NotNull [] nbt) {
        LevelChunk chunk = chunk(x >> 4, z >> 4);
        BlockPos pos = new BlockPos(x, y, z);
        level.removeBlockEntity(pos);
        BlockEntity blockEntity = chunk.getBlockEntity(pos, LevelChunk.EntityCreationType.IMMEDIATE);
        if (blockEntity == null) {
            return;
        }
        CompoundTag tag = NmsCodecs.readNbt(nbt);
        tag.putInt("x", x);
        tag.putInt("y", y);
        tag.putInt("z", z);
        blockEntity.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
        blockEntity.setChanged();
        BlockState state = blockEntity.getBlockState();
        level.sendBlockUpdated(pos, state, state, Block.UPDATE_ALL);
    }

    @Override
    public void removeBlockEntity(int x, int y, int z) {
        level.removeBlockEntity(new BlockPos(x, y, z));
    }

    @Override
    public boolean isActive() {
        return !closed && Bukkit.getWorld(world.getUID()) != null;
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        pool.release(pooled);
    }

    private LevelChunk chunk(int chunkX, int chunkZ) {
        if (ticketedChunks.add(org.bukkit.Chunk.getChunkKey(chunkX, chunkZ))) {
            world.addPluginChunkTicket(chunkX, chunkZ, plugin);
        }
        return level.getChunk(chunkX, chunkZ);
    }

}
