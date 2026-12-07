package dev.tommyjs.craftreel.protocol.chunk;

import org.jetbrains.annotations.NotNull;

public sealed interface ChunkSectionContentDelta
    permits ChunkSectionContentDelta.BlockDelta, ChunkSectionContentDelta.MultiBlockDelta {

    record BlockDelta(int x, int y, int z, int before, int after) implements ChunkSectionContentDelta {
    }

    record MultiBlockDelta(@NotNull BlockDelta[] blocks) implements ChunkSectionContentDelta {
    }

}
