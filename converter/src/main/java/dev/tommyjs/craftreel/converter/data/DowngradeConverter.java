package dev.tommyjs.craftreel.converter.data;

import dev.tommyjs.arcade.mcv.mappings.ConversionReport;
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

public final class DowngradeConverter implements DataConverter {

    private final ItemConversion items;
    private final BlockConversion blocks;
    private final EntityConversion entities;
    private final MetadataConversion metadata;
    private final SoundConversion sounds;
    private final ParticleConversion particles;
    private final WorldEventConversion worldEvents;
    private DataConverter quiet;

    public DowngradeConverter(@NotNull ConversionReport report) {
        this.items = new ItemConversion(report);
        this.blocks = new BlockConversion(report, items);
        this.entities = new EntityConversion(report, blocks);
        this.metadata = new MetadataConversion(report, items, new ItemConversion(new ConversionReport()));
        this.sounds = new SoundConversion(report);
        this.particles = new ParticleConversion(report, items, blocks);
        this.worldEvents = new WorldEventConversion(report, blocks);
    }

    @Override
    public @NotNull ItemStack item(@NotNull ItemStack item) {
        return items.downgrade(item);
    }

    @Override
    public @Nullable String entityType(@NotNull String type) {
        return entities.downgradeType(type);
    }

    @Override
    public @Nullable Integer objectData(@NotNull String sourceType, int objectData) {
        return entities.downgradeObjectData(sourceType, objectData);
    }

    @Override
    public @Nullable EntityPotionEffect potionEffect(@NotNull EntityPotionEffect effect) {
        return entities.downgradePotion(effect);
    }

    @Override
    public @NotNull Map<Integer, EntityMetadataValue> metadata(@NotNull String sourceType,
                                                               @NotNull Map<Integer, EntityMetadataValue> values,
                                                               @NotNull Set<Integer> changed) {
        return metadata.downgrade(sourceType, values, changed);
    }

    @Override
    public @Nullable SoundEvent sound(@NotNull SoundEvent event) {
        return sounds.downgrade(event);
    }

    @Override
    public @Nullable ParticleEvent particle(@NotNull ParticleEvent event) {
        return particles.downgrade(event);
    }

    @Override
    public @Nullable WorldEvent worldEvent(@NotNull WorldEvent event) {
        return worldEvents.downgrade(event);
    }

    @Override
    public @NotNull DataConverter quiet() {
        if (quiet == null) {
            quiet = new DowngradeConverter(new ConversionReport());
        }
        return quiet;
    }

    @Override
    public int blockState(int state, byte @Nullable [] blockEntity) {
        return blocks.downgrade(state);
    }

    @Override
    public byte @Nullable [] blockEntity(int sourceState, int targetState, byte @Nullable [] blockEntity) {
        return blocks.downgradeBlockEntity(sourceState, targetState, blockEntity);
    }

}
