package dev.tommyjs.craftreel.converter.data;

import com.github.retrooper.packetevents.protocol.component.ComponentType;
import com.github.retrooper.packetevents.protocol.component.ComponentTypes;
import com.github.retrooper.packetevents.protocol.component.builtin.item.ItemDyeColor;
import com.github.retrooper.packetevents.protocol.component.builtin.item.ItemEnchantments;
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import com.github.retrooper.packetevents.protocol.item.enchantment.type.EnchantmentType;
import com.github.retrooper.packetevents.protocol.item.enchantment.type.EnchantmentTypes;
import com.github.retrooper.packetevents.protocol.item.type.ItemType;
import com.github.retrooper.packetevents.protocol.item.type.ItemTypes;
import com.github.retrooper.packetevents.protocol.nbt.NBT;
import com.github.retrooper.packetevents.protocol.nbt.NBTCompound;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import dev.tommyjs.arcade.mcv.mappings.ConversionReport;
import dev.tommyjs.arcade.mcv.mappings.nbt.NbtCompound;
import dev.tommyjs.arcade.mcv.mappings.nbt.NbtInt;
import dev.tommyjs.arcade.mcv.mappings.nbt.NbtNumber;
import dev.tommyjs.arcade.mcv.mappings.nbt.NbtTag;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

final class ItemComponents {

    private static final String REMOVED = "!";

    private final ConversionReport report;

    ItemComponents(@NotNull ConversionReport report) {
        this.report = report;
    }

    @NotNull ItemStack toPacketItem(@NotNull NbtCompound modern) {
        ItemType type = ItemTypes.getByName(modern.getString("id"));
        if (type == null) {
            report.warn("dropped item " + modern.getString("id") + " that packetevents does not know");
            return ItemStack.EMPTY;
        }
        ItemStack item = ItemStack.builder().type(type).amount(modern.getInt("count", 1)).build();
        NbtCompound components = modern.getCompound("components");
        if (components == null) {
            return item;
        }
        for (String key : components.keys()) {
            boolean removed = key.startsWith(REMOVED);
            ComponentType<?> componentType = ComponentTypes.getByName(removed ? key.substring(1) : key);
            if (componentType == null) {
                report.warn("dropped unknown item component " + key);
            } else if (removed) {
                item.unsetComponent(componentType);
            } else {
                setComponent(item, componentType, components.get(key));
            }
        }
        return item;
    }

    @NotNull NbtCompound fromPacketItem(@NotNull ItemStack item) {
        NbtCompound modern = new NbtCompound()
            .putString("id", item.getType().getName().toString())
            .putInt("count", item.getAmount());
        NbtCompound components = new NbtCompound();
        for (Map.Entry<ComponentType<?>, Optional<?>> patch : item.getComponents().getPatches().entrySet()) {
            String name = patch.getKey().getName().toString();
            if (patch.getValue().isEmpty()) {
                components.put(REMOVED + name, new NbtCompound());
                continue;
            }
            NbtTag encoded = encode(patch.getKey(), patch.getValue().get());
            if (encoded == null) {
                report.warn("dropped item component " + name + " that packetevents could not write");
            } else {
                components.put(name, encoded);
            }
        }
        if (!components.isEmpty()) {
            modern.put("components", components);
        }
        return modern;
    }

    private void setComponent(ItemStack item, ComponentType<?> type, NbtTag value) {
        if (is(type, ComponentTypes.ENCHANTMENTS) && value instanceof NbtCompound levels) {
            item.setComponent(ComponentTypes.ENCHANTMENTS, enchantments(levels));
        } else if (is(type, ComponentTypes.DYED_COLOR) && rgb(value) != null) {
            item.setComponent(ComponentTypes.DYED_COLOR, new ItemDyeColor(rgb(value)));
        } else if (is(type, ComponentTypes.UNBREAKABLE)) {
            item.setComponent(ComponentTypes.UNBREAKABLE, true);
        } else if (is(type, ComponentTypes.DAMAGE) && value instanceof NbtNumber damage) {
            item.setComponent(ComponentTypes.DAMAGE, damage.intValue());
        } else {
            decode(item, type, value);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void decode(ItemStack item, ComponentType type, NbtTag value) {
        try {
            item.setComponent(type, type.decode(toPacketEvents(value), ClientVersion.V_26_3));
        } catch (RuntimeException exception) {
            report.warn("dropped item component " + type.getName() + " that packetevents could not read");
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private NbtTag encode(ComponentType type, Object value) {
        if (value instanceof ItemEnchantments enchantments) {
            NbtCompound levels = new NbtCompound();
            enchantments.getEnchantments().forEach((enchantment, level) ->
                levels.putInt(enchantment.getName().toString(), level));
            return levels;
        }
        if (value instanceof ItemDyeColor color) {
            return new NbtInt(color.getRgb());
        }
        if (is(type, ComponentTypes.UNBREAKABLE)) {
            return new NbtCompound();
        }
        if (is(type, ComponentTypes.DAMAGE) && value instanceof Integer damage) {
            return new NbtInt(damage);
        }
        try {
            return toMcv(type.encode(value, ClientVersion.V_26_3));
        } catch (RuntimeException exception) {
            return null;
        }
    }

    private static boolean is(ComponentType<?> type, ComponentType<?> expected) {
        return type.getName().equals(expected.getName());
    }

    private ItemEnchantments enchantments(NbtCompound component) {
        NbtCompound levels = component.getCompound("levels") != null ? component.getCompound("levels") : component;
        Map<EnchantmentType, Integer> enchantments = new LinkedHashMap<>();
        for (String key : levels.keys()) {
            EnchantmentType type = EnchantmentTypes.getByName(key);
            if (type == null) {
                report.warn("dropped unknown enchantment " + key);
                continue;
            }
            enchantments.put(type, levels.getInt(key, 1));
        }
        return new ItemEnchantments(enchantments);
    }

    private static Integer rgb(NbtTag value) {
        if (value instanceof NbtNumber number) {
            return number.intValue();
        }
        if (value instanceof NbtCompound compound && compound.isNumber("rgb")) {
            return compound.getInt("rgb", 0);
        }
        return null;
    }

    private static NBT toPacketEvents(NbtTag tag) {
        return PacketData.toPacketEvents(new NbtCompound().put("value", tag)).getTagOrNull("value");
    }

    private static NbtTag toMcv(NBT tag) {
        NBTCompound wrapper = new NBTCompound();
        wrapper.setTag("value", tag);
        return PacketData.toMcv(wrapper).get("value");
    }

}
