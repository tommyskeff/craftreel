package dev.tommyjs.craftreel.platform.v1_8.dynworld.world;

import dev.tommyjs.craftreel.platform.v1_8.dynworld.chunk.ChunkView;
import org.jetbrains.annotations.NotNull;

@FunctionalInterface
public interface ChunkGenerator {

    void generate(int chunkX, int chunkZ, @NotNull ChunkView chunk);

    ChunkGenerator VOID = (chunkX, chunkZ, chunk) -> {};

}
