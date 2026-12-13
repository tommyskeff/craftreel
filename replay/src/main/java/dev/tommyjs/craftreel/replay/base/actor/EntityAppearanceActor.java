package dev.tommyjs.craftreel.replay.base.actor;

import com.github.retrooper.packetevents.protocol.player.EquipmentSlot;
import dev.tommyjs.craftreel.platform.MinecraftPlatform;
import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.entity.EntityAppearance;
import dev.tommyjs.craftreel.protocol.entity.EntityEquipment;
import dev.tommyjs.craftreel.protocol.item.ItemStack;
import dev.tommyjs.craftreel.replay.base.EntityOverrides;
import dev.tommyjs.craftreel.replay.entity.EntityOverride;
import dev.tommyjs.reel.scene.AbstractActor;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.UUID;

public final class EntityAppearanceActor extends AbstractActor {

    private static final Map<Integer, EquipmentSlot> SLOTS = Map.of(
        EntityEquipment.HELMET, EquipmentSlot.HELMET,
        EntityEquipment.CHESTPLATE, EquipmentSlot.CHEST_PLATE,
        EntityEquipment.LEGGINGS, EquipmentSlot.LEGGINGS,
        EntityEquipment.BOOTS, EquipmentSlot.BOOTS,
        EntityEquipment.MAIN_HAND, EquipmentSlot.MAIN_HAND,
        EntityEquipment.OFF_HAND, EquipmentSlot.OFF_HAND,
        EntityEquipment.BODY, EquipmentSlot.BODY,
        EntityEquipment.SADDLE, EquipmentSlot.SADDLE);

    private UUID target;

    @Override
    protected void configure() {
        onCreate(CraftReelProtocol.Tracks.ENTITY_OVERRIDE_TARGET, value -> target = value.recordedId());
        onState(CraftReelProtocol.Tracks.ENTITY_APPEARANCE, true, value -> {
            if (target != null) {
                overrides().set(target, override(value));
            }
        });
        onDestroy(() -> {
            if (target != null) {
                overrides().clear(target);
            }
        });
    }

    private EntityOverrides overrides() {
        return EntityOverrides.of(scene.getResourceManager());
    }

    static @NotNull EntityOverride override(@NotNull EntityAppearance appearance) {
        EntityOverride override = EntityOverride.NONE;
        if (appearance.glowing().isPresent()) {
            override = override.withGlowing(appearance.glowing().get());
        }
        if (appearance.invisible().isPresent()) {
            override = override.withInvisible(appearance.invisible().get());
        }
        if (appearance.name().isPresent()) {
            override = override.withCustomName(appearance.name().get());
        }
        if (appearance.nameVisible().isPresent()) {
            override = override.withCustomNameVisible(appearance.nameVisible().get());
        }
        for (Map.Entry<Integer, ItemStack> item : appearance.equipment().entrySet()) {
            EquipmentSlot slot = SLOTS.get(item.getKey());
            if (slot != null) {
                override = override.withEquipment(slot, packetItem(item.getValue()));
            }
        }
        return override;
    }

    private static com.github.retrooper.packetevents.protocol.item.ItemStack packetItem(ItemStack item) {
        if (item.isEmpty()) {
            return com.github.retrooper.packetevents.protocol.item.ItemStack.EMPTY;
        }
        return MinecraftPlatform.get().replay().packetItem(item.nbt());
    }

}
