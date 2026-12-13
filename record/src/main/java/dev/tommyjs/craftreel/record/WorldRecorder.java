package dev.tommyjs.craftreel.record;

import dev.tommyjs.craftreel.platform.MinecraftPlatform;
import dev.tommyjs.craftreel.platform.record.WorldHook;
import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.entity.EntityAnimationType;
import dev.tommyjs.craftreel.protocol.world.Environment;
import dev.tommyjs.craftreel.protocol.world.EnvironmentState;
import dev.tommyjs.craftreel.protocol.world.ExplosionEvent;
import dev.tommyjs.craftreel.protocol.world.ParticleEvent;
import dev.tommyjs.craftreel.protocol.world.WorldBorderState;
import dev.tommyjs.craftreel.protocol.world.WorldMeta;
import dev.tommyjs.craftreel.record.entity.EntityCapture;
import dev.tommyjs.craftreel.record.entity.EntityCaptureRegistry;
import dev.tommyjs.craftreel.record.event.WorldRecordEvent;
import dev.tommyjs.craftreel.record.world.ChunkBounds;
import dev.tommyjs.craftreel.record.world.WorldBlockRecorder;
import dev.tommyjs.craftreel.record.world.WorldEffect;
import dev.tommyjs.craftreel.util.Identifier;
import dev.tommyjs.craftreel.util.Vec3;
import dev.tommyjs.reel.recorder.EntityRecorder;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.ExplosionPrimeEvent;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public final class WorldRecorder {

    private static final int BORDER_RESYNC_TICKS = 20;

    private final MinecraftRecording recording;
    private final World world;
    private final ChunkBounds bounds;

    private final boolean active;
    private final Identifier identifier;
    private EntityRecorder worldEntity;
    private WorldEffect worldEffect;
    private WorldBlockRecorder blockRecorder;
    private EntityCaptureRegistry registry;
    private WorldHook hook;
    private Listener bukkitListener;
    private EnvironmentState lastEnvironment;
    private WorldBorderState lastBorder;
    private int borderTicksSinceRecord;
    private boolean stopped;
    private long hookStartNanos;
    private long hookStopNanos = -1;

    public static WorldRecorder attach(MinecraftRecording recording, Identifier identifier, World world) {
        return new WorldRecorder(recording, identifier, world, ChunkBounds.unbounded(), null);
    }

    public static WorldRecorder attach(MinecraftRecording recording, Identifier identifier, World world,
                                       @Nullable Vector spawn) {
        return new WorldRecorder(recording, identifier, world, ChunkBounds.unbounded(), spawn);
    }

    public static WorldRecorder attach(MinecraftRecording recording, Identifier identifier, World world, int minChunkX,
                                       int minChunkZ, int maxChunkX, int maxChunkZ) {
        return new WorldRecorder(recording, identifier, world,
            ChunkBounds.of(minChunkX, minChunkZ, maxChunkX, maxChunkZ), null);
    }

    public static WorldRecorder attach(MinecraftRecording recording, Identifier identifier, World world, int minChunkX,
                                       int minChunkZ, int maxChunkX, int maxChunkZ, @Nullable Vector spawn) {
        return new WorldRecorder(recording, identifier, world,
            ChunkBounds.of(minChunkX, minChunkZ, maxChunkX, maxChunkZ), spawn);
    }

    private WorldRecorder(MinecraftRecording recording, Identifier identifier, World world, ChunkBounds bounds,
                          @Nullable Vector spawn) {
        this.recording = recording;
        this.world = world;
        this.bounds = bounds;

        WorldRecordEvent event = new WorldRecordEvent(recording, world);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            this.active = false;
            this.identifier = null;
            return;
        }

        this.active = true;
        this.identifier = identifier;

        this.worldEntity = recording.getRecorder().createEntity(CraftReelProtocol.Entities.WORLD);
        Vector worldSpawn = spawn != null ? spawn : computeSpawn();
        worldEntity.recordState(CraftReelProtocol.Tracks.WORLD_META,
            new WorldMeta(identifier, Environment.valueOf(world.getEnvironment().name()),
                new Vec3(worldSpawn.getX(), worldSpawn.getY(), worldSpawn.getZ())));

        this.worldEffect = new WorldEffect(recording, world, worldEntity);
        this.blockRecorder = new WorldBlockRecorder(recording, world, identifier, bounds);
        blockRecorder.captureLoadedChunks();
        this.registry = new EntityCaptureRegistry(recording, identifier, bounds);

        this.hook = MinecraftPlatform.get().record().hook(recording.getPlugin(), world);
        this.hookStartNanos = hook.busyNanos();
        recording.addTimingSource(this::getHookNanos);
        hook.addListener(worldEffect);
        hook.addListener(blockRecorder);
        hook.addListener(registry);

        for (Entity entity : world.getEntities()) {
            registry.add(entity);
        }

        this.bukkitListener = new Listener() {
            @EventHandler
            public void onWorldUnload(WorldUnloadEvent event) {
                if (event.getWorld() == world) {
                    stop();
                }
            }

            @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
            public void onExplosionPrime(ExplosionPrimeEvent event) {
                if (event.getEntity().getWorld() != world || hook.capturesExplosions()) {
                    return;
                }
                Location loc = event.getEntity().getLocation();
                ExplosionEvent explosion = new ExplosionEvent(loc.getX(), loc.getY(), loc.getZ(), event.getRadius());
                if (worldEffect.acceptEffect(null, explosion)) {
                    worldEffect.recordExplosion(explosion.x(), explosion.y(), explosion.z(), explosion.strength());
                }
            }

            @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
            public void onAnimation(PlayerAnimationEvent event) {
                Player player = event.getPlayer();
                if (player.getWorld() != world) {
                    return;
                }
                EntityCapture capture = registry.byEntity(player);
                if (capture != null) {
                    capture.onAnimation(EntityAnimationType.SWING);
                }
            }

            @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
            public void onDamage(EntityDamageEvent event) {
                if (event.getEntity().getWorld() != world) {
                    return;
                }
                EntityCapture capture = registry.byEntity(event.getEntity());
                if (capture != null) {
                    capture.onAnimation(EntityAnimationType.HURT);
                }
            }

            @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
            public void onPickup(PlayerPickupItemEvent event) {
                if (event.getPlayer().getWorld() != world) {
                    return;
                }
                EntityCapture item = registry.byEntity(event.getItem());
                EntityCapture collector = registry.byEntity(event.getPlayer());
                int amount = event.getItem().getItemStack().getAmount() - event.getRemaining();
                if (item != null && collector != null && amount > 0) {
                    item.onCollected(collector, amount);
                }
            }

            @EventHandler
            public void onDeath(EntityDeathEvent event) {
                if (event.getEntity().getWorld() != world) {
                    return;
                }
                EntityCapture capture = registry.byEntity(event.getEntity());
                if (capture != null) {
                    capture.onAnimation(EntityAnimationType.DEATH);
                }
            }
        };
        Bukkit.getPluginManager().registerEvents(bukkitListener, recording.getPlugin());

        recording.addTickListener(this::tick);
        recording.addStopListener(this::stop);
    }

    public void recordSound(String sound, double x, double y, double z, float volume, float pitch) {
        if (!active || stopped) {
            return;
        }
        worldEffect.onSound(sound, x, y, z, volume, pitch);
    }

    public void recordParticle(String particle, double x, double y, double z, float offsetX, float offsetY,
                               float offsetZ, float speed, int count) {
        if (!active || stopped) {
            return;
        }
        worldEffect.onParticle(new ParticleEvent(particle, null, x, y, z, offsetX, offsetY, offsetZ, speed, count));
    }

    public void recordWorldEvent(int type, int x, int y, int z, int data) {
        if (!active || stopped) {
            return;
        }
        worldEffect.onWorldEvent(type, x, y, z, data);
    }

    public void recordExplosion(double x, double y, double z, float strength) {
        if (!active || stopped) {
            return;
        }
        worldEffect.recordExplosion(x, y, z, strength);
    }

    public void setCapturingEffects(boolean capturing) {
        if (!active) {
            return;
        }
        worldEffect.setCapturing(capturing);
    }

    public boolean isCapturingEffects() {
        return active && worldEffect.isCapturing();
    }

    public void setBounds(int minChunkX, int minChunkZ, int maxChunkX, int maxChunkZ) {
        if (!active || stopped) {
            return;
        }
        if (!bounds.set(minChunkX, minChunkZ, maxChunkX, maxChunkZ)) {
            return;
        }
        blockRecorder.captureLoadedChunks();
        for (Entity entity : world.getEntities()) {
            registry.add(entity);
        }
    }

    public void release(Entity entity) {
        if (!active || stopped) {
            return;
        }
        registry.release(entity);
    }

    public void capture(Entity entity) {
        if (!active || stopped || entity.getWorld() != world || !entity.isValid()) {
            return;
        }
        registry.add(entity);
    }

    public @Nullable UUID recordedId(Entity entity) {
        if (!active || stopped) {
            return null;
        }
        EntityCapture capture = registry.byEntity(entity);
        return capture == null ? null : capture.id();
    }

    public int getEntityCount() {
        if (!active || stopped) {
            return 0;
        }
        return registry.size();
    }

    public long getHookNanos() {
        if (!active) {
            return 0;
        }
        long now = hookStopNanos >= 0 ? hookStopNanos : hook.busyNanos();
        return now - hookStartNanos;
    }

    public World getWorld() {
        return world;
    }

    public Identifier getContextId() {
        return identifier;
    }

    public boolean isActive() {
        return active;
    }

    private Vector computeSpawn() {
        if (!bounds.isBounded()) {
            Location spawn = world.getSpawnLocation();
            return new Vector(spawn.getX(), spawn.getY(), spawn.getZ());
        }

        int centerX = (((bounds.minChunkX() + bounds.maxChunkX()) >> 1) << 4) + 8;
        int centerZ = (((bounds.minChunkZ() + bounds.maxChunkZ()) >> 1) << 4) + 8;
        int y = world.getHighestBlockYAt(centerX, centerZ) + 1;
        return new Vector(centerX + 0.5, y, centerZ + 0.5);
    }

    private void tick() {
        if (!active || stopped) {
            return;
        }

        blockRecorder.tick();
        registry.tickAll();
        EnvironmentState environment = new EnvironmentState(identifier, world.getFullTime(), world.hasStorm(),
            world.isThundering());
        if (!environment.equals(lastEnvironment)) {
            worldEntity.recordState(CraftReelProtocol.Tracks.WORLD_ENVIRONMENT, environment);
            lastEnvironment = environment;
        }
        recordBorder();
    }

    private void recordBorder() {
        WorldBorderState border = MinecraftPlatform.get().record().readWorldBorder(world);
        borderTicksSinceRecord++;
        if (lastBorder == null || borderChanged(lastBorder, border)
            || (border.resizing() && borderTicksSinceRecord >= BORDER_RESYNC_TICKS)) {
            worldEntity.recordState(CraftReelProtocol.Tracks.WORLD_BORDER, border);
            lastBorder = border;
            borderTicksSinceRecord = 0;
        }
    }

    private static boolean borderChanged(WorldBorderState before, WorldBorderState after) {
        if (before.centerX() != after.centerX() || before.centerZ() != after.centerZ()
            || before.targetDiameter() != after.targetDiameter() || before.warningBlocks() != after.warningBlocks()
            || before.warningSeconds() != after.warningSeconds() || before.resizing() != after.resizing()) {
            return true;
        }
        return after.resizing() && after.remainingMillis() > before.remainingMillis();
    }

    public void stop() {
        if (!active || stopped) {
            return;
        }
        stopped = true;
        hookStopNanos = hook.busyNanos();
        hook.removeListener(worldEffect);
        hook.removeListener(blockRecorder);
        hook.removeListener(registry);
        HandlerList.unregisterAll(bukkitListener);
        registry.stopAll();
    }

}
