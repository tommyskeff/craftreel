package dev.tommyjs.craftreel.platform.v1_8.replay;

import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import dev.tommyjs.craftreel.platform.packet.EntityDataCodec;
import dev.tommyjs.craftreel.platform.replay.PaintingSize;
import dev.tommyjs.craftreel.platform.replay.ReplayPlatform;
import dev.tommyjs.craftreel.platform.replay.ReplayWorld;
import dev.tommyjs.craftreel.platform.replay.UiItem;
import dev.tommyjs.craftreel.platform.replay.UiSound;
import dev.tommyjs.craftreel.platform.v1_8.dynworld.nms.NmsWorldAccess;
import dev.tommyjs.craftreel.platform.v1_8.record.NmsAccess;
import dev.tommyjs.craftreel.protocol.entity.PaintingArt;
import io.github.retrooper.packetevents.util.SpigotConversionUtil;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public final class LegacyReplayPlatform implements ReplayPlatform {

    private static final double MAX_BORDER_DIAMETER = 6.0E7;

    private static final short GRAY_DYE = 8;
    private static final short LIME_DYE = 10;
    private static final short RED_DYE = 1;
    private static final short PLAYER_SKULL = 3;
    private static final int HEALTH_METADATA_INDEX = 6;

    @Override
    public @NotNull ReplayWorld createWorld(@NotNull Plugin plugin, @NotNull World.Environment environment) {
        return new LegacyReplayWorld(environment);
    }

    @Override
    public @NotNull ItemStack uiItem(@NotNull UiItem item) {
        return switch (item) {
            case PLAY -> new ItemStack(Material.INK_SACK, 1, GRAY_DYE);
            case PAUSE -> new ItemStack(Material.INK_SACK, 1, LIME_DYE);
            case LIVE -> new ItemStack(Material.INK_SACK, 1, RED_DYE);
            case COMPASS -> new ItemStack(Material.COMPASS);
            case BARRIER -> new ItemStack(Material.BARRIER);
            case PLAYER_HEAD -> new ItemStack(Material.SKULL_ITEM, 1, PLAYER_SKULL);
        };
    }

    @Override
    public @NotNull ItemStack playerHead(@NotNull UUID id, @Nullable String name, @Nullable String skinValue,
                                         @Nullable String skinSignature) {
        ItemStack item = uiItem(UiItem.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) item.getItemMeta();
        if (skinValue == null) {
            meta.setOwner(name);
        } else {
            GameProfile profile = new GameProfile(id, name);
            profile.getProperties().put("textures", new Property("textures", skinValue, skinSignature));
            applyProfile(meta, profile);
        }
        item.setItemMeta(meta);
        return item;
    }

    @Override
    public void playUiSound(@NotNull Player player, @NotNull UiSound sound, float pitch) {
        Sound bukkit = switch (sound) {
            case CLICK -> Sound.CLICK;
            case LEVEL_UP -> Sound.LEVEL_UP;
            case TELEPORT -> Sound.ENDERMAN_TELEPORT;
            case DENY -> Sound.ENDERMAN_IDLE;
            case OPEN_MENU -> Sound.CHEST_OPEN;
        };
        player.playSound(player.getLocation(), bukkit, 1F, pitch);
    }

    @Override
    public @NotNull String soundName(@NotNull String sound) {
        try {
            return (String) CraftSoundAccess.GET_SOUND.invoke(null, Sound.valueOf(sound));
        } catch (IllegalArgumentException e) {
            return sound;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to resolve sound " + sound, e);
        }
    }

    @Override
    public com.github.retrooper.packetevents.protocol.item.@NotNull ItemStack packetItem(byte @NotNull [] nbt) {
        ItemStack item = NmsAccess.deserializeItem(nbt);
        return item == null ? com.github.retrooper.packetevents.protocol.item.ItemStack.EMPTY
            : SpigotConversionUtil.fromBukkitItemStack(item);
    }

    @Override
    public @NotNull List<EntityData<?>> entityData(@NotNull Collection<byte[]> entries) {
        return EntityDataCodec.decode(entries);
    }

    @Override
    public int healthMetadataIndex() {
        return HEALTH_METADATA_INDEX;
    }

    @Override
    public double maxBorderDiameter() {
        return MAX_BORDER_DIAMETER;
    }

    @Override
    public @Nullable PaintingSize paintingSize(int variant) {
        PaintingArt art = PaintingArt.byId(variant);
        return art == null ? null : new PaintingSize(art.widthPixels(), art.heightPixels());
    }

    @Override
    public boolean isChunkSent(@NotNull Player player, int chunkX, int chunkZ) {
        return NmsWorldAccess.isChunkSent(player, chunkX, chunkZ);
    }

    @Override
    public void freezeTime(@NotNull World world) {
        world.setGameRuleValue("doDaylightCycle", "false");
    }

    private static void applyProfile(SkullMeta meta, GameProfile profile) {
        try {
            Field field = meta.getClass().getDeclaredField("profile");
            field.setAccessible(true);
            field.set(meta, profile);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to apply skull texture", e);
        }
    }

    private static final class CraftSoundAccess {

        private static final Method GET_SOUND = getSound();

        private static Method getSound() {
            try {
                return Class.forName("org.bukkit.craftbukkit.v1_8_R3.CraftSound").getMethod("getSound", Sound.class);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Missing CraftSound#getSound", e);
            }
        }

    }

}
