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

public interface DataConverter {

    int blockState(int state, byte @Nullable [] blockEntity);

    byte @Nullable [] blockEntity(int sourceState, int targetState, byte @Nullable [] blockEntity);

    @NotNull ItemStack item(@NotNull ItemStack item);

    @Nullable String entityType(@NotNull String type);

    @Nullable Integer objectData(@NotNull String sourceType, int objectData);

    @Nullable EntityPotionEffect potionEffect(@NotNull EntityPotionEffect effect);

    @NotNull Map<Integer, EntityMetadataValue> metadata(@NotNull String sourceType,
                                                        @NotNull Map<Integer, EntityMetadataValue> values,
                                                        @NotNull Set<Integer> changed);

    @Nullable SoundEvent sound(@NotNull SoundEvent event);

    @Nullable ParticleEvent particle(@NotNull ParticleEvent event);

    @Nullable WorldEvent worldEvent(@NotNull WorldEvent event);

    @NotNull DataConverter quiet();

}
