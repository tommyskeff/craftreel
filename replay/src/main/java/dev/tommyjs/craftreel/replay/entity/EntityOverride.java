package dev.tommyjs.craftreel.replay.entity;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes;
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import com.github.retrooper.packetevents.protocol.player.Equipment;
import com.github.retrooper.packetevents.protocol.player.EquipmentSlot;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

public final class EntityOverride {

    public static final int FLAGS_INDEX = 0;
    public static final int ON_FIRE = 0x01;
    public static final int SNEAKING = 0x02;
    public static final int SPRINTING = 0x08;
    public static final int INVISIBLE = 0x20;
    public static final int GLOWING = 0x40;

    private static final int CUSTOM_NAME_INDEX = 2;
    private static final int CUSTOM_NAME_VISIBLE_INDEX = 3;

    public static final EntityOverride NONE = new EntityOverride(Map.of(), 0, 0, Map.of());

    private final Map<Integer, EntityData<?>> metadata;
    private final int flagMask;
    private final int flagValues;
    private final Map<EquipmentSlot, ItemStack> equipment;

    private EntityOverride(Map<Integer, EntityData<?>> metadata, int flagMask, int flagValues,
                           Map<EquipmentSlot, ItemStack> equipment) {
        this.metadata = metadata;
        this.flagMask = flagMask & 0xFF;
        this.flagValues = flagValues & flagMask & 0xFF;
        this.equipment = equipment;
    }

    public @NotNull EntityOverride withMetadata(@NotNull EntityData<?> value) {
        if (value.getIndex() == FLAGS_INDEX) {
            throw new IllegalArgumentException("set entity flags with withFlag");
        }
        Map<Integer, EntityData<?>> copy = new TreeMap<>(metadata);
        copy.put(value.getIndex(), value);
        return new EntityOverride(Collections.unmodifiableMap(copy), flagMask, flagValues, equipment);
    }

    public @NotNull EntityOverride withoutMetadata(int index) {
        if (!metadata.containsKey(index)) {
            return this;
        }
        Map<Integer, EntityData<?>> copy = new TreeMap<>(metadata);
        copy.remove(index);
        return new EntityOverride(Collections.unmodifiableMap(copy), flagMask, flagValues, equipment);
    }

    public @NotNull EntityOverride withFlag(int mask, boolean set) {
        return new EntityOverride(metadata, flagMask | mask, set ? flagValues | mask : flagValues & ~mask, equipment);
    }

    public @NotNull EntityOverride withoutFlag(int mask) {
        return new EntityOverride(metadata, flagMask & ~mask, flagValues & ~mask, equipment);
    }

    public @NotNull EntityOverride withGlowing(boolean glowing) {
        return withFlag(GLOWING, glowing);
    }

    public @NotNull EntityOverride withInvisible(boolean invisible) {
        return withFlag(INVISIBLE, invisible);
    }

    public @NotNull EntityOverride withCustomName(@Nullable Component name) {
        return withCustomName(name, serverVersion());
    }

    public @NotNull EntityOverride withCustomName(@Nullable Component name, @NotNull ServerVersion version) {
        if (version.isOlderThan(ServerVersion.V_1_13)) {
            String text = name == null ? "" : LegacyComponentSerializer.legacySection().serialize(name);
            return withMetadata(new EntityData<>(CUSTOM_NAME_INDEX, EntityDataTypes.STRING, text));
        }
        return withMetadata(new EntityData<>(CUSTOM_NAME_INDEX, EntityDataTypes.OPTIONAL_ADV_COMPONENT,
            Optional.ofNullable(name)));
    }

    public @NotNull EntityOverride withCustomNameVisible(boolean visible) {
        return withCustomNameVisible(visible, serverVersion());
    }

    public @NotNull EntityOverride withCustomNameVisible(boolean visible, @NotNull ServerVersion version) {
        if (version.isOlderThan(ServerVersion.V_1_9)) {
            return withMetadata(new EntityData<>(CUSTOM_NAME_VISIBLE_INDEX, EntityDataTypes.BYTE,
                (byte) (visible ? 1 : 0)));
        }
        return withMetadata(new EntityData<>(CUSTOM_NAME_VISIBLE_INDEX, EntityDataTypes.BOOLEAN, visible));
    }

    public @NotNull EntityOverride withoutCustomName() {
        return withoutMetadata(CUSTOM_NAME_INDEX).withoutMetadata(CUSTOM_NAME_VISIBLE_INDEX);
    }

    public @NotNull EntityOverride withEquipment(@NotNull EquipmentSlot slot, @NotNull ItemStack item) {
        Map<EquipmentSlot, ItemStack> copy = new EnumMap<>(EquipmentSlot.class);
        copy.putAll(equipment);
        copy.put(slot, item);
        return new EntityOverride(metadata, flagMask, flagValues, Collections.unmodifiableMap(copy));
    }

    public @NotNull EntityOverride withoutEquipment(@NotNull EquipmentSlot slot) {
        if (!equipment.containsKey(slot)) {
            return this;
        }
        Map<EquipmentSlot, ItemStack> copy = new EnumMap<>(EquipmentSlot.class);
        copy.putAll(equipment);
        copy.remove(slot);
        return new EntityOverride(metadata, flagMask, flagValues, Collections.unmodifiableMap(copy));
    }

    public boolean isEmpty() {
        return metadata.isEmpty() && flagMask == 0 && equipment.isEmpty();
    }

    public @NotNull Map<Integer, EntityData<?>> metadata() {
        return metadata;
    }

    public int flagMask() {
        return flagMask;
    }

    public int flagValues() {
        return flagValues;
    }

    public @NotNull Map<EquipmentSlot, ItemStack> equipment() {
        return equipment;
    }

    public @NotNull Set<Integer> metadataIndices() {
        Set<Integer> indices = new TreeSet<>(metadata.keySet());
        if (flagMask != 0) {
            indices.add(FLAGS_INDEX);
        }
        return indices;
    }

    public @NotNull List<EntityData<?>> applyMetadata(@NotNull List<EntityData<?>> recorded) {
        if (metadata.isEmpty() && flagMask == 0) {
            return recorded;
        }
        Map<Integer, EntityData<?>> merged = new LinkedHashMap<>();
        for (EntityData<?> data : recorded) {
            merged.put(data.getIndex(), data);
        }
        if (flagMask != 0) {
            EntityData<?> flags = merged.get(FLAGS_INDEX);
            int base = flags != null && flags.getValue() instanceof Byte value ? value : 0;
            merged.put(FLAGS_INDEX, new EntityData<>(FLAGS_INDEX, EntityDataTypes.BYTE,
                (byte) (base & ~flagMask | flagValues)));
        }
        merged.putAll(metadata);
        return new ArrayList<>(merged.values());
    }

    public @NotNull List<Equipment> applyEquipment(@NotNull List<Equipment> recorded) {
        if (equipment.isEmpty()) {
            return recorded;
        }
        Map<EquipmentSlot, ItemStack> merged = new LinkedHashMap<>();
        for (Equipment slot : recorded) {
            merged.put(slot.getSlot(), slot.getItem());
        }
        merged.putAll(equipment);
        List<Equipment> list = new ArrayList<>(merged.size());
        for (Map.Entry<EquipmentSlot, ItemStack> entry : merged.entrySet()) {
            list.add(new Equipment(entry.getKey(), entry.getValue()));
        }
        return list;
    }

    private static ServerVersion serverVersion() {
        return PacketEvents.getAPI().getServerManager().getVersion();
    }

}
