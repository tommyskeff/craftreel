package dev.tommyjs.craftreel.replay.base.actor;

import dev.tommyjs.craftreel.platform.replay.ReplayWorld;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class BlockOverlayWorld implements ReplayWorld {

    private final ReplayWorld delegate;
    private final Map<Long, Map<Integer, Overlay>> overlays = new HashMap<>();
    private final Map<Long, byte[]> blockEntities = new HashMap<>();

    BlockOverlayWorld(@NotNull ReplayWorld delegate) {
        this.delegate = delegate;
    }

    void setOverlay(int x, int y, int z, int state) {
        Overlay overlay = overlay(x, y, z);
        if (overlay == null) {
            overlay = new Overlay(delegate.getBlock(x, y, z));
            overlays.computeIfAbsent(sectionKey(x >> 4, y >> 4, z >> 4), ignored -> new HashMap<>())
                .put(sectionIndex(x, y, z), overlay);
        } else if (overlay.state == state) {
            return;
        }
        overlay.state = state;
        delegate.setBlock(x, y, z, state);
    }

    void removeOverlay(int x, int y, int z) {
        long key = sectionKey(x >> 4, y >> 4, z >> 4);
        Map<Integer, Overlay> section = overlays.get(key);
        Overlay overlay = section == null ? null : section.remove(sectionIndex(x, y, z));
        if (overlay == null) {
            return;
        }
        if (section.isEmpty()) {
            overlays.remove(key);
        }
        delegate.setBlock(x, y, z, overlay.recorded);
        byte[] nbt = blockEntities.get(blockKey(x, y, z));
        if (nbt != null) {
            delegate.setBlockEntity(x, y, z, nbt);
        }
    }

    void clearOverlays() {
        List<int[]> positions = new ArrayList<>();
        for (Map.Entry<Long, Map<Integer, Overlay>> section : overlays.entrySet()) {
            int[] origin = sectionOrigin(section.getKey());
            for (int index : section.getValue().keySet()) {
                positions.add(new int[]{origin[0] + (index & 15), origin[1] + (index >> 8 & 15),
                    origin[2] + (index >> 4 & 15)});
            }
        }
        for (int[] position : positions) {
            removeOverlay(position[0], position[1], position[2]);
        }
    }

    @Nullable Integer overlayAt(int x, int y, int z) {
        Overlay overlay = overlay(x, y, z);
        return overlay == null ? null : overlay.state;
    }

    int recordedBlock(int x, int y, int z) {
        Overlay overlay = overlay(x, y, z);
        return overlay == null ? delegate.getBlock(x, y, z) : overlay.recorded;
    }

    @Override
    public @NotNull World bukkitWorld() {
        return delegate.bukkitWorld();
    }

    @Override
    public int minSectionY() {
        return delegate.minSectionY();
    }

    @Override
    public int maxSectionY() {
        return delegate.maxSectionY();
    }

    @Override
    public void setSection(int chunkX, int sectionY, int chunkZ, int @NotNull [] states) {
        Map<Integer, Overlay> section = overlays.get(sectionKey(chunkX, sectionY, chunkZ));
        if (section == null) {
            delegate.setSection(chunkX, sectionY, chunkZ, states);
            return;
        }
        int[] shown = states.clone();
        for (Map.Entry<Integer, Overlay> entry : section.entrySet()) {
            entry.getValue().recorded = states[entry.getKey()];
            shown[entry.getKey()] = entry.getValue().state;
        }
        delegate.setSection(chunkX, sectionY, chunkZ, shown);
    }

    @Override
    public int getBlock(int x, int y, int z) {
        return delegate.getBlock(x, y, z);
    }

    @Override
    public void setBlock(int x, int y, int z, int state) {
        Overlay overlay = overlay(x, y, z);
        if (overlay != null) {
            overlay.recorded = state;
            return;
        }
        delegate.setBlock(x, y, z, state);
    }

    @Override
    public void setBlockEntity(int x, int y, int z, byte @NotNull [] nbt) {
        blockEntities.put(blockKey(x, y, z), nbt);
        if (overlay(x, y, z) == null) {
            delegate.setBlockEntity(x, y, z, nbt);
        }
    }

    @Override
    public void removeBlockEntity(int x, int y, int z) {
        blockEntities.remove(blockKey(x, y, z));
        if (overlay(x, y, z) == null) {
            delegate.removeBlockEntity(x, y, z);
        }
    }

    @Override
    public boolean isActive() {
        return delegate.isActive();
    }

    @Override
    public void close() {
        overlays.clear();
        blockEntities.clear();
        delegate.close();
    }

    private @Nullable Overlay overlay(int x, int y, int z) {
        Map<Integer, Overlay> section = overlays.get(sectionKey(x >> 4, y >> 4, z >> 4));
        return section == null ? null : section.get(sectionIndex(x, y, z));
    }

    private static int sectionIndex(int x, int y, int z) {
        return (y & 15) << 8 | (z & 15) << 4 | x & 15;
    }

    private static long sectionKey(int chunkX, int sectionY, int chunkZ) {
        return ((long) chunkX & 0x3FFFFF) << 42 | ((long) chunkZ & 0x3FFFFF) << 20 | (long) sectionY & 0xFFFFF;
    }

    private static int[] sectionOrigin(long key) {
        int chunkX = (int) (key << 0 >> 42);
        int chunkZ = (int) (key << 22 >> 42);
        int sectionY = (int) (key << 44 >> 44);
        return new int[]{chunkX << 4, sectionY << 4, chunkZ << 4};
    }

    private static long blockKey(int x, int y, int z) {
        return ((long) x & 0x3FFFFFF) << 38 | ((long) z & 0x3FFFFFF) << 12 | (long) y & 0xFFF;
    }

    private static final class Overlay {

        private int recorded;
        private int state;

        private Overlay(int recorded) {
            this.recorded = recorded;
        }

    }

}
