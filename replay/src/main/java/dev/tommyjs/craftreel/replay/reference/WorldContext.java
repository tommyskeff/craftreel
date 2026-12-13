package dev.tommyjs.craftreel.replay.reference;

import dev.tommyjs.craftreel.platform.replay.ReplayWorld;
import dev.tommyjs.craftreel.replay.entity.EntityTracker;
import org.bukkit.Location;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public interface WorldContext extends ContextGroup {

    @NotNull ReplayWorld world();

    @NotNull EntityTracker tracker();

    @NotNull Location spawn();

    int recordedBlock(int x, int y, int z);

    void setBlockOverlay(int x, int y, int z, int state);

    void removeBlockOverlay(int x, int y, int z);

    void clearBlockOverlays();

    @Nullable Integer blockOverlay(int x, int y, int z);

}
