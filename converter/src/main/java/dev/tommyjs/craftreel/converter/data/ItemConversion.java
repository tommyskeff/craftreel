package dev.tommyjs.craftreel.converter.data;

import com.github.retrooper.packetevents.protocol.item.type.ItemType;
import com.github.retrooper.packetevents.protocol.item.type.ItemTypes;
import dev.tommyjs.arcade.mcv.mappings.ConversionReport;
import dev.tommyjs.arcade.mcv.mappings.legacy.LegacyBlockMapping;
import dev.tommyjs.arcade.mcv.mappings.legacy.LegacyItemConverter;
import dev.tommyjs.arcade.mcv.mappings.legacy.ModernItemDowngrader;
import dev.tommyjs.arcade.mcv.mappings.nbt.NbtCompound;
import dev.tommyjs.arcade.mcv.mappings.nbt.NbtList;
import dev.tommyjs.arcade.mcv.mappings.nbt.NbtNumber;
import dev.tommyjs.arcade.mcv.mappings.nbt.NbtTag;
import dev.tommyjs.arcade.mcv.mappings.nbt.NbtWriter;
import dev.tommyjs.arcade.mcv.mappings.registry.BlockStateRegistry;
import dev.tommyjs.craftreel.converter.legacy.LegacyItem;
import dev.tommyjs.craftreel.protocol.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Set;

public final class ItemConversion {

    private static final String ENCHANTMENTS = "minecraft:enchantments";
    private static final String DYED_COLOR = "minecraft:dyed_color";
    private static final String UNBREAKABLE = "minecraft:unbreakable";
    private static final String DAMAGE = "minecraft:damage";
    private static final int FIRST_LEGACY_ITEM = 256;
    private static final Set<String> LEGACY_DATA_ITEMS = Set.of("minecraft:dye", "minecraft:skull",
        "minecraft:banner", "minecraft:coal", "minecraft:fish", "minecraft:cooked_fish", "minecraft:golden_apple");
    private static final Set<String> LEGACY_TAGS = Set.of("display", "SkullOwner", "ench", "Unbreakable");
    private static final Set<String> LEGACY_DISPLAY_TAGS = Set.of("Name", "Lore", "color");
    private static final Set<String> MODERN_COMPONENTS = Set.of("minecraft:custom_name", "minecraft:lore",
        "minecraft:profile", ENCHANTMENTS, DYED_COLOR, UNBREAKABLE, DAMAGE);
    private static final Map<Integer, String> LEGACY_ENCHANTMENTS = Map.ofEntries(
        Map.entry(0, "protection"), Map.entry(1, "fire_protection"), Map.entry(2, "feather_falling"),
        Map.entry(3, "blast_protection"), Map.entry(4, "projectile_protection"), Map.entry(5, "respiration"),
        Map.entry(6, "aqua_affinity"), Map.entry(7, "thorns"), Map.entry(8, "depth_strider"),
        Map.entry(16, "sharpness"), Map.entry(17, "smite"), Map.entry(18, "bane_of_arthropods"),
        Map.entry(19, "knockback"), Map.entry(20, "fire_aspect"), Map.entry(21, "looting"),
        Map.entry(32, "efficiency"), Map.entry(33, "silk_touch"), Map.entry(34, "unbreaking"),
        Map.entry(35, "fortune"), Map.entry(48, "power"), Map.entry(49, "punch"), Map.entry(50, "flame"),
        Map.entry(51, "infinity"), Map.entry(61, "luck_of_the_sea"), Map.entry(62, "lure")
    );

    private final ConversionReport report;
    private final LegacyItemConverter legacyConverter;
    private final ModernItemDowngrader modernDowngrader;
    private final ItemComponents components;

    public ItemConversion(@NotNull ConversionReport report) {
        this.report = report;
        BlockStateRegistry registry = BlockStateRegistry.instance();
        LegacyBlockMapping blocks = LegacyBlockMapping.instance();
        this.legacyConverter = new LegacyItemConverter(registry, blocks);
        this.modernDowngrader = new ModernItemDowngrader(registry, blocks, legacyConverter);
        this.components = new ItemComponents(report);
    }

    public @NotNull LegacyItemConverter legacyConverter() {
        return legacyConverter;
    }

    public @NotNull ModernItemDowngrader modernDowngrader() {
        return modernDowngrader;
    }

    public @NotNull ItemStack upgrade(@NotNull ItemStack item) {
        if (item.isEmpty()) {
            return ItemStack.EMPTY;
        }
        NbtCompound modern = upgrade(PacketData.readMcv(item.nbt()));
        return modern == null ? ItemStack.EMPTY : ItemStack.of(NbtWriter.write(modern));
    }

    public @NotNull ItemStack downgrade(@NotNull ItemStack item) {
        if (item.isEmpty()) {
            return ItemStack.EMPTY;
        }
        NbtCompound legacy = downgrade(PacketData.readMcv(item.nbt()));
        return legacy == null ? ItemStack.EMPTY : ItemStack.of(NbtWriter.write(legacy));
    }

    public @NotNull com.github.retrooper.packetevents.protocol.item.ItemStack upgrade(
        @NotNull com.github.retrooper.packetevents.protocol.item.ItemStack legacy) {
        ItemStack modern = upgrade(LegacyItem.of(legacy).toItemStack());
        return modern.isEmpty() ? com.github.retrooper.packetevents.protocol.item.ItemStack.EMPTY
            : components.toPacketItem(PacketData.readMcv(modern.nbt()));
    }

    public @NotNull com.github.retrooper.packetevents.protocol.item.ItemStack downgrade(
        @NotNull com.github.retrooper.packetevents.protocol.item.ItemStack modern) {
        if (modern.isEmpty()) {
            return com.github.retrooper.packetevents.protocol.item.ItemStack.EMPTY;
        }
        ItemStack legacy = downgrade(ItemStack.of(NbtWriter.write(components.fromPacketItem(modern))));
        return legacy.isEmpty() ? com.github.retrooper.packetevents.protocol.item.ItemStack.EMPTY
            : LegacyItem.of(legacy).toPacketEvents();
    }

    public @Nullable NbtCompound upgrade(@NotNull NbtCompound legacy) {
        NbtCompound source = legacy.copy();
        NbtCompound tag = source.getCompound("tag");
        NbtList enchantments = tag == null ? null : tag.getList("ench");
        NbtCompound display = tag == null ? null : tag.getCompound("display");
        Integer color = display == null || !display.isNumber("color") ? null : display.getInt("color", 0);
        boolean unbreakable = tag != null && tag.getBoolean("Unbreakable");
        if (tag != null) {
            tag.remove("ench");
            reportDroppedTags(source.getString("id"), tag, display);
        }
        NbtCompound modern = legacyConverter.convert(source, report);
        if (modern == null) {
            return null;
        }
        NbtCompound components = modern.getCompound("components");
        if (components == null) {
            components = new NbtCompound();
        }
        if (enchantments != null && !enchantments.isEmpty()) {
            components.put(ENCHANTMENTS, upgradeEnchantments(enchantments));
        }
        if (color != null) {
            components.putInt(DYED_COLOR, color);
        }
        if (unbreakable) {
            components.put(UNBREAKABLE, new NbtCompound());
        }
        int damage = source.getInt("Damage", 0);
        if (damage != 0 && !usesLegacyData(source.getString("id"))) {
            if (isDamageable(modern.getString("id"))) {
                components.putInt(DAMAGE, damage);
            } else {
                report.warn("dropped 1.8 damage value " + damage + " on " + source.getString("id"));
            }
        }
        if (!components.isEmpty()) {
            modern.put("components", components);
        }
        return modern;
    }

    private static boolean usesLegacyData(@Nullable String legacyId) {
        Integer numeric = legacyId == null ? null : LegacyItemNames.instance().id(legacyId);
        return numeric == null || numeric < FIRST_LEGACY_ITEM || LEGACY_DATA_ITEMS.contains(legacyId);
    }

    private static boolean isDamageable(String modernId) {
        ItemType type = ItemTypes.getByName(modernId);
        return type != null && type.getMaxDurability() > 0;
    }

    private void reportDroppedTags(String id, NbtCompound tag, @Nullable NbtCompound display) {
        for (String key : tag.keys()) {
            if (!LEGACY_TAGS.contains(key)) {
                report.warn("dropped 1.8 item tag " + key + " on " + id);
            }
        }
        if (display == null) {
            return;
        }
        for (String key : display.keys()) {
            if (!LEGACY_DISPLAY_TAGS.contains(key)) {
                report.warn("dropped 1.8 item display tag " + key + " on " + id);
            }
        }
    }

    public @Nullable NbtCompound downgrade(@NotNull NbtCompound modern) {
        NbtCompound legacy = modernDowngrader.downgrade(modern, report);
        if (legacy == null) {
            return null;
        }
        if (LegacyItemNames.instance().id(legacy.getString("id")) == null) {
            report.warn("dropped item " + legacy.getString("id") + " that 1.8 does not have");
            return null;
        }
        NbtCompound components = modern.getCompound("components");
        if (components == null) {
            return legacy;
        }
        for (String key : components.keys()) {
            if (!MODERN_COMPONENTS.contains(key)) {
                report.warn("dropped 26.3 item component " + key + " on " + modern.getString("id"));
            }
        }
        NbtCompound tag = legacy.getCompound("tag") == null ? new NbtCompound() : legacy.getCompound("tag");
        if (components.contains(UNBREAKABLE)) {
            tag.putBoolean("Unbreakable", true);
        }
        if (components.isNumber(DAMAGE) && legacy.getInt("Damage", 0) == 0) {
            legacy.putShort("Damage", components.getInt(DAMAGE, 0));
        }
        NbtList enchantments = downgradeEnchantments(components.get(ENCHANTMENTS));
        if (enchantments != null && !enchantments.isEmpty()) {
            tag.put("ench", enchantments);
        }
        Integer color = dyedColor(components.get(DYED_COLOR));
        if (color != null) {
            NbtCompound display = tag.getCompound("display") == null ? new NbtCompound() : tag.getCompound("display");
            display.putInt("color", color);
            tag.put("display", display);
        }
        if (!tag.isEmpty()) {
            legacy.put("tag", tag);
        }
        return legacy;
    }

    private NbtCompound upgradeEnchantments(NbtList legacy) {
        NbtCompound modern = new NbtCompound();
        for (NbtCompound enchantment : legacy.compounds()) {
            String name = LEGACY_ENCHANTMENTS.get(enchantment.getInt("id", -1));
            if (name == null) {
                report.warn("dropped unknown 1.8 enchantment " + enchantment.getInt("id", -1));
                continue;
            }
            modern.putInt("minecraft:" + name, enchantment.getInt("lvl", 1));
        }
        return modern;
    }

    private @Nullable NbtList downgradeEnchantments(@Nullable NbtTag component) {
        if (!(component instanceof NbtCompound compound)) {
            return null;
        }
        NbtCompound levels = compound.getCompound("levels") != null ? compound.getCompound("levels") : compound;
        NbtList legacy = new NbtList();
        for (String key : levels.keys()) {
            Integer id = legacyEnchantment(key);
            if (id == null) {
                report.warn("dropped enchantment " + key + " that 1.8 does not have");
                continue;
            }
            legacy.add(new NbtCompound().putShort("id", id).putShort("lvl", levels.getInt(key, 1)));
        }
        return legacy;
    }

    private static @Nullable Integer legacyEnchantment(String name) {
        String path = name.startsWith("minecraft:") ? name.substring("minecraft:".length()) : name;
        for (Map.Entry<Integer, String> entry : LEGACY_ENCHANTMENTS.entrySet()) {
            if (entry.getValue().equals(path)) {
                return entry.getKey();
            }
        }
        return null;
    }

    private static @Nullable Integer dyedColor(@Nullable NbtTag component) {
        if (component instanceof NbtNumber number) {
            return number.intValue();
        }
        if (component instanceof NbtCompound compound && compound.isNumber("rgb")) {
            return compound.getInt("rgb", 0);
        }
        return null;
    }

}
