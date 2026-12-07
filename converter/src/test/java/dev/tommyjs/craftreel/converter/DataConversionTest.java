package dev.tommyjs.craftreel.converter;

import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.protocol.potion.PotionTypes;
import com.github.retrooper.packetevents.protocol.world.painting.PaintingVariants;
import dev.tommyjs.arcade.mcv.mappings.ConversionReport;
import dev.tommyjs.arcade.mcv.mappings.nbt.NbtCompound;
import dev.tommyjs.arcade.mcv.mappings.nbt.NbtList;
import dev.tommyjs.arcade.mcv.mappings.nbt.NbtWriter;
import dev.tommyjs.arcade.mcv.mappings.registry.BlockStateRegistry;
import dev.tommyjs.craftreel.converter.data.DowngradeConverter;
import dev.tommyjs.craftreel.converter.data.PacketData;
import dev.tommyjs.craftreel.converter.data.PacketEventsRuntime;
import dev.tommyjs.craftreel.converter.data.UpgradeConverter;
import dev.tommyjs.craftreel.converter.legacy.LegacyItem;
import dev.tommyjs.craftreel.protocol.block.BlockState;
import dev.tommyjs.craftreel.protocol.entity.EntityMetadataValue;
import dev.tommyjs.craftreel.protocol.entity.EntityPotionEffect;
import dev.tommyjs.craftreel.protocol.entity.HangingFacing;
import dev.tommyjs.craftreel.protocol.entity.ObjectData;
import dev.tommyjs.craftreel.protocol.entity.PaintingArt;
import dev.tommyjs.craftreel.protocol.item.ItemStack;
import dev.tommyjs.craftreel.protocol.world.ParticleEvent;
import dev.tommyjs.craftreel.protocol.world.WorldEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class DataConversionTest {

    private final BlockStateRegistry registry = BlockStateRegistry.instance();
    private final ConversionReport report = new ConversionReport();
    private final UpgradeConverter upgrade = new UpgradeConverter(report);
    private final DowngradeConverter downgrade = new DowngradeConverter(report);

    @BeforeAll
    static void start() {
        PacketEventsRuntime.start();
    }

    @Test
    void convertsParticlesBothWays() {
        ParticleEvent item = upgrade.particle(particle("iconcrack_276_0", 1));
        assertNotNull(item);
        assertEquals("minecraft:item", item.particle());
        assertNotNull(item.data());
        assertEquals("iconcrack_276_0", downgrade.particle(item).particle());

        ParticleEvent block = upgrade.particle(particle("blockcrack_1", 1));
        assertEquals("minecraft:block", block.particle());
        assertEquals("blockcrack_1", downgrade.particle(block).particle());

        ParticleEvent crit = upgrade.particle(particle("crit", 3));
        assertEquals("minecraft:crit", crit.particle());
        assertNull(crit.data());
        assertEquals("crit", downgrade.particle(crit).particle());

        ParticleEvent dust = upgrade.particle(new ParticleEvent("reddust", null, 0, 0, 0, 0, 0, 1, 1, 0));
        assertEquals("minecraft:dust", dust.particle());
        assertNotNull(dust.data());
        assertNull(upgrade.particle(particle("footstep", 1)));
        assertEquals(List.of(), report.warnings().stream().filter(line -> !line.contains("footstep")).toList());
    }

    @Test
    void convertsBlockBreakWorldEventsBothWays() {
        int legacyStoneCombined = 1;
        WorldEvent modern = upgrade.worldEvent(new WorldEvent(2001, 1, 2, 3, legacyStoneCombined));
        assertEquals(registry.defaultState("minecraft:stone"), modern.data());
        assertEquals(legacyStoneCombined, downgrade.worldEvent(modern).data());
        assertEquals(1505, upgrade.worldEvent(new WorldEvent(2005, 0, 0, 0, 0)).type());
    }

    @Test
    void convertsEntityDataBothWays() {
        int kebab = ObjectData.painting(PaintingArt.KEBAB.id(), HangingFacing.SOUTH);
        int modernKebab = upgrade.objectData("minecraft:painting", kebab);
        assertEquals(PaintingVariants.getByName("minecraft:kebab").getId(ClientVersion.V_26_3),
            ObjectData.paintingVariant(modernKebab));
        assertEquals(kebab, downgrade.objectData("minecraft:painting", modernKebab));

        int sand = BlockState.legacy(12, 0);
        int modernSand = upgrade.objectData("minecraft:falling_block", sand);
        assertEquals(registry.defaultState("minecraft:sand"), modernSand);
        assertEquals(sand, downgrade.objectData("minecraft:falling_block", modernSand));

        EntityPotionEffect speed = new EntityPotionEffect(1, 0, 200, false, true);
        EntityPotionEffect modernSpeed = upgrade.potionEffect(speed);
        assertEquals(PotionTypes.getByName("minecraft:speed").getId(ClientVersion.V_26_3), modernSpeed.typeId());
        assertEquals(speed, downgrade.potionEffect(modernSpeed));

        assertEquals("minecraft:oak_boat", upgrade.entityType("minecraft:boat"));
        assertEquals("minecraft:boat", downgrade.entityType("minecraft:oak_boat"));
        assertNull(downgrade.entityType("minecraft:allay"));
    }

    @Test
    void convertsItemEntityMetadataWithEnchantmentsBothWays() {
        NbtCompound tag = new NbtCompound();
        NbtList enchantments = new NbtList();
        enchantments.add(new NbtCompound().putShort("id", 16).putShort("lvl", 5));
        tag.put("ench", enchantments);
        tag.putBoolean("Unbreakable", true);
        com.github.retrooper.packetevents.protocol.item.ItemStack sword = LegacyItem.of(ItemStack.of(NbtWriter.write(
            TestReels.legacyItem("minecraft:diamond_sword", 25).put("tag", tag)))).toPacketEvents();
        Map<Integer, EntityMetadataValue> legacy = Map.of(10, TestReels.legacyEntry(
            new EntityData<>(10, EntityDataTypes.ITEMSTACK, sword)));

        Map<Integer, EntityMetadataValue> modern = upgrade.metadata("minecraft:item", legacy, legacy.keySet());
        EntityData<?> modernItem = PacketData.decodeEntry(ServerVersion.V_26_3, modern.get(8).entry());
        assertEquals("minecraft:diamond_sword",
            ((com.github.retrooper.packetevents.protocol.item.ItemStack) modernItem.getValue()).getType().getName()
                .toString());

        Map<Integer, EntityMetadataValue> back = downgrade.metadata("minecraft:item", modern, modern.keySet());
        LegacyItem item = LegacyItem.of((com.github.retrooper.packetevents.protocol.item.ItemStack)
            PacketData.decodeEntry(ServerVersion.V_1_8_8, back.get(10).entry()).getValue());
        assertEquals(276, item.id());
        assertEquals(25, item.data());
        assertEquals(true, PacketData.toMcv(item.nbt()).getBoolean("Unbreakable"));
        NbtCompound enchantment = PacketData.toMcv(item.nbt()).getList("ench").getCompound(0);
        assertEquals(16, enchantment.getInt("id", -1));
        assertEquals(5, enchantment.getInt("lvl", -1));
        assertEquals(List.of(), report.warnings());
    }

    @Test
    void keepsNamesAndLeatherColoursOnItems() {
        NbtCompound display = new NbtCompound().putString("Name", "Red Team").putInt("color", 0xFF0000);
        ItemStack legacy = ItemStack.of(NbtWriter.write(TestReels.legacyItem("minecraft:leather_chestplate", 0)
            .put("tag", new NbtCompound().put("display", display))));

        NbtCompound modern = PacketData.readMcv(upgrade.item(legacy).nbt());
        assertEquals("minecraft:leather_chestplate", modern.getString("id"));
        assertEquals(0xFF0000, modern.getCompound("components").getInt("minecraft:dyed_color", 0));

        NbtCompound back = PacketData.readMcv(downgrade.item(ItemStack.of(NbtWriter.write(modern))).nbt());
        NbtCompound backDisplay = back.getCompound("tag").getCompound("display");
        assertEquals("Red Team", backDisplay.getString("Name"));
        assertEquals(0xFF0000, backDisplay.getInt("color", 0));
        assertEquals(List.of(), report.warnings());
    }

    @Test
    void usesFlowerPotBlockEntitiesForTheBlockState() {
        int legacyPot = BlockState.legacy(140, 0);
        byte[] legacyEntity = NbtWriter.write(new NbtCompound().putString("id", "FlowerPot")
            .putString("Item", "minecraft:red_flower").putInt("Data", 0));
        int modern = upgrade.blockState(legacyPot, legacyEntity);
        assertEquals(registry.defaultState("minecraft:potted_poppy"), modern);
        assertNull(upgrade.blockEntity(legacyPot, modern, legacyEntity));

        int legacy = downgrade.blockState(modern, null);
        assertEquals(legacyPot, legacy);
        NbtCompound synthesised = PacketData.readMcv(downgrade.blockEntity(modern, legacy, null));
        assertEquals("FlowerPot", synthesised.getString("id"));
        assertEquals("minecraft:red_flower", synthesised.getString("Item"));
        assertEquals(List.of(), report.warnings());
    }

    private static ParticleEvent particle(String name, int count) {
        return new ParticleEvent(name, null, 1, 2, 3, 0.1f, 0.1f, 0.1f, 0.5f, count);
    }

}
