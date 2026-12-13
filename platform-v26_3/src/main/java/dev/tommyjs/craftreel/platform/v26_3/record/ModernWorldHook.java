package dev.tommyjs.craftreel.platform.v26_3.record;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import com.destroystokyo.paper.event.entity.EntityRemoveFromWorldEvent;
import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.event.PacketListener;
import com.github.retrooper.packetevents.event.PacketListenerCommon;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.packettype.PacketTypeCommon;
import com.github.retrooper.packetevents.protocol.particle.Particle;
import com.github.retrooper.packetevents.protocol.particle.data.ParticleData;
import com.github.retrooper.packetevents.util.Vector3d;
import com.github.retrooper.packetevents.util.Vector3f;
import com.github.retrooper.packetevents.util.Vector3i;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerBlockBreakAnimation;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerBlockEntityData;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEffect;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntitySoundEffect;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerExplosion;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerParticle;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSoundEffect;
import dev.tommyjs.craftreel.platform.record.WorldHook;
import dev.tommyjs.craftreel.platform.record.WorldListener;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.LongAdder;
import java.util.function.Consumer;
import java.util.logging.Level;

final class ModernWorldHook implements WorldHook {

    private static final Map<UUID, ModernWorldHook> HOOKS = new HashMap<>();
    private static final int DEDUPLICATE_TICKS = 3;
    private static final Set<PacketTypeCommon> CAPTURED = Set.of(
        PacketType.Play.Server.SOUND_EFFECT,
        PacketType.Play.Server.ENTITY_SOUND_EFFECT,
        PacketType.Play.Server.PARTICLE,
        PacketType.Play.Server.EFFECT,
        PacketType.Play.Server.BLOCK_BREAK_ANIMATION,
        PacketType.Play.Server.EXPLOSION
    );

    private final Plugin plugin;
    private final World world;
    private final ServerLevel level;
    private final CopyOnWriteArrayList<WorldListener> listeners = new CopyOnWriteArrayList<>();
    private final Queue<BlockPos> offThreadChanges = new ConcurrentLinkedQueue<>();
    private final Queue<PendingEffect> effects = new ConcurrentLinkedQueue<>();
    private final EffectRouter router = new EffectRouter(DEDUPLICATE_TICKS);
    private final LongAdder busyNanos = new LongAdder();

    private Listener bukkitListener;
    private PacketListenerCommon packetListener;
    private BukkitTask task;
    private boolean loggedError;

    private ModernWorldHook(Plugin plugin, World world) {
        this.plugin = plugin;
        this.world = world;
        this.level = ((CraftWorld) world).getHandle();
    }

    static @NotNull ModernWorldHook of(@NotNull Plugin plugin, @NotNull World world) {
        synchronized (HOOKS) {
            return HOOKS.computeIfAbsent(world.getUID(), ignored -> new ModernWorldHook(plugin, world));
        }
    }

    @Override
    public void addListener(@NotNull WorldListener listener) {
        synchronized (HOOKS) {
            listeners.add(listener);
            router.add(listener);
            if (listeners.size() == 1) {
                start();
            }
        }
    }

    @Override
    public void removeListener(@NotNull WorldListener listener) {
        synchronized (HOOKS) {
            router.remove(listener);
            if (listeners.remove(listener) && listeners.isEmpty()) {
                stop();
                HOOKS.remove(world.getUID(), this);
            }
        }
    }

    @Override
    public boolean capturesExplosions() {
        return true;
    }

    @Override
    public long busyNanos() {
        return busyNanos.sum();
    }

    void blockChanged(int x, int y, int z) {
        if (listeners.isEmpty()) {
            return;
        }
        if (Bukkit.isPrimaryThread()) {
            timed(() -> dispatch(listener -> listener.onBlockChange(x, y, z)));
        } else {
            offThreadChanges.add(new BlockPos(x, y, z));
        }
    }

    private void start() {
        for (Chunk chunk : world.getLoadedChunks()) {
            wrap(level.getChunk(chunk.getX(), chunk.getZ()));
        }

        bukkitListener = new Listener() {
            @EventHandler(priority = EventPriority.MONITOR)
            public void onChunkLoad(ChunkLoadEvent event) {
                if (event.getWorld() == world) {
                    wrap(level.getChunk(event.getChunk().getX(), event.getChunk().getZ()));
                }
            }

            @EventHandler(priority = EventPriority.MONITOR)
            public void onEntityAdd(EntityAddToWorldEvent event) {
                if (event.getWorld() == world) {
                    timed(() -> dispatch(listener -> listener.onEntityAdd(event.getEntity())));
                }
            }

            @EventHandler(priority = EventPriority.MONITOR)
            public void onEntityRemove(EntityRemoveFromWorldEvent event) {
                if (event.getWorld() == world) {
                    timed(() -> dispatch(listener -> listener.onEntityRemove(event.getEntity())));
                }
            }
        };
        Bukkit.getPluginManager().registerEvents(bukkitListener, plugin);

        packetListener = PacketEvents.getAPI().getEventManager().registerListener(new PacketListener() {
            @Override
            public void onPacketSend(PacketSendEvent event) {
                timed(() -> capture(event));
            }
        }, PacketListenerPriority.MONITOR);

        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> timed(this::drain), 1L, 1L);
    }

    private void stop() {
        HandlerList.unregisterAll(bukkitListener);
        PacketEvents.getAPI().getEventManager().unregisterListener(packetListener);
        task.cancel();
        offThreadChanges.clear();
        effects.clear();
    }

    private void wrap(LevelChunk chunk) {
        LevelChunkSection[] sections = chunk.getSections();
        int originX = chunk.getPos().getMinBlockX();
        int originZ = chunk.getPos().getMinBlockZ();
        for (int index = 0; index < sections.length; index++) {
            LevelChunkSection section = sections[index];
            if (section == null || section instanceof HookedSection hooked && hooked.hook() == this) {
                continue;
            }
            sections[index] = new HookedSection(section, this, originX,
                chunk.getSectionYFromSectionIndex(index) << 4, originZ);
        }
    }

    private void drain() {
        BlockPos pos;
        while ((pos = offThreadChanges.poll()) != null) {
            int x = pos.getX();
            int y = pos.getY();
            int z = pos.getZ();
            dispatch(listener -> listener.onBlockChange(x, y, z));
        }

        long tick = Bukkit.getCurrentTick();
        PendingEffect pending;
        while ((pending = effects.poll()) != null) {
            Object effect = pending.effect().resolve(level);
            if (effect != null) {
                router.route(listeners, pending.effect(), pending.viewer(), effect, tick, this::fail);
            }
        }
        router.expire(tick);
    }

    private void dispatch(Consumer<WorldListener> action) {
        for (WorldListener listener : listeners) {
            try {
                action.accept(listener);
            } catch (Throwable t) {
                fail(listener, t);
            }
        }
    }

    private void timed(Runnable action) {
        long start = System.nanoTime();
        try {
            action.run();
        } finally {
            busyNanos.add(System.nanoTime() - start);
        }
    }

    private void fail(WorldListener listener, Throwable t) {
        try {
            listener.onError(t);
        } catch (Throwable ignored) {
        }
        if (!loggedError) {
            loggedError = true;
            plugin.getLogger().log(Level.WARNING, "craftreel: world listener failed", t);
        }
    }

    private void capture(PacketSendEvent event) {
        PacketTypeCommon type = event.getPacketType();
        boolean blockEntity = type == PacketType.Play.Server.BLOCK_ENTITY_DATA;
        if (!blockEntity && !CAPTURED.contains(type) || !(event.getPlayer() instanceof Player player)
            || player.getWorld() != world) {
            return;
        }
        if (blockEntity) {
            captureBlockEntity(event);
            return;
        }
        CapturedEffect effect;
        try {
            effect = read(event, type);
        } catch (RuntimeException e) {
            return;
        }
        if (effect != null) {
            effects.add(new PendingEffect(player, effect));
        }
    }

    private void captureBlockEntity(PacketSendEvent event) {
        Vector3i position;
        try {
            position = new WrapperPlayServerBlockEntityData(event).getPosition();
        } catch (RuntimeException e) {
            return;
        }
        blockChanged(position.getX(), position.getY(), position.getZ());
    }

    private static @Nullable CapturedEffect read(PacketSendEvent event, PacketTypeCommon type) {
        if (type == PacketType.Play.Server.SOUND_EFFECT) {
            WrapperPlayServerSoundEffect packet = new WrapperPlayServerSoundEffect(event);
            Vector3d position = packet.getPosition();
            return new CapturedEffect.Sound(packet.getSound().getSoundId().toString(), position.getX(),
                position.getY(), position.getZ(), packet.getVolume(), packet.getPitch(), packet.getSeed());
        }
        if (type == PacketType.Play.Server.ENTITY_SOUND_EFFECT) {
            WrapperPlayServerEntitySoundEffect packet = new WrapperPlayServerEntitySoundEffect(event);
            return new CapturedEffect.EntitySound(packet.getSound().getSoundId().toString(), packet.getEntityId(),
                packet.getVolume(), packet.getPitch(), packet.getSeed());
        }
        if (type == PacketType.Play.Server.PARTICLE) {
            WrapperPlayServerParticle packet = new WrapperPlayServerParticle(event);
            Vector3d position = packet.getPosition();
            Vector3f offset = packet.getOffset();
            return new CapturedEffect.Particle(packet.getParticle().getType().getName().toString(),
                particleData(packet.getParticle()), position.getX(), position.getY(), position.getZ(), offset.getX(),
                offset.getY(), offset.getZ(), packet.getMaxSpeed(), packet.getParticleCount());
        }
        if (type == PacketType.Play.Server.EFFECT) {
            WrapperPlayServerEffect packet = new WrapperPlayServerEffect(event);
            Vector3i position = packet.getPosition();
            return new CapturedEffect.LevelEvent(packet.getType(), position.getX(), position.getY(), position.getZ(),
                packet.getData(), packet.isGlobalEvent());
        }
        if (type == PacketType.Play.Server.EXPLOSION) {
            WrapperPlayServerExplosion packet = new WrapperPlayServerExplosion(event);
            Vector3d position = packet.getPosition();
            return new CapturedEffect.Explosion(position.getX(), position.getY(), position.getZ(),
                packet.getStrength());
        }
        WrapperPlayServerBlockBreakAnimation packet = new WrapperPlayServerBlockBreakAnimation(event);
        Vector3i position = packet.getBlockPosition();
        return new CapturedEffect.BlockBreak(packet.getEntityId(), position.getX(), position.getY(), position.getZ(),
            packet.getDestroyStage());
    }

    private static <T extends ParticleData> @Nullable ByteBuffer particleData(Particle<T> particle) {
        if (particle.getData() == null || particle.getData().isEmpty()) {
            return null;
        }
        ByteBuf buffer = Unpooled.buffer();
        try {
            PacketWrapper<?> wrapper = PacketWrapper.createUniversalPacketWrapper(buffer,
                PacketEvents.getAPI().getServerManager().getVersion());
            particle.getType().writeData(wrapper, particle.getData());
            byte[] bytes = new byte[buffer.readableBytes()];
            buffer.readBytes(bytes);
            return ByteBuffer.wrap(bytes);
        } finally {
            buffer.release();
        }
    }

    private record PendingEffect(Player viewer, CapturedEffect effect) {
    }

}
