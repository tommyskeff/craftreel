package dev.tommyjs.craftreel.protocol.chunk;

import org.jetbrains.annotations.NotNull;

public record ChunkSectionContent(int @NotNull [] states) {

    public static final int SECTION_SIZE = 16 * 16 * 16;

    public ChunkSectionContent {
        if (states.length != SECTION_SIZE) {
            throw new IllegalArgumentException("section must have " + SECTION_SIZE + " entries, got " + states.length);
        }
    }

    public static @NotNull ChunkSectionContent empty() {
        return new ChunkSectionContent(new int[SECTION_SIZE]);
    }

    public static int index(int x, int y, int z) {
        return ((y & 0xF) << 8) | ((z & 0xF) << 4) | (x & 0xF);
    }

    public int stateAt(int x, int y, int z) {
        return states[index(x, y, z)];
    }

}
