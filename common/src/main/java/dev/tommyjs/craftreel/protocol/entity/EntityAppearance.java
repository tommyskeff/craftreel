package dev.tommyjs.craftreel.protocol.entity;

import dev.tommyjs.craftreel.protocol.item.ItemStack;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

public record EntityAppearance(@NotNull Optional<Boolean> glowing, @NotNull Optional<Boolean> invisible,
                               @NotNull Optional<Component> name, @NotNull Optional<Boolean> nameVisible,
                               @NotNull Map<Integer, ItemStack> equipment) {

    public static final EntityAppearance NONE = new EntityAppearance(Optional.empty(), Optional.empty(),
        Optional.empty(), Optional.empty(), Map.of());

    public EntityAppearance {
        equipment = Map.copyOf(equipment);
    }

    public @NotNull EntityAppearance withGlowing(@NotNull Optional<Boolean> glowing) {
        return new EntityAppearance(glowing, invisible, name, nameVisible, equipment);
    }

    public @NotNull EntityAppearance withInvisible(@NotNull Optional<Boolean> invisible) {
        return new EntityAppearance(glowing, invisible, name, nameVisible, equipment);
    }

    public @NotNull EntityAppearance withName(@NotNull Optional<Component> name) {
        return new EntityAppearance(glowing, invisible, name, nameVisible, equipment);
    }

    public @NotNull EntityAppearance withNameVisible(@NotNull Optional<Boolean> nameVisible) {
        return new EntityAppearance(glowing, invisible, name, nameVisible, equipment);
    }

    public @NotNull EntityAppearance withEquipment(int slot, @NotNull Optional<ItemStack> item) {
        Map<Integer, ItemStack> next = new TreeMap<>(equipment);
        item.ifPresentOrElse(present -> next.put(slot, present), () -> next.remove(slot));
        return new EntityAppearance(glowing, invisible, name, nameVisible, next);
    }

    public boolean isEmpty() {
        return glowing.isEmpty() && invisible.isEmpty() && name.isEmpty() && nameVisible.isEmpty()
            && equipment.isEmpty();
    }

}
