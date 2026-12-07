package dev.tommyjs.craftreel.platform.v26_3.replay;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import dev.tommyjs.arcade.mcv.paper.MapTemplate;
import dev.tommyjs.arcade.mcv.paper.WorldPool;
import dev.tommyjs.craftreel.platform.packet.EntityDataCodec;
import dev.tommyjs.craftreel.platform.replay.PaintingSize;
import dev.tommyjs.craftreel.platform.replay.ReplayPlatform;
import dev.tommyjs.craftreel.platform.replay.ReplayWorld;
import dev.tommyjs.craftreel.platform.replay.UiItem;
import dev.tommyjs.craftreel.platform.replay.UiSound;
import dev.tommyjs.craftreel.platform.v26_3.NmsCodecs;
import io.netty.buffer.Unpooled;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.painting.PaintingVariant;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.GameRules;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ModernReplayPlatform implements ReplayPlatform {

    private static final double MAX_BORDER_DIAMETER = 5.9999968E7;

    private static final int MIN_Y = -64;
    private static final int MAX_Y = 320;
    private static final int PIXELS_PER_BLOCK = 16;
    private static final MapTemplate VOID_TEMPLATE = new MapTemplate("craftreel-replay", "", List.of(), 0, 0);

    private final Map<Plugin, WorldPool> pools = new HashMap<>();

    @Override
    public @NotNull ReplayWorld createWorld(@NotNull Plugin plugin, @NotNull World.Environment environment) {
        WorldPool pool = pools.computeIfAbsent(plugin, ignored -> {
            WorldPool created = new WorldPool(plugin, Map.of(World.Environment.NORMAL, 1), MIN_Y, MAX_Y);
            created.start();
            return created;
        });
        return new ModernReplayWorld(plugin, pool, pool.acquire(VOID_TEMPLATE, environment).join().world());
    }

    @Override
    public @NotNull ItemStack uiItem(@NotNull UiItem item) {
        return switch (item) {
            case PLAY -> new ItemStack(Material.GRAY_DYE);
            case PAUSE -> new ItemStack(Material.LIME_DYE);
            case LIVE -> new ItemStack(Material.RED_DYE);
            case COMPASS -> new ItemStack(Material.COMPASS);
            case BARRIER -> new ItemStack(Material.BARRIER);
            case PLAYER_HEAD -> new ItemStack(Material.PLAYER_HEAD);
        };
    }

    @Override
    public @NotNull ItemStack playerHead(@NotNull UUID id, @Nullable String name, @Nullable String skinValue,
                                         @Nullable String skinSignature) {
        ItemStack item = uiItem(UiItem.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) item.getItemMeta();
        PlayerProfile profile = Bukkit.createProfile(id, name);
        if (skinValue != null) {
            profile.setProperty(new ProfileProperty("textures", skinValue, skinSignature));
        }
        meta.setPlayerProfile(profile);
        item.setItemMeta(meta);
        return item;
    }

    @Override
    public void playUiSound(@NotNull Player player, @NotNull UiSound sound, float pitch) {
        Sound bukkit = switch (sound) {
            case CLICK -> Sound.UI_BUTTON_CLICK;
            case LEVEL_UP -> Sound.ENTITY_PLAYER_LEVELUP;
            case TELEPORT -> Sound.ENTITY_ENDERMAN_TELEPORT;
            case DENY -> Sound.ENTITY_ENDERMAN_AMBIENT;
            case OPEN_MENU -> Sound.BLOCK_CHEST_OPEN;
        };
        player.playSound(player.getLocation(), bukkit, 1F, pitch);
    }

    @Override
    public com.github.retrooper.packetevents.protocol.item.@NotNull ItemStack packetItem(byte @NotNull [] nbt) {
        net.minecraft.world.item.ItemStack item = NmsCodecs.readItem(nbt);
        if (item.isEmpty()) {
            return com.github.retrooper.packetevents.protocol.item.ItemStack.EMPTY;
        }
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), NmsCodecs.registries());
        try {
            net.minecraft.world.item.ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, item);
            PacketWrapper<?> wrapper = PacketWrapper.createUniversalPacketWrapper(buffer,
                PacketEvents.getAPI().getServerManager().getVersion());
            return wrapper.readItemStack();
        } finally {
            buffer.release();
        }
    }

    @Override
    public @NotNull List<EntityData<?>> entityData(@NotNull Collection<byte[]> entries) {
        return EntityDataCodec.decode(entries);
    }

    @Override
    public int healthMetadataIndex() {
        return LivingEntity.DATA_HEALTH_ID.id();
    }

    @Override
    public double maxBorderDiameter() {
        return MAX_BORDER_DIAMETER;
    }

    @Override
    public @Nullable PaintingSize paintingSize(int variant) {
        PaintingVariant painting = NmsCodecs.registries().lookupOrThrow(Registries.PAINTING_VARIANT).byId(variant);
        return painting == null ? null
            : new PaintingSize(painting.width() * PIXELS_PER_BLOCK, painting.height() * PIXELS_PER_BLOCK);
    }

    @Override
    public boolean isChunkSent(@NotNull Player player, int chunkX, int chunkZ) {
        return player.isChunkSent(Chunk.getChunkKey(chunkX, chunkZ));
    }

    @Override
    public void freezeTime(@NotNull World world) {
        world.setGameRule(GameRules.ADVANCE_TIME, false);
    }

}
