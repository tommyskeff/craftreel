package dev.tommyjs.craftreel.platform.v1_8.record;

import dev.tommyjs.craftreel.protocol.block.BlockState;
import dev.tommyjs.craftreel.protocol.world.WorldBorderState;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.entity.Entity;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutput;
import java.io.DataOutputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Map;
import java.util.TreeMap;

import static dev.tommyjs.craftreel.platform.v1_8.record.NmsReflect.CRAFT_WORLD_GET_HANDLE;
import static dev.tommyjs.craftreel.platform.v1_8.record.NmsReflect.NMS_ENTITY;
import static dev.tommyjs.craftreel.platform.v1_8.record.NmsReflect.findConstructor;
import static dev.tommyjs.craftreel.platform.v1_8.record.NmsReflect.findMethod;
import static dev.tommyjs.craftreel.platform.v1_8.record.NmsReflect.forName;

public final class NmsAccess {

    private static final Class<?> NMS_WORLD = forName("net.minecraft.server.v1_8_R3.World");
    private static final Class<?> NMS_BLOCK_POSITION = NmsReflect.NMS_BLOCK_POSITION;
    private static final Class<?> NMS_IBLOCKDATA = forName("net.minecraft.server.v1_8_R3.IBlockData");
    private static final Class<?> NMS_BLOCK = forName("net.minecraft.server.v1_8_R3.Block");
    private static final Class<?> NMS_ENUM_PARTICLE = forName("net.minecraft.server.v1_8_R3.EnumParticle");
    private static final Class<?> NMS_ITEMSTACK = forName("net.minecraft.server.v1_8_R3.ItemStack");
    private static final Class<?> NMS_TILE_ENTITY = forName("net.minecraft.server.v1_8_R3.TileEntity");
    private static final Class<?> NMS_NBT_COMPOUND = forName("net.minecraft.server.v1_8_R3.NBTTagCompound");

    private static final Class<?> CRAFT_ITEMSTACK = forName("org.bukkit.craftbukkit.v1_8_R3.inventory.CraftItemStack");
    private static final Method CRAFT_ITEMSTACK_AS_BUKKIT = findMethod(CRAFT_ITEMSTACK, "asBukkitCopy", NMS_ITEMSTACK);
    private static final Method CRAFT_ITEMSTACK_AS_NMS = findMethod(CRAFT_ITEMSTACK, "asNMSCopy", ItemStack.class);
    private static final Method ITEMSTACK_SAVE = findMethod(NMS_ITEMSTACK, "save", NMS_NBT_COMPOUND);
    private static final Method ITEMSTACK_CREATE = findMethod(NMS_ITEMSTACK, "createStack", NMS_NBT_COMPOUND);

    private static final Class<?> NMS_WORLD_BORDER = forName("net.minecraft.server.v1_8_R3.WorldBorder");
    private static final Method WORLD_GET_WORLD_BORDER = findMethod(NMS_WORLD, "getWorldBorder");
    private static final Method WORLD_BORDER_TARGET_SIZE = findMethod(NMS_WORLD_BORDER, "j");
    private static final Method WORLD_BORDER_REMAINING_MILLIS = findMethod(NMS_WORLD_BORDER, "i");

    private static final Method CRAFT_ENTITY_GET_HANDLE = findMethod(
        forName("org.bukkit.craftbukkit.v1_8_R3.entity.CraftEntity"), "getHandle");

    private static final Method ENTITY_GET_ID = findMethod(NMS_ENTITY, "getId");
    private static final Method ENTITY_GET_BUKKIT = findMethod(NMS_ENTITY, "getBukkitEntity");
    private static final Method ENTITY_GET_DATA_WATCHER = findMethod(NMS_ENTITY, "getDataWatcher");

    private static final Constructor<?> BLOCK_POSITION_CTOR = findConstructor(NMS_BLOCK_POSITION,
        int.class, int.class, int.class);
    private static final Method WORLD_GET_TYPE = findMethod(NMS_WORLD, "getType", NMS_BLOCK_POSITION);
    private static final Method IBD_GET_BLOCK = findMethod(NMS_IBLOCKDATA, "getBlock");
    private static final Method BLOCK_GET_ID = findMethod(NMS_BLOCK, "getId", NMS_BLOCK);
    private static final Method BLOCK_TO_LEGACY = findMethod(NMS_BLOCK, "toLegacyData", NMS_IBLOCKDATA);

    private static final Method WORLD_GET_TILE_ENTITY = findMethod(NMS_WORLD, "getTileEntity", NMS_BLOCK_POSITION);
    private static final Method TILE_ENTITY_SAVE = findMethod(NMS_TILE_ENTITY, "b", NMS_NBT_COMPOUND);
    private static final Method TILE_ENTITY_GET_UPDATE_PACKET = findMethod(NMS_TILE_ENTITY, "getUpdatePacket");
    private static final Constructor<?> NBT_COMPOUND_CTOR = findConstructor(NMS_NBT_COMPOUND);
    private static final Method NBT_COMPOUND_REMOVE = findMethod(NMS_NBT_COMPOUND, "remove", String.class);
    private static final Class<?> NBT_STREAM_TOOLS = forName("net.minecraft.server.v1_8_R3.NBTCompressedStreamTools");
    private static final Method NBT_WRITE = findMethod(NBT_STREAM_TOOLS, "a", NMS_NBT_COMPOUND, DataOutput.class);
    private static final Method NBT_READ = findMethod(NBT_STREAM_TOOLS, "a", DataInputStream.class);

    private static final Method PARTICLE_VALUES = findMethod(NMS_ENUM_PARTICLE, "values");
    private static final Method PARTICLE_ID = findMethod(NMS_ENUM_PARTICLE, "c");
    private static final Method PARTICLE_NAME = findMethod(NMS_ENUM_PARTICLE, "b");

    private static Field dataWatcherMapField;
    private static Field watchableValueField;

    private NmsAccess() {
    }

    public static Entity getBukkitEntity(Object nmsEntity) {
        try {
            return (Entity) ENTITY_GET_BUKKIT.invoke(nmsEntity);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to resolve Bukkit entity", e);
        }
    }

    public static int readBlockState(World world, int x, int y, int z) {
        try {
            Object handle = CRAFT_WORLD_GET_HANDLE.invoke(world);
            Object position = BLOCK_POSITION_CTOR.newInstance(x, y, z);
            Object iblockdata = WORLD_GET_TYPE.invoke(handle, position);
            Object block = IBD_GET_BLOCK.invoke(iblockdata);
            int id = (int) BLOCK_GET_ID.invoke(null, block);
            int data = (int) BLOCK_TO_LEGACY.invoke(block, iblockdata);
            return BlockState.legacy(id, data);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to read NMS block state", e);
        }
    }

    public static byte @Nullable [] readBlockEntity(World world, int x, int y, int z) {
        try {
            Object handle = CRAFT_WORLD_GET_HANDLE.invoke(world);
            Object position = BLOCK_POSITION_CTOR.newInstance(x, y, z);
            Object tileEntity = WORLD_GET_TILE_ENTITY.invoke(handle, position);
            if (tileEntity == null || TILE_ENTITY_GET_UPDATE_PACKET.invoke(tileEntity) == null) {
                return null;
            }

            Object tag = NBT_COMPOUND_CTOR.newInstance();
            TILE_ENTITY_SAVE.invoke(tileEntity, tag);
            NBT_COMPOUND_REMOVE.invoke(tag, "x");
            NBT_COMPOUND_REMOVE.invoke(tag, "y");
            NBT_COMPOUND_REMOVE.invoke(tag, "z");

            return writeNbt(tag);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to read NMS block entity", e);
        }
    }

    public static byte @Nullable [] serializeItem(@Nullable ItemStack item) {
        if (item == null || item.getAmount() <= 0 || item.getTypeId() == 0) {
            return null;
        }
        try {
            Object nms = CRAFT_ITEMSTACK_AS_NMS.invoke(null, item);
            if (nms == null) {
                return null;
            }
            Object tag = NBT_COMPOUND_CTOR.newInstance();
            ITEMSTACK_SAVE.invoke(nms, tag);
            return writeNbt(tag);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to serialize item " + item, e);
        }
    }

    public static @Nullable ItemStack deserializeItem(byte @NotNull [] nbt) {
        try {
            Object tag = NBT_READ.invoke(null, new DataInputStream(new ByteArrayInputStream(nbt)));
            Object nms = ITEMSTACK_CREATE.invoke(null, tag);
            return nms == null ? null : (ItemStack) CRAFT_ITEMSTACK_AS_BUKKIT.invoke(null, nms);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to read a recorded item", e);
        }
    }

    private static byte[] writeNbt(Object tag) throws ReflectiveOperationException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        NBT_WRITE.invoke(null, tag, new DataOutputStream(out));
        return out.toByteArray();
    }

    public static Map<Integer, Object> readMetadata(Entity entity) {
        try {
            Object handle = CRAFT_ENTITY_GET_HANDLE.invoke(entity);
            Object dataWatcher = ENTITY_GET_DATA_WATCHER.invoke(handle);
            Map<?, ?> rawMap = readDataWatcherMap(dataWatcher);
            Map<Integer, Object> out = new TreeMap<>();
            for (Map.Entry<?, ?> entry : rawMap.entrySet()) {
                int index = ((Number) entry.getKey()).intValue();
                out.put(index, readWatchableValue(entry.getValue()));
            }
            return out;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to snapshot entity metadata", e);
        }
    }

    public static boolean isItemStack(Object value) {
        return NMS_ITEMSTACK.isInstance(value);
    }

    public static ItemStack toBukkitItem(Object nmsItemStack) {
        try {
            return (ItemStack) CRAFT_ITEMSTACK_AS_BUKKIT.invoke(null, nmsItemStack);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    public static String particleName(int particleId) {
        try {
            Object[] values = (Object[]) PARTICLE_VALUES.invoke(null);
            for (Object value : values) {
                if ((int) PARTICLE_ID.invoke(value) == particleId) {
                    return (String) PARTICLE_NAME.invoke(value);
                }
            }
        } catch (ReflectiveOperationException ignored) {
        }
        return String.valueOf(particleId);
    }

    private static Map<?, ?> readDataWatcherMap(Object dataWatcher) throws ReflectiveOperationException {
        Field field = dataWatcherMapField;
        if (field == null) {
            for (Field f : dataWatcher.getClass().getDeclaredFields()) {
                if (Map.class.isAssignableFrom(f.getType()) && !Modifier.isStatic(f.getModifiers())) {
                    f.setAccessible(true);
                    field = f;
                    break;
                }
            }
            if (field == null) {
                throw new NoSuchFieldException("No Map field on " + dataWatcher.getClass().getName());
            }
            dataWatcherMapField = field;
        }
        return (Map<?, ?>) field.get(dataWatcher);
    }

    private static Object readWatchableValue(Object watchable) throws ReflectiveOperationException {
        Field field = watchableValueField;
        if (field == null) {
            for (Field f : watchable.getClass().getDeclaredFields()) {
                if (f.getType() == Object.class) {
                    f.setAccessible(true);
                    field = f;
                    break;
                }
            }
            if (field == null) {
                throw new NoSuchFieldException("No Object value field on " + watchable.getClass().getName());
            }
            watchableValueField = field;
        }
        return field.get(watchable);
    }

    public static WorldBorderState readWorldBorder(World world) {
        WorldBorder border = world.getWorldBorder();
        try {
            Object handle = WORLD_GET_WORLD_BORDER.invoke(CRAFT_WORLD_GET_HANDLE.invoke(world));
            double target = (double) WORLD_BORDER_TARGET_SIZE.invoke(handle);
            long remaining = (long) WORLD_BORDER_REMAINING_MILLIS.invoke(handle);
            return new WorldBorderState(border.getCenter().getX(), border.getCenter().getZ(), border.getSize(), target,
                Math.max(0L, remaining), border.getWarningDistance(), border.getWarningTime());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("could not read the world border of " + world.getName(), e);
        }
    }

}
