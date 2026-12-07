package dev.tommyjs.craftreel.converter.translate;

import dev.tommyjs.craftreel.converter.MinecraftVersion;
import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.entity.EntityEquipment;
import dev.tommyjs.craftreel.protocol.entity.EntityEquipmentDelta;
import dev.tommyjs.craftreel.protocol.entity.EntityMeta;
import dev.tommyjs.craftreel.protocol.entity.EntityMetadata;
import dev.tommyjs.craftreel.protocol.entity.EntityMetadataDelta;
import dev.tommyjs.craftreel.protocol.entity.EntityMetadataValue;
import dev.tommyjs.craftreel.protocol.entity.EntityPotionEffect;
import dev.tommyjs.craftreel.protocol.entity.EntityPotionEffectState;
import dev.tommyjs.craftreel.protocol.item.ItemStack;
import dev.tommyjs.reel.replay.update.EntityUpdate;
import dev.tommyjs.reel.replay.update.TrackUpdate;
import dev.tommyjs.reel.track.EntityTypeHandle;
import dev.tommyjs.reel.track.TrackHandle;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class MobTranslation extends EntityTranslation {

    private static final String PLAYER = "minecraft:player";
    private static final String FALLING_BLOCK = "minecraft:falling_block";
    private static final int LEGACY_FALLING_BLOCK_DATA_SHIFT = 12;
    private static final Set<TrackHandle<?, ?>> HANDLED_TRACKS = Set.of(
        CraftReelProtocol.Tracks.ENTITY_META,
        CraftReelProtocol.Tracks.ENTITY_METADATA,
        CraftReelProtocol.Tracks.ENTITY_EQUIPMENT,
        CraftReelProtocol.Tracks.ENTITY_POTION
    );

    private String sourceType;
    private final Map<Integer, EntityMetadataValue> sourceMetadata = new LinkedHashMap<>();
    private Map<Integer, EntityMetadataValue> targetMetadata;

    public MobTranslation(@NotNull TranslationContext context, @NotNull EntityTypeHandle type) {
        super(context, type);
        this.sourceType = type.equals(CraftReelProtocol.Entities.PLAYER) ? PLAYER : null;
    }

    @Override
    protected void translate(@NotNull EntityUpdate update) {
        for (TrackUpdate<EntityMeta, Void> step : updates(update, CraftReelProtocol.Tracks.ENTITY_META)) {
            if (step instanceof TrackUpdate.Snapshot<EntityMeta, Void> snapshot && !translateMeta(snapshot.state())) {
                drop();
                return;
            }
        }
        for (TrackHandle<?, ?> track : update.getTracks()) {
            if (!HANDLED_TRACKS.contains(track)) {
                copyTrack(update, track);
            }
        }
        translateMetadata(update);
        translateEquipment(update);
        translatePotions(update);
    }

    private boolean translateMeta(EntityMeta meta) {
        int objectData = context.legacySource() && meta.type().equals(FALLING_BLOCK)
            ? legacyFallingBlock(meta.objectData()) : meta.objectData();
        String type = context.converter().entityType(meta.type());
        Integer convertedData = type == null ? null : context.converter().objectData(meta.type(), objectData);
        if (convertedData == null) {
            return false;
        }
        sourceType = meta.type();
        target().recordState(CraftReelProtocol.Tracks.ENTITY_META,
            new EntityMeta(meta.id(), meta.worldId(), type, convertedData));
        return true;
    }

    private static int legacyFallingBlock(int objectData) {
        return (objectData & 0xFFF) << 4 | objectData >> LEGACY_FALLING_BLOCK_DATA_SHIFT & 0xF;
    }

    private void translateMetadata(EntityUpdate update) {
        List<TrackUpdate<EntityMetadata, EntityMetadataDelta>> steps = updates(update,
            CraftReelProtocol.Tracks.ENTITY_METADATA);
        if (steps.isEmpty()) {
            return;
        }
        boolean snapshot = false;
        Set<Integer> changed = new HashSet<>();
        for (TrackUpdate<EntityMetadata, EntityMetadataDelta> step : steps) {
            if (step instanceof TrackUpdate.Snapshot<EntityMetadata, EntityMetadataDelta> state) {
                for (Map.Entry<Integer, EntityMetadataValue> entry : state.state().values().entrySet()) {
                    if (!entry.getValue().equals(sourceMetadata.get(entry.getKey()))) {
                        changed.add(entry.getKey());
                    }
                }
                sourceMetadata.clear();
                sourceMetadata.putAll(state.state().values());
                snapshot = true;
            } else if (step instanceof TrackUpdate.Delta<EntityMetadata, EntityMetadataDelta> delta) {
                sourceMetadata.put(delta.delta().index(), delta.delta().after());
                changed.add(delta.delta().index());
            }
        }
        Map<Integer, EntityMetadataValue> converted = new LinkedHashMap<>(
            context.converter().metadata(sourceType == null ? "" : sourceType, sourceMetadata, changed));
        if (snapshot || targetMetadata == null || !targetMetadata.keySet().equals(converted.keySet())) {
            target().recordState(CraftReelProtocol.Tracks.ENTITY_METADATA, new EntityMetadata(converted));
        } else {
            for (Map.Entry<Integer, EntityMetadataValue> entry : converted.entrySet()) {
                EntityMetadataValue before = targetMetadata.get(entry.getKey());
                if (!before.equals(entry.getValue())) {
                    target().recordDelta(CraftReelProtocol.Tracks.ENTITY_METADATA,
                        new EntityMetadataDelta(entry.getKey(), before, entry.getValue()));
                }
            }
        }
        targetMetadata = converted;
    }

    private void translateEquipment(EntityUpdate update) {
        for (TrackUpdate<EntityEquipment, EntityEquipmentDelta> step
            : updates(update, CraftReelProtocol.Tracks.ENTITY_EQUIPMENT)) {
            if (step instanceof TrackUpdate.Snapshot<EntityEquipment, EntityEquipmentDelta> state) {
                Map<Integer, ItemStack> items = new LinkedHashMap<>();
                for (Map.Entry<Integer, ItemStack> entry : state.state().items().entrySet()) {
                    if (keepsSlot(entry.getKey(), entry.getValue())) {
                        items.put(entry.getKey(), context.converter().item(entry.getValue()));
                    }
                }
                target().recordState(CraftReelProtocol.Tracks.ENTITY_EQUIPMENT, new EntityEquipment(items));
            } else if (step instanceof TrackUpdate.Delta<EntityEquipment, EntityEquipmentDelta> delta) {
                EntityEquipmentDelta change = delta.delta();
                if (keepsSlot(change.slot(), change.after())) {
                    target().recordDelta(CraftReelProtocol.Tracks.ENTITY_EQUIPMENT, new EntityEquipmentDelta(
                        change.slot(), context.converter().item(change.before()),
                        context.converter().item(change.after())));
                }
            }
        }
    }

    private boolean keepsSlot(int slot, ItemStack item) {
        if (context.target() != MinecraftVersion.V1_8 || slot != EntityEquipment.OFF_HAND) {
            return true;
        }
        if (!item.isEmpty()) {
            context.report().warn("dropped an off-hand item that 1.8 cannot show");
        }
        return false;
    }

    private void translatePotions(EntityUpdate update) {
        for (TrackUpdate<EntityPotionEffectState, Void> step : updates(update, CraftReelProtocol.Tracks.ENTITY_POTION)) {
            if (step instanceof TrackUpdate.Snapshot<EntityPotionEffectState, Void> state) {
                List<EntityPotionEffect> effects = new ArrayList<>();
                for (EntityPotionEffect effect : state.state().effects()) {
                    EntityPotionEffect converted = context.converter().potionEffect(effect);
                    if (converted != null) {
                        effects.add(converted);
                    }
                }
                target().recordState(CraftReelProtocol.Tracks.ENTITY_POTION, new EntityPotionEffectState(effects));
            }
        }
    }

}
