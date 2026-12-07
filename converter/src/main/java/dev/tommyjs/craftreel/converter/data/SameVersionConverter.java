package dev.tommyjs.craftreel.converter.data;

import dev.tommyjs.craftreel.protocol.entity.EntityMetadataValue;
import dev.tommyjs.craftreel.protocol.entity.EntityPotionEffect;
import dev.tommyjs.craftreel.protocol.item.ItemStack;
import dev.tommyjs.craftreel.protocol.world.ParticleEvent;
import dev.tommyjs.craftreel.protocol.world.SoundEvent;
import dev.tommyjs.craftreel.protocol.world.WorldEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Set;

public final class SameVersionConverter implements DataConverter {

    @Override
    public int blockState(int state, byte @Nullable [] blockEntity) {
        return state;
    }

    @Override
    public byte @Nullable [] blockEntity(int sourceState, int targetState, byte @Nullable [] blockEntity) {
        return blockEntity;
    }

    @Override
    public @NotNull ItemStack item(@NotNull ItemStack item) {
        return item;
    }

    @Override
    public @NotNull String entityType(@NotNull String type) {
        return type;
    }

    @Override
    public @NotNull Integer objectData(@NotNull String sourceType, int objectData) {
        return objectData;
    }

    @Override
    public @NotNull EntityPotionEffect potionEffect(@NotNull EntityPotionEffect effect) {
        return effect;
    }

    @Override
    public @NotNull Map<Integer, EntityMetadataValue> metadata(@NotNull String sourceType,
                                                               @NotNull Map<Integer, EntityMetadataValue> values,
                                                               @NotNull Set<Integer> changed) {
        return values;
    }

    @Override
    public @NotNull SoundEvent sound(@NotNull SoundEvent event) {
        return event;
    }

    @Override
    public @NotNull ParticleEvent particle(@NotNull ParticleEvent event) {
        return event;
    }

    @Override
    public @NotNull WorldEvent worldEvent(@NotNull WorldEvent event) {
        return event;
    }

    @Override
    public @NotNull DataConverter quiet() {
        return this;
    }

}
