package dev.tommyjs.craftreel.protocol.block;

import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

public record BlockOverlays(@NotNull Map<Long, Integer> blocks) {

    public static final BlockOverlays EMPTY = new BlockOverlays(Map.of());

    public BlockOverlays {
        blocks = Map.copyOf(blocks);
    }

    public @NotNull BlockOverlays apply(@NotNull BlockOverlayChange change) {
        Map<Long, Integer> next = new HashMap<>(blocks);
        if (change.next().isPresent()) {
            next.put(change.position(), change.next().getAsInt());
        } else {
            next.remove(change.position());
        }
        return new BlockOverlays(next);
    }

    public static long pack(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
    }

    public static int unpackX(long position) {
        return (int) (position >> 38);
    }

    public static int unpackY(long position) {
        return (int) (position << 52 >> 52);
    }

    public static int unpackZ(long position) {
        return (int) (position << 26 >> 38);
    }

}
