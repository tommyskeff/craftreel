package dev.tommyjs.craftreel.replay.entity;

import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes;
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes;
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import com.github.retrooper.packetevents.protocol.item.type.ItemTypes;
import com.github.retrooper.packetevents.protocol.player.Equipment;
import com.github.retrooper.packetevents.protocol.player.EquipmentSlot;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDestroyEntities;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityEquipment;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityMetadata;
import dev.tommyjs.craftreel.replay.TestPacketEvents;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VirtualEntityOverrideTest {

    private EntityTracker tracker;
    private MobEntity zombie;

    @BeforeEach
    void spawn() {
        TestPacketEvents.use(ServerVersion.V_26_3);
        tracker = EntityTracker.create();
        tracker.addViewer(viewer());
        zombie = tracker.spawnMob(EntityTypes.ZOMBIE, EntityPose.of(0, 64, 0, 0, 0));
        zombie.setMetadata(List.of(flags(EntityOverride.SNEAKING)));
        tracker.tick();
        TestPacketEvents.takeSent();
    }

    @Test
    void mergesOverridesIntoRecordedMetadata() {
        zombie.setOverride(EntityOverride.NONE.withGlowing(true));
        tracker.tick();
        assertEquals(List.of((byte) (EntityOverride.SNEAKING | EntityOverride.GLOWING)), sentFlags());

        zombie.setMetadata(List.of(flags(EntityOverride.ON_FIRE)));
        tracker.tick();
        assertEquals(List.of((byte) (EntityOverride.ON_FIRE | EntityOverride.GLOWING)), sentFlags());

        zombie.setOverride(EntityOverride.NONE);
        tracker.tick();
        assertEquals(List.of((byte) EntityOverride.ON_FIRE), sentFlags());
    }

    @Test
    void respawnsWhenAnOverriddenValueWasNeverRecorded() {
        zombie.setOverride(EntityOverride.NONE.withCustomName(Component.text("Red")));
        tracker.tick();
        TestPacketEvents.takeSent();

        zombie.setOverride(EntityOverride.NONE);
        tracker.tick();

        List<PacketWrapper<?>> sent = TestPacketEvents.takeSent();
        assertTrue(sent.get(0) instanceof WrapperPlayServerDestroyEntities, sent.toString());
        for (PacketWrapper<?> packet : sent) {
            if (packet instanceof WrapperPlayServerEntityMetadata metadata) {
                assertTrue(metadata.getEntityMetadata().stream().noneMatch(data -> data.getIndex() == 2));
            }
        }
    }

    @Test
    void sendsEquipmentOverridesAndClearsThemAgain() {
        ItemStack helmet = ItemStack.builder().type(ItemTypes.LEATHER_HELMET).amount(1).build();
        zombie.setOverride(EntityOverride.NONE.withEquipment(EquipmentSlot.HELMET, helmet));
        tracker.tick();
        assertEquals(List.of(EquipmentSlot.HELMET),
            sentEquipment().stream().map(Equipment::getSlot).toList());

        zombie.setOverride(EntityOverride.NONE);
        tracker.tick();
        List<Equipment> cleared = sentEquipment();
        assertEquals(1, cleared.size());
        assertEquals(EquipmentSlot.HELMET, cleared.get(0).getSlot());
        assertTrue(cleared.get(0).getItem().isEmpty());
    }

    private static List<Byte> sentFlags() {
        return TestPacketEvents.takeSent().stream()
            .filter(WrapperPlayServerEntityMetadata.class::isInstance)
            .map(packet -> (Byte) ((WrapperPlayServerEntityMetadata) packet).getEntityMetadata().stream()
                .filter(data -> data.getIndex() == EntityOverride.FLAGS_INDEX).findFirst().orElseThrow().getValue())
            .toList();
    }

    private static List<Equipment> sentEquipment() {
        return TestPacketEvents.takeSent().stream()
            .filter(WrapperPlayServerEntityEquipment.class::isInstance)
            .flatMap(packet -> ((WrapperPlayServerEntityEquipment) packet).getEquipment().stream())
            .toList();
    }

    private static EntityData<?> flags(int flags) {
        return new EntityData<>(EntityOverride.FLAGS_INDEX, EntityDataTypes.BYTE, (byte) flags);
    }

    private static Player viewer() {
        UUID id = UUID.randomUUID();
        return (Player) Proxy.newProxyInstance(VirtualEntityOverrideTest.class.getClassLoader(),
            new Class<?>[]{Player.class}, (proxy, method, args) -> switch (method.getName()) {
                case "getUniqueId" -> id;
                case "isOnline" -> true;
                case "getLocation" -> new Location(null, 0, 64, 0);
                case "hashCode" -> id.hashCode();
                case "equals" -> proxy == args[0];
                default -> null;
            });
    }

}
