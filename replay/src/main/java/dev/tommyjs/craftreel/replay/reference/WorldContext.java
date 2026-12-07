package dev.tommyjs.craftreel.replay.reference;

import dev.tommyjs.craftreel.platform.replay.ReplayWorld;
import dev.tommyjs.craftreel.replay.entity.EntityTracker;
import org.bukkit.Location;
import org.jetbrains.annotations.NotNull;

public interface WorldContext extends ContextGroup {

    @NotNull ReplayWorld world();

    @NotNull EntityTracker tracker();

    @NotNull Location spawn();

}
