package dev.tommyjs.craftreel.platform.replay;

import org.bukkit.World;
import org.jetbrains.annotations.NotNull;

public interface ReplayWorld {

    @NotNull World bukkitWorld();

    int minSectionY();

    int maxSectionY();

    void setSection(int chunkX, int sectionY, int chunkZ, int @NotNull [] states);

    int getBlock(int x, int y, int z);

    void setBlock(int x, int y, int z, int state);

    void setBlockEntity(int x, int y, int z, byte @NotNull [] nbt);

    void removeBlockEntity(int x, int y, int z);

    boolean isActive();

    void close();

}
