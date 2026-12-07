package dev.tommyjs.craftreel.converter.data;

import dev.tommyjs.arcade.mcv.mappings.ConversionReport;
import dev.tommyjs.arcade.mcv.mappings.legacy.DyeColorHelper;
import dev.tommyjs.arcade.mcv.mappings.legacy.LegacyBlockEntityConverter;
import dev.tommyjs.arcade.mcv.mappings.legacy.LegacyBlockMapping;
import dev.tommyjs.arcade.mcv.mappings.legacy.LegacyNameTable;
import dev.tommyjs.arcade.mcv.mappings.legacy.ModernBlockEntityDowngrader;
import dev.tommyjs.arcade.mcv.mappings.nbt.NbtCompound;
import dev.tommyjs.arcade.mcv.mappings.nbt.NbtNumber;
import dev.tommyjs.arcade.mcv.mappings.nbt.NbtString;
import dev.tommyjs.arcade.mcv.mappings.nbt.NbtTag;
import dev.tommyjs.arcade.mcv.mappings.nbt.NbtWriter;
import dev.tommyjs.arcade.mcv.mappings.registry.BlockDefinition;
import dev.tommyjs.arcade.mcv.mappings.registry.BlockStateRegistry;
import dev.tommyjs.craftreel.protocol.block.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

public final class BlockConversion {

    private static final Set<String> STATE_BLOCK_ENTITIES = Set.of("FlowerPot", "Skull", "Banner");
    private static final Set<String> STATE_ONLY_BLOCK_ENTITIES = Set.of("FlowerPot", "Music");
    private static final int LEGACY_ID_BITS = 12;
    private static final int FLOOR_SKULL_DATA = 1;

    private final ConversionReport report;
    private final BlockStateRegistry registry;
    private final LegacyBlockMapping mapping;
    private final ItemConversion items;
    private final LegacyBlockEntityConverter blockEntityUpgrader;
    private final ModernBlockEntityDowngrader blockEntityDowngrader;

    public BlockConversion(@NotNull ConversionReport report, @NotNull ItemConversion items) {
        this.report = report;
        this.registry = BlockStateRegistry.instance();
        this.mapping = LegacyBlockMapping.instance();
        this.items = items;
        this.blockEntityUpgrader = new LegacyBlockEntityConverter(items.legacyConverter());
        this.blockEntityDowngrader = new ModernBlockEntityDowngrader(registry, items.modernDowngrader());
    }

    public int upgrade(int legacy) {
        if (legacy < 0 || legacy >= LegacyBlockMapping.LEGACY_STATES) {
            report.warn("replaced unknown 1.8 block state " + legacy + " with air");
            return 0;
        }
        if (legacy != BlockState.AIR && !mapping.isKnownLegacyState(legacy)) {
            report.warn("used the default state for unknown 1.8 block " + BlockState.legacyId(legacy) + ":"
                + BlockState.legacyData(legacy));
        }
        return mapping.upgrade(legacy);
    }

    public int downgrade(int modern) {
        if (modern < 0 || modern >= registry.stateCount()) {
            report.warn("replaced unknown 26.3 block state " + modern + " with air");
            return BlockState.AIR;
        }
        if (mapping.isDowngradeFallback(modern)) {
            report.warn("replaced 26.3 block " + registry.blockName(modern) + " with "
                + (mapping.downgrade(modern) == BlockState.AIR ? "air" : "stone"));
        }
        return mapping.downgrade(modern);
    }

    public int upgradeCombined(int combined) {
        return upgrade(BlockState.legacy(combined & 0xFFF, combined >> LEGACY_ID_BITS & 0xF));
    }

    public int downgradeCombined(int modern) {
        int legacy = downgrade(modern);
        return BlockState.legacyId(legacy) | BlockState.legacyData(legacy) << LEGACY_ID_BITS;
    }

    public int upgrade(int legacy, byte @Nullable [] legacyBlockEntity) {
        int modern = upgrade(legacy);
        if (legacyBlockEntity == null) {
            return modern;
        }
        NbtCompound tag = PacketData.readMcv(legacyBlockEntity);
        int id = BlockState.legacyId(legacy);
        String type = tag.getString("id");
        if (type == null) {
            return modern;
        }
        return switch (type) {
            case "FlowerPot" -> id == LegacyNameTable.FLOWER_POT ? pottedPlant(tag) : modern;
            case "Skull" -> id == LegacyNameTable.SKULL ? skull(tag, BlockState.legacyData(legacy)) : modern;
            case "Banner" -> id == LegacyNameTable.STANDING_BANNER || id == LegacyNameTable.WALL_BANNER
                ? banner(modern, tag, id == LegacyNameTable.WALL_BANNER) : modern;
            default -> modern;
        };
    }

    public byte @Nullable [] upgradeBlockEntity(int modernState, byte @Nullable [] legacyBlockEntity) {
        if (legacyBlockEntity == null) {
            return null;
        }
        NbtCompound legacy = PacketData.readMcv(legacyBlockEntity);
        BlockDefinition block = registry.block(modernState);
        if (!block.hasBlockEntity()) {
            if (!STATE_ONLY_BLOCK_ENTITIES.contains(legacy.getString("id"))) {
                report.warn("dropped 1.8 block entity " + legacy.getString("id") + " on " + block.name());
            }
            return null;
        }
        return NbtWriter.write(blockEntityUpgrader.convert(legacy, block.blockEntityType(), report));
    }

    public byte @Nullable [] downgradeBlockEntity(int modernState, int legacyState,
                                                  byte @Nullable [] modernBlockEntity) {
        String type = LegacyNameTable.blockEntityType(BlockState.legacyId(legacyState));
        if (type == null) {
            if (modernBlockEntity != null) {
                report.warn("dropped 26.3 block entity on " + registry.blockName(modernState));
            }
            return null;
        }
        if (modernBlockEntity == null && !STATE_BLOCK_ENTITIES.contains(type)) {
            return null;
        }
        NbtCompound modern = modernBlockEntity == null ? null : PacketData.readMcv(modernBlockEntity);
        return NbtWriter.write(blockEntityDowngrader.downgrade(type, modernState, modern, report));
    }

    private int pottedPlant(NbtCompound tag) {
        NbtTag item = tag.get("Item");
        String name = switch (item) {
            case NbtString string -> BlockStateRegistry.qualify(string.value());
            case NbtNumber number -> items.legacyConverter().legacyBlockName(number.intValue());
            case null, default -> null;
        };
        String potted = name == null ? null : LegacyNameTable.pottedPlant(name, tag.getInt("Data", 0));
        if (name != null && potted == null) {
            report.warn("replaced 1.8 potted plant " + name + " with an empty flower pot");
        }
        return registry.defaultState(potted == null ? "minecraft:flower_pot" : potted);
    }

    private int skull(NbtCompound tag, int data) {
        int type = tag.getInt("SkullType", 0);
        int facing = data & 7;
        if (facing <= FLOOR_SKULL_DATA) {
            int state = registry.defaultState(LegacyNameTable.skullBlock(type, false));
            return registry.withProperty(state, "rotation", Integer.toString(tag.getInt("Rot", 0) & 15));
        }
        int state = registry.defaultState(LegacyNameTable.skullBlock(type, true));
        return registry.withProperty(state, "facing", LegacyNameTable.skullWallFacing(facing));
    }

    private int banner(int modern, NbtCompound tag, boolean wall) {
        String color = DyeColorHelper.fromDyeDamage(tag.getInt("Base", 0));
        return registry.withBlock(modern, "minecraft:" + color + (wall ? "_wall_banner" : "_banner"));
    }

}
