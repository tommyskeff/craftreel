package dev.tommyjs.craftreel.record.world;

import dev.tommyjs.craftreel.platform.MinecraftPlatform;
import dev.tommyjs.craftreel.platform.record.RecordPlatform;
import dev.tommyjs.craftreel.platform.record.WorldListener;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionBlockEntities;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionContent;
import dev.tommyjs.craftreel.record.MinecraftRecording;
import dev.tommyjs.craftreel.record.RecordingError;
import dev.tommyjs.craftreel.util.Identifier;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public final class WorldBlockRecorder implements WorldListener {

    private final MinecraftRecording recording;
    private final World world;
    private final Identifier worldId;
    private final ChunkBounds bounds;
    private final Map<Long, WorldSection> sections = new HashMap<>();
    private final Set<Long> pendingBlockEntities = new LinkedHashSet<>();

    public WorldBlockRecorder(MinecraftRecording recording, World world, Identifier worldId, ChunkBounds bounds) {
        this.recording = recording;
        this.world = world;
        this.worldId = worldId;
        this.bounds = bounds;
    }

    @Override
    public void onError(@NotNull Throwable error) {
        recording.reportError(new RecordingError(RecordingError.Stage.WORLD, error));
    }

    public void captureLoadedChunks() {
        RecordPlatform platform = MinecraftPlatform.get().record();
        int minSection = platform.minSectionY(world);
        int maxSection = platform.maxSectionY(world);
        for (Chunk chunk : world.getLoadedChunks()) {
            int chunkX = chunk.getX();
            int chunkZ = chunk.getZ();
            if (!bounds.contains(chunkX, chunkZ)) {
                continue;
            }

            Map<Integer, Map<Integer, byte[]>> blockEntities = captureBlockEntities(chunk);
            for (int sectionY = minSection; sectionY < maxSection; sectionY++) {
                if (sections.containsKey(sectionKey(chunkX, sectionY, chunkZ))) {
                    continue;
                }
                int[] states = platform.readSection(chunk, sectionY);
                if (states == null) {
                    continue;
                }
                sections.put(sectionKey(chunkX, sectionY, chunkZ), WorldSection.create(recording, worldId, chunkX,
                    sectionY, chunkZ, states, blockEntities.getOrDefault(sectionY, Map.of())));
            }
        }
    }

    @Override
    public void onBlockChange(int x, int y, int z) {
        RecordPlatform platform = MinecraftPlatform.get().record();
        int sectionY = y >> 4;
        if (sectionY < platform.minSectionY(world) || sectionY >= platform.maxSectionY(world)) {
            return;
        }

        int chunkX = x >> 4;
        int chunkZ = z >> 4;
        if (!bounds.contains(chunkX, chunkZ)) {
            return;
        }

        long key = sectionKey(chunkX, sectionY, chunkZ);
        WorldSection section = sections.get(key);
        if (section == null) {
            section = WorldSection.create(recording, worldId, chunkX, sectionY, chunkZ,
                new int[ChunkSectionContent.SECTION_SIZE], Map.of());
            sections.put(key, section);
        }

        section.applyBlock(x & 15, y & 15, z & 15, platform.readBlockState(world, x, y, z));
        pendingBlockEntities.add(blockKey(x, y, z));
    }

    public void tick() {
        if (pendingBlockEntities.isEmpty()) {
            return;
        }

        for (long key : pendingBlockEntities) {
            int x = (int) (key >> 38);
            int y = (int) (key << 26 >> 52);
            int z = (int) (key << 38 >> 38);
            WorldSection section = sections.get(sectionKey(x >> 4, y >> 4, z >> 4));
            if (section == null || !world.isChunkLoaded(x >> 4, z >> 4)) {
                continue;
            }
            section.applyBlockEntity(x & 15, y & 15, z & 15,
                MinecraftPlatform.get().record().readBlockEntity(world, x, y, z));
        }
        pendingBlockEntities.clear();
    }

    private Map<Integer, Map<Integer, byte[]>> captureBlockEntities(Chunk chunk) {
        Map<Integer, Map<Integer, byte[]>> bySection = new HashMap<>();
        for (org.bukkit.block.BlockState state : chunk.getTileEntities()) {
            int x = state.getX();
            int y = state.getY();
            int z = state.getZ();
            byte[] nbt = MinecraftPlatform.get().record().readBlockEntity(world, x, y, z);
            if (nbt != null) {
                bySection.computeIfAbsent(y >> 4, ignored -> new HashMap<>())
                    .put(ChunkSectionBlockEntities.index(x, y, z), nbt);
            }
        }
        return bySection;
    }

    private static long sectionKey(int chunkX, int sectionY, int chunkZ) {
        return ((long) (chunkX & 0x3FFFFF) << 42) | ((long) (chunkZ & 0x3FFFFF) << 20) | (sectionY & 0xFF);
    }

    private static long blockKey(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (y & 0xFFF) << 26) | (z & 0x3FFFFFF);
    }

}
