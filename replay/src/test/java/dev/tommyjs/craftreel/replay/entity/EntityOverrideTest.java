package dev.tommyjs.craftreel.replay.entity;

import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes;
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import com.github.retrooper.packetevents.protocol.item.type.ItemTypes;
import com.github.retrooper.packetevents.protocol.player.Equipment;
import com.github.retrooper.packetevents.protocol.player.EquipmentSlot;
import dev.tommyjs.craftreel.replay.TestPacketEvents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntityOverrideTest {

    @BeforeAll
    static void packetEvents() {
        TestPacketEvents.use(ServerVersion.V_26_3);
    }

    @Test
    void keepsRecordedFlagsItDoesNotOverride() {
        byte burningAndSneaking = (byte) (EntityOverride.ON_FIRE | EntityOverride.SNEAKING);
        List<EntityData<?>> recorded = List.of(
            new EntityData<>(0, EntityDataTypes.BYTE, burningAndSneaking),
            new EntityData<>(9, EntityDataTypes.FLOAT, 20f));

        List<EntityData<?>> merged = EntityOverride.NONE.withGlowing(true).withInvisible(false)
            .applyMetadata(recorded);

        assertEquals(2, merged.size());
        assertEquals((byte) (burningAndSneaking | EntityOverride.GLOWING), merged.get(0).getValue());
        assertEquals(20f, merged.get(1).getValue());

        byte invisibleSneaking = (byte) (EntityOverride.INVISIBLE | EntityOverride.SNEAKING);
        List<EntityData<?>> hidden = EntityOverride.NONE.withInvisible(false)
            .applyMetadata(List.of(new EntityData<>(0, EntityDataTypes.BYTE, invisibleSneaking)));
        assertEquals((byte) EntityOverride.SNEAKING, hidden.get(0).getValue());
    }

    @Test
    void addsFlagsWhenNoneWereRecorded() {
        List<EntityData<?>> merged = EntityOverride.NONE.withGlowing(true).applyMetadata(List.of());
        assertEquals(1, merged.size());
        assertEquals(0, merged.get(0).getIndex());
        assertEquals((byte) EntityOverride.GLOWING, merged.get(0).getValue());
    }

    @Test
    void removingAFlagReturnsTheRecordedValue() {
        EntityOverride override = EntityOverride.NONE.withGlowing(true).withoutFlag(EntityOverride.GLOWING);
        assertTrue(override.isEmpty());
        List<EntityData<?>> recorded = List.of(new EntityData<>(0, EntityDataTypes.BYTE, (byte) 0));
        assertSame(recorded, override.applyMetadata(recorded));
    }

    @Test
    void replacesAndAddsMetadata() {
        List<EntityData<?>> recorded = List.of(
            new EntityData<>(2, EntityDataTypes.OPTIONAL_ADV_COMPONENT, Optional.of(Component.text("Zombie"))),
            new EntityData<>(4, EntityDataTypes.BOOLEAN, false));
        Component name = Component.text("Red", NamedTextColor.RED);

        List<EntityData<?>> merged = EntityOverride.NONE.withCustomName(name).withCustomNameVisible(true)
            .applyMetadata(recorded);

        assertEquals(List.of(2, 4, 3), merged.stream().map(EntityData::getIndex).toList());
        assertEquals(Optional.of(name), merged.get(0).getValue());
        assertEquals(true, merged.get(2).getValue());
        assertThrows(IllegalArgumentException.class,
            () -> EntityOverride.NONE.withMetadata(new EntityData<>(0, EntityDataTypes.BYTE, (byte) 1)));
    }

    @Test
    void usesTheServerVersionsNameFormat() {
        Component name = Component.text("Red", NamedTextColor.RED);

        EntityOverride legacy = EntityOverride.NONE.withCustomName(name, ServerVersion.V_1_8_8)
            .withCustomNameVisible(true, ServerVersion.V_1_8_8);
        assertEquals(EntityDataTypes.STRING, legacy.metadata().get(2).getType());
        assertEquals("§cRed", legacy.metadata().get(2).getValue());
        assertEquals(EntityDataTypes.BYTE, legacy.metadata().get(3).getType());
        assertEquals((byte) 1, legacy.metadata().get(3).getValue());

        EntityOverride modern = EntityOverride.NONE.withCustomName(null, ServerVersion.V_26_3)
            .withCustomNameVisible(false, ServerVersion.V_26_3);
        assertEquals(Optional.empty(), modern.metadata().get(2).getValue());
        assertEquals(false, modern.metadata().get(3).getValue());
        assertTrue(modern.withoutCustomName().isEmpty());
    }

    @Test
    void replacesAndAddsEquipment() {
        ItemStack sword = ItemStack.builder().type(ItemTypes.IRON_SWORD).amount(1).build();
        ItemStack helmet = ItemStack.builder().type(ItemTypes.LEATHER_HELMET).amount(1).build();
        List<Equipment> recorded = List.of(new Equipment(EquipmentSlot.MAIN_HAND, sword),
            new Equipment(EquipmentSlot.BOOTS, ItemStack.EMPTY));

        List<Equipment> merged = EntityOverride.NONE.withEquipment(EquipmentSlot.HELMET, helmet)
            .withEquipment(EquipmentSlot.MAIN_HAND, ItemStack.EMPTY)
            .applyEquipment(recorded);

        assertEquals(List.of(EquipmentSlot.MAIN_HAND, EquipmentSlot.BOOTS, EquipmentSlot.HELMET),
            merged.stream().map(Equipment::getSlot).toList());
        assertTrue(merged.get(0).getItem().isEmpty());
        assertSame(helmet, merged.get(2).getItem());
    }

}
