package dev.tommyjs.craftreel.platform.v1_8.record;

import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataType;
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes;
import dev.tommyjs.craftreel.platform.packet.EntityDataCodec;
import dev.tommyjs.craftreel.platform.record.PlayerProfile;
import dev.tommyjs.craftreel.platform.record.RecordPlatform;
import dev.tommyjs.craftreel.platform.record.WorldHook;
import dev.tommyjs.craftreel.platform.v1_8.dynworld.world.DynamicWorld;
import dev.tommyjs.craftreel.protocol.block.BlockState;
import dev.tommyjs.craftreel.protocol.entity.EntityEquipment;
import dev.tommyjs.craftreel.protocol.entity.EntityPotionEffect;
import dev.tommyjs.craftreel.protocol.entity.HangingFacing;
import dev.tommyjs.craftreel.protocol.entity.ObjectData;
import dev.tommyjs.craftreel.protocol.world.WorldBorderState;
import io.github.retrooper.packetevents.util.SpigotConversionUtil;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Painting;
import org.bukkit.entity.Player;
import org.bukkit.entity.ThrownPotion;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class LegacyRecordPlatform implements RecordPlatform {

    private static final int SECTIONS = 16;

    @Override
    public @NotNull WorldHook hook(@NotNull Plugin plugin, @NotNull World world) {
        return WorldAccessInjector.inject(world);
    }

    @Override
    public int minSectionY(@NotNull World world) {
        return 0;
    }

    @Override
    public int maxSectionY(@NotNull World world) {
        return SECTIONS;
    }

    @Override
    public int @Nullable [] readSection(@NotNull Chunk chunk, int sectionY) {
        char[] blocks = DynamicWorld.fromBukkit(chunk.getWorld()).getChunkAt(chunk.getX(), chunk.getZ())
            .copySection(sectionY);
        if (blocks == null) {
            return null;
        }
        int[] states = new int[blocks.length];
        boolean empty = true;
        for (int index = 0; index < blocks.length; index++) {
            states[index] = blocks[index];
            empty &= blocks[index] == 0;
        }
        return empty ? null : states;
    }

    @Override
    public int readBlockState(@NotNull World world, int x, int y, int z) {
        return NmsAccess.readBlockState(world, x, y, z);
    }

    @Override
    public byte @Nullable [] readBlockEntity(@NotNull World world, int x, int y, int z) {
        return NmsAccess.readBlockEntity(world, x, y, z);
    }

    @Override
    public @NotNull Map<Integer, byte[]> readMetadata(@NotNull Entity entity) {
        List<EntityData<?>> data = new ArrayList<>();
        for (Map.Entry<Integer, Object> entry : NmsAccess.readMetadata(entity).entrySet()) {
            EntityData<?> value = entityData(entry.getKey(), entry.getValue());
            if (value != null) {
                data.add(value);
            }
        }
        return EntityDataCodec.encode(data);
    }

    @Override
    public byte @Nullable [] serializeItem(@Nullable ItemStack item) {
        return NmsAccess.serializeItem(item);
    }

    @Override
    public @NotNull Map<Integer, ItemStack> readEquipment(@NotNull LivingEntity entity) {
        Map<Integer, ItemStack> items = new LinkedHashMap<>();
        org.bukkit.inventory.EntityEquipment equipment = entity.getEquipment();
        if (equipment == null) {
            return items;
        }
        items.put(EntityEquipment.HELMET, equipment.getHelmet());
        items.put(EntityEquipment.CHESTPLATE, equipment.getChestplate());
        items.put(EntityEquipment.LEGGINGS, equipment.getLeggings());
        items.put(EntityEquipment.BOOTS, equipment.getBoots());
        items.put(EntityEquipment.MAIN_HAND, equipment.getItemInHand());
        return items;
    }

    @Override
    @SuppressWarnings("deprecation")
    public @NotNull List<EntityPotionEffect> readPotionEffects(@NotNull LivingEntity entity) {
        List<EntityPotionEffect> effects = new ArrayList<>();
        for (PotionEffect effect : entity.getActivePotionEffects()) {
            effects.add(new EntityPotionEffect(effect.getType().getId(), effect.getAmplifier(),
                effect.getDuration(), effect.isAmbient(), effect.hasParticles()));
        }
        return effects;
    }

    @Override
    public @NotNull PlayerProfile readProfile(@NotNull Player player) {
        try {
            Object handle = player.getClass().getMethod("getHandle").invoke(player);
            Object profile = handle.getClass().getMethod("getProfile").invoke(handle);
            UUID id = (UUID) profile.getClass().getMethod("getId").invoke(profile);
            Object properties = profile.getClass().getMethod("getProperties").invoke(profile);
            Object textures = properties.getClass().getMethod("get", Object.class).invoke(properties, "textures");
            for (Object property : (Iterable<?>) textures) {
                String value = (String) property.getClass().getMethod("getValue").invoke(property);
                String signature = (String) property.getClass().getMethod("getSignature").invoke(property);
                return new PlayerProfile(id, player.getName(), value, signature);
            }
            return new PlayerProfile(id, player.getName(), null, null);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return new PlayerProfile(player.getUniqueId(), player.getName(), null, null);
        }
    }

    @Override
    public @NotNull WorldBorderState readWorldBorder(@NotNull World world) {
        return NmsAccess.readWorldBorder(world);
    }

    @Override
    @SuppressWarnings("deprecation")
    public int objectData(@NotNull Entity entity) {
        if (entity instanceof ThrownPotion potion) {
            ItemStack item = potion.getItem();
            return item == null ? 0 : item.getDurability();
        }
        if (entity instanceof FallingBlock falling) {
            return ObjectData.fallingBlock(BlockState.legacy(falling.getBlockId(), falling.getBlockData()));
        }
        if (entity instanceof ItemFrame frame) {
            HangingFacing facing = hangingFacing(frame.getFacing());
            return facing == null ? 0 : ObjectData.itemFrame(facing);
        }
        if (entity instanceof Painting painting) {
            HangingFacing facing = hangingFacing(painting.getFacing());
            return facing == null ? 0 : ObjectData.painting(painting.getArt().getId(), facing);
        }
        return 0;
    }

    private static @Nullable EntityData<?> entityData(int index, Object value) {
        if (value instanceof Byte b) {
            return data(index, EntityDataTypes.BYTE, b);
        } else if (value instanceof Short s) {
            return data(index, EntityDataTypes.SHORT, s);
        } else if (value instanceof Integer i) {
            return data(index, EntityDataTypes.INT, i);
        } else if (value instanceof Float f) {
            return data(index, EntityDataTypes.FLOAT, f);
        } else if (value instanceof String string) {
            return data(index, EntityDataTypes.STRING, string);
        } else if (NmsAccess.isItemStack(value)) {
            ItemStack item = NmsAccess.toBukkitItem(value);
            return item == null ? null : data(index, EntityDataTypes.ITEMSTACK,
                SpigotConversionUtil.fromBukkitItemStack(item));
        }
        return null;
    }

    private static <T> EntityData<T> data(int index, EntityDataType<T> type, T value) {
        return new EntityData<>(index, type, value);
    }

    private static @Nullable HangingFacing hangingFacing(BlockFace face) {
        return switch (face) {
            case SOUTH -> HangingFacing.SOUTH;
            case WEST -> HangingFacing.WEST;
            case NORTH -> HangingFacing.NORTH;
            case EAST -> HangingFacing.EAST;
            default -> null;
        };
    }

}
