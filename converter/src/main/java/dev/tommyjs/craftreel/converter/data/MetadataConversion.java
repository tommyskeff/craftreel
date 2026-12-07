package dev.tommyjs.craftreel.converter.data;

import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes;
import com.github.retrooper.packetevents.protocol.entity.pose.EntityPose;
import com.github.retrooper.packetevents.protocol.entity.type.EntityType;
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes;
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import dev.tommyjs.arcade.mcv.mappings.ConversionReport;
import dev.tommyjs.craftreel.protocol.entity.EntityMetadataValue;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class MetadataConversion {

    private static final int SHARED_FLAGS = 0;
    private static final int CUSTOM_NAME = 2;
    private static final int CUSTOM_NAME_VISIBLE = 3;
    private static final int SILENT = 4;

    private static final int LEGACY_HEALTH = 6;
    private static final int LEGACY_SKIN_LAYERS = 10;
    private static final int LEGACY_ARMOR_STAND_FLAGS = 10;
    private static final int LEGACY_ITEM = 10;
    private static final int LEGACY_FRAME_ITEM = 8;
    private static final int LEGACY_FRAME_ROTATION = 9;

    private static final int MODERN_NO_GRAVITY = 5;
    private static final int MODERN_POSE = 6;
    private static final int MODERN_LIVING_FLAGS = 8;
    private static final int MODERN_HEALTH = 9;
    private static final int MODERN_ARMOR_STAND_FLAGS = 15;
    private static final int MODERN_SKIN_LAYERS = 16;
    private static final int MODERN_ITEM = 8;
    private static final int MODERN_FRAME_ITEM = 9;
    private static final int MODERN_FRAME_ROTATION = 10;

    private static final int SHARED_FLAGS_KEPT = 0x01 | 0x02 | 0x08 | 0x20;
    private static final int CROUCHING = 0x02;
    private static final int LEGACY_USING_ITEM = 0x10;
    private static final int MODERN_USING_ITEM = 0x01;
    private static final int LEGACY_NO_GRAVITY = 0x02;
    private static final int MODERN_ONLY_FLAGS = 0x10 | 0x40 | 0x80;

    private static final LegacyComponentSerializer LEGACY_TEXT = LegacyComponentSerializer.legacySection();

    private final ConversionReport report;
    private final ItemConversion items;
    private final ItemConversion quietItems;

    public MetadataConversion(@NotNull ConversionReport report, @NotNull ItemConversion items,
                              @NotNull ItemConversion quietItems) {
        this.report = report;
        this.items = items;
        this.quietItems = quietItems;
    }

    public @NotNull Map<Integer, EntityMetadataValue> upgrade(@NotNull String entityType,
                                                              @NotNull Map<Integer, EntityMetadataValue> legacy,
                                                              @NotNull Set<Integer> changed) {
        EntityKind kind = EntityKind.of(entityType);
        Map<Integer, EntityData<?>> source = decode(ServerVersion.V_1_8_8, legacy);
        Map<Integer, EntityData<?>> target = new LinkedHashMap<>();
        for (EntityData<?> data : source.values()) {
            int index = data.getIndex();
            Object value = data.getValue();
            boolean counted = changed.contains(index);
            ItemConversion items = counted ? this.items : quietItems;
            if (index == SHARED_FLAGS && value instanceof Byte flags) {
                put(target, SHARED_FLAGS, EntityDataTypes.BYTE, (byte) (flags & SHARED_FLAGS_KEPT));
                put(target, MODERN_POSE, EntityDataTypes.ENTITY_POSE,
                    (flags & CROUCHING) != 0 ? EntityPose.CROUCHING : EntityPose.STANDING);
                if (kind.living()) {
                    put(target, MODERN_LIVING_FLAGS, EntityDataTypes.BYTE,
                        (byte) ((flags & LEGACY_USING_ITEM) != 0 ? MODERN_USING_ITEM : 0));
                }
            } else if (index == CUSTOM_NAME && value instanceof String name) {
                put(target, CUSTOM_NAME, EntityDataTypes.OPTIONAL_ADV_COMPONENT,
                    name.isEmpty() ? Optional.empty() : Optional.of(LEGACY_TEXT.deserialize(name)));
            } else if (index == CUSTOM_NAME_VISIBLE && value instanceof Byte visible) {
                put(target, CUSTOM_NAME_VISIBLE, EntityDataTypes.BOOLEAN, visible != 0);
            } else if (index == SILENT && value instanceof Byte silent) {
                put(target, SILENT, EntityDataTypes.BOOLEAN, silent != 0);
            } else if (kind.living() && index == LEGACY_HEALTH && value instanceof Float health) {
                put(target, MODERN_HEALTH, EntityDataTypes.FLOAT, health);
            } else if (kind.player() && index == LEGACY_SKIN_LAYERS && value instanceof Byte layers) {
                put(target, MODERN_SKIN_LAYERS, EntityDataTypes.BYTE, layers);
            } else if (kind.armorStand() && index == LEGACY_ARMOR_STAND_FLAGS && value instanceof Byte flags) {
                put(target, MODERN_ARMOR_STAND_FLAGS, EntityDataTypes.BYTE, (byte) (flags & ~LEGACY_NO_GRAVITY));
                put(target, MODERN_NO_GRAVITY, EntityDataTypes.BOOLEAN, (flags & LEGACY_NO_GRAVITY) != 0);
            } else if (kind.item() && index == LEGACY_ITEM && value instanceof ItemStack item) {
                put(target, MODERN_ITEM, EntityDataTypes.ITEMSTACK, items.upgrade(item));
            } else if (kind.itemFrame() && index == LEGACY_FRAME_ITEM && value instanceof ItemStack item) {
                put(target, MODERN_FRAME_ITEM, EntityDataTypes.ITEMSTACK, items.upgrade(item));
            } else if (kind.itemFrame() && index == LEGACY_FRAME_ROTATION && value instanceof Byte rotation) {
                put(target, MODERN_FRAME_ROTATION, EntityDataTypes.INT, (rotation & 3) * 2);
            } else if (counted) {
                report.warn("dropped 1.8 metadata field " + index + " of " + entityType);
            }
        }
        return encode(ServerVersion.V_26_3, target);
    }

    public @NotNull Map<Integer, EntityMetadataValue> downgrade(@NotNull String entityType,
                                                                @NotNull Map<Integer, EntityMetadataValue> modern,
                                                                @NotNull Set<Integer> changed) {
        EntityKind kind = EntityKind.of(entityType);
        Map<Integer, EntityData<?>> source = decode(ServerVersion.V_26_3, modern);
        Map<Integer, EntityData<?>> target = new LinkedHashMap<>();
        boolean noGravity = source.get(MODERN_NO_GRAVITY) != null
            && Boolean.TRUE.equals(source.get(MODERN_NO_GRAVITY).getValue());
        for (EntityData<?> data : source.values()) {
            int index = data.getIndex();
            Object value = data.getValue();
            boolean counted = changed.contains(index);
            ItemConversion items = counted ? this.items : quietItems;
            if (index == SHARED_FLAGS && value instanceof Byte flags) {
                if (counted && (flags & MODERN_ONLY_FLAGS) != 0) {
                    report.warn("dropped 26.3 entity flags that 1.8 does not have on " + entityType);
                }
                int legacyFlags = flags & SHARED_FLAGS_KEPT;
                if (kind.living() && usingItem(source)) {
                    legacyFlags |= LEGACY_USING_ITEM;
                }
                put(target, SHARED_FLAGS, EntityDataTypes.BYTE, (byte) legacyFlags);
            } else if (index == CUSTOM_NAME && value instanceof Optional<?> name) {
                put(target, CUSTOM_NAME, EntityDataTypes.STRING,
                    name.map(component -> LEGACY_TEXT.serialize((Component) component)).orElse(""));
            } else if (index == CUSTOM_NAME_VISIBLE && value instanceof Boolean visible) {
                put(target, CUSTOM_NAME_VISIBLE, EntityDataTypes.BYTE, (byte) (visible ? 1 : 0));
            } else if (index == SILENT && value instanceof Boolean silent) {
                put(target, SILENT, EntityDataTypes.BYTE, (byte) (silent ? 1 : 0));
            } else if (kind.living() && index == MODERN_HEALTH && value instanceof Float health) {
                put(target, LEGACY_HEALTH, EntityDataTypes.FLOAT, health);
            } else if (kind.player() && index == MODERN_SKIN_LAYERS && value instanceof Byte layers) {
                put(target, LEGACY_SKIN_LAYERS, EntityDataTypes.BYTE, layers);
            } else if (kind.armorStand() && index == MODERN_ARMOR_STAND_FLAGS && value instanceof Byte flags) {
                put(target, LEGACY_ARMOR_STAND_FLAGS, EntityDataTypes.BYTE,
                    (byte) (flags & ~LEGACY_NO_GRAVITY | (noGravity ? LEGACY_NO_GRAVITY : 0)));
            } else if (kind.item() && index == MODERN_ITEM && value instanceof ItemStack item) {
                put(target, LEGACY_ITEM, EntityDataTypes.ITEMSTACK, items.downgrade(item));
            } else if (kind.itemFrame() && index == MODERN_FRAME_ITEM && value instanceof ItemStack item) {
                put(target, LEGACY_FRAME_ITEM, EntityDataTypes.ITEMSTACK, items.downgrade(item));
            } else if (kind.itemFrame() && index == MODERN_FRAME_ROTATION && value instanceof Integer rotation) {
                if (counted && rotation % 2 != 0) {
                    report.warn("rounded a 45 degree item frame rotation down for 1.8");
                }
                put(target, LEGACY_FRAME_ROTATION, EntityDataTypes.BYTE, (byte) ((rotation / 2) & 3));
            } else if (counted && index != MODERN_POSE && index != MODERN_LIVING_FLAGS
                && !(kind.armorStand() && index == MODERN_NO_GRAVITY)) {
                report.warn("dropped 26.3 metadata field " + index + " of " + entityType);
            }
        }
        return encode(ServerVersion.V_1_8_8, target);
    }

    private static boolean usingItem(Map<Integer, EntityData<?>> source) {
        EntityData<?> flags = source.get(MODERN_LIVING_FLAGS);
        return flags != null && flags.getValue() instanceof Byte value && (value & MODERN_USING_ITEM) != 0;
    }

    private Map<Integer, EntityData<?>> decode(ServerVersion version, Map<Integer, EntityMetadataValue> values) {
        Map<Integer, EntityData<?>> decoded = new LinkedHashMap<>();
        for (Map.Entry<Integer, EntityMetadataValue> entry : values.entrySet()) {
            try {
                decoded.put(entry.getKey(), PacketData.decodeEntry(version, entry.getValue().entry()));
            } catch (RuntimeException exception) {
                report.warn("dropped metadata field " + entry.getKey() + " that packetevents could not read");
            }
        }
        return decoded;
    }

    private static Map<Integer, EntityMetadataValue> encode(ServerVersion version, Map<Integer, EntityData<?>> data) {
        Map<Integer, EntityMetadataValue> values = new LinkedHashMap<>();
        for (EntityData<?> value : data.values()) {
            values.put(value.getIndex(), EntityMetadataValue.of(PacketData.encodeEntry(version, value)));
        }
        return values;
    }

    private static <T> void put(Map<Integer, EntityData<?>> target, int index,
                                com.github.retrooper.packetevents.protocol.entity.data.EntityDataType<T> type,
                                T value) {
        target.put(index, new EntityData<>(index, type, value));
    }

    private record EntityKind(boolean living, boolean player, boolean armorStand, boolean item, boolean itemFrame) {

        static EntityKind of(String name) {
            EntityType type = EntityTypes.getByName(name);
            if (type == null) {
                return new EntityKind(false, false, false, false, false);
            }
            return new EntityKind(EntityTypes.isTypeInstanceOf(type, EntityTypes.LIVINGENTITY),
                type == EntityTypes.PLAYER, type == EntityTypes.ARMOR_STAND, type == EntityTypes.ITEM,
                type == EntityTypes.ITEM_FRAME || type == EntityTypes.GLOW_ITEM_FRAME);
        }

    }

}
