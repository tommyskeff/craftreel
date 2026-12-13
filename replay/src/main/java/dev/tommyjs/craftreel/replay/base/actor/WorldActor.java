package dev.tommyjs.craftreel.replay.base.actor;

import dev.tommyjs.craftreel.platform.MinecraftPlatform;
import dev.tommyjs.craftreel.platform.replay.ReplayPlatform;
import dev.tommyjs.craftreel.platform.replay.ReplayWorld;
import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.replay.ViewerHandover;
import dev.tommyjs.craftreel.replay.base.BaseResources;
import dev.tommyjs.craftreel.replay.base.ViewerContexts;
import dev.tommyjs.craftreel.replay.base.handler.RecordingVersionHandler;
import dev.tommyjs.craftreel.replay.entity.EntityIdAllocator;
import dev.tommyjs.craftreel.replay.entity.EntityTracker;
import dev.tommyjs.craftreel.replay.handler.SpectatorRegistry;
import dev.tommyjs.craftreel.replay.reference.Viewable;
import dev.tommyjs.craftreel.replay.reference.ViewerGroup;
import dev.tommyjs.craftreel.replay.reference.WorldContext;
import dev.tommyjs.craftreel.util.Identifier;
import dev.tommyjs.reel.scene.AbstractActor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.UUID;

public final class WorldActor extends AbstractActor implements WorldContext {

    private static final double MILLIS_PER_SECOND = 1000.0;

    private Identifier id;
    private BlockOverlayWorld world;
    private Location spawn;

    public static final int RECORDED_ID_LIMIT = 1 << 29;

    private final EntityTracker tracker = EntityTracker.create(
        EntityIdAllocator.range(EntityTracker.DEFAULT_MIN_ID + RECORDED_ID_LIMIT, Integer.MAX_VALUE));
    private final ViewerGroup group = new ViewerGroup();

    @Override
    protected void configure() {
        onCreate(CraftReelProtocol.Tracks.WORLD_META, meta -> {
            scene.getResourceManager().require(BaseResources.RECORDING, RecordingVersionHandler.KEY);
            id = meta.id();
            ReplayPlatform platform = MinecraftPlatform.get().replay();
            world = new BlockOverlayWorld(platform.createWorld(JavaPlugin.getProvidingPlugin(WorldActor.class),
                World.Environment.valueOf(meta.environment().name())));
            spawn = new Location(world.bukkitWorld(),
                meta.spawnLocation().getX(), meta.spawnLocation().getY(), meta.spawnLocation().getZ());

            World bukkit = world.bukkitWorld();
            platform.freezeTime(bukkit);
            pinWeather(bukkit);

            group.add(new Viewable() {
                @Override
                public void addViewer(@NotNull Player player) {
                    tracker.addViewer(player);
                }

                @Override
                public void removeViewer(@NotNull Player player) {
                    tracker.removeViewer(player);
                }

                @Override
                public void handOff(@NotNull Player player, @NotNull ViewerHandover handover) {
                    handover.hold(EntityTracker.class, tracker, () -> tracker.removeViewer(player));
                }

                @Override
                public void takeOver(@NotNull Player player, @NotNull ViewerHandover handover) {
                    EntityTracker previous = handover.take(EntityTracker.class, EntityTracker.class);
                    if (previous == null) {
                        tracker.addViewer(player);
                    } else {
                        previous.transferViewer(player, tracker);
                    }
                }
            });

            scene.getResourceManager().publish(BaseResources.WORLD, id, this);
        });

        onState(CraftReelProtocol.Tracks.WORLD_ENVIRONMENT, true, environment -> {
            World bukkit = world.bukkitWorld();
            bukkit.setFullTime(environment.time());
            bukkit.setStorm(environment.storm());
            bukkit.setThundering(environment.thundering());
            pinWeather(bukkit);
        });

        onState(CraftReelProtocol.Tracks.WORLD_BORDER, true, state -> {
            WorldBorder border = world.bukkitWorld().getWorldBorder();
            if (border.getCenter().getX() != state.centerX() || border.getCenter().getZ() != state.centerZ()) {
                border.setCenter(state.centerX(), state.centerZ());
            }
            if (border.getWarningDistance() != state.warningBlocks()) {
                border.setWarningDistance(state.warningBlocks());
            }
            if (border.getWarningTime() != state.warningSeconds()) {
                border.setWarningTime(state.warningSeconds());
            }
            double maxDiameter = MinecraftPlatform.get().replay().maxBorderDiameter();
            border.setSize(Math.min(state.diameter(), maxDiameter));
            if (state.resizing()) {
                border.setSize(Math.min(state.targetDiameter(), maxDiameter),
                    Math.max(1L, Math.round(state.remainingMillis() / MILLIS_PER_SECOND)));
            }
        });

        onDestroy(() -> {
            if (world == null) {
                return;
            }
            for (SpectatorRegistry registry : scene.getResourceManager().getResources(BaseResources.SPECTATORS)) {
                registry.purge(this);
            }
            scene.getResourceManager().unpublish(BaseResources.WORLD, id);
            World bukkit = world.bukkitWorld();
            if (!bukkit.getPlayers().isEmpty()) {
                Location fallback = Bukkit.getWorlds().get(0).getSpawnLocation();
                for (Player player : new ArrayList<>(bukkit.getPlayers())) {
                    player.teleport(fallback);
                }
            }
            group.clear();
            world.close();
        });
    }

    private static void pinWeather(@NotNull World bukkit) {
        bukkit.setWeatherDuration(Integer.MAX_VALUE);
        bukkit.setThunderDuration(Integer.MAX_VALUE);
    }

    @Override
    public @NotNull Identifier id() {
        return id;
    }

    @Override
    public @NotNull ReplayWorld world() {
        return world;
    }

    @Override
    public @NotNull EntityTracker tracker() {
        return tracker;
    }

    @Override
    public @NotNull Location spawn() {
        return spawn;
    }

    @Override
    public int recordedBlock(int x, int y, int z) {
        return world.recordedBlock(x, y, z);
    }

    @Override
    public void setBlockOverlay(int x, int y, int z, int state) {
        world.setOverlay(x, y, z, state);
    }

    @Override
    public void removeBlockOverlay(int x, int y, int z) {
        world.removeOverlay(x, y, z);
    }

    @Override
    public void clearBlockOverlays() {
        world.clearOverlays();
    }

    @Override
    public @Nullable Integer blockOverlay(int x, int y, int z) {
        return world.overlayAt(x, y, z);
    }

    @Override
    public @NotNull ViewerGroup group() {
        return group;
    }

    @Override
    public void addViewer(@NotNull Player player) {
        ViewerContexts.makeExclusive(scene.getResourceManager(), BaseResources.WORLD, this, player);
        player.teleport(spawn);
        group.addViewer(player);
    }

    @Override
    public void removeViewer(@NotNull Player player) {
        group.removeViewer(player);
    }

    @Override
    public void handOff(@NotNull Player player, @NotNull ViewerHandover handover) {
        group.handOff(player, handover);
        handover.hold(WorldActor.class, this, null);
    }

    @Override
    public void takeOver(@NotNull Player player, @NotNull ViewerHandover handover) {
        if (handover.take(WorldActor.class, WorldActor.class) == null) {
            addViewer(player);
            return;
        }

        ViewerContexts.makeExclusive(scene.getResourceManager(), BaseResources.WORLD, this, player);
        Location at = player.getLocation();
        at.setWorld(world.bukkitWorld());
        handover.changeWorld(at);
        group.takeOver(player, handover);
    }

}
