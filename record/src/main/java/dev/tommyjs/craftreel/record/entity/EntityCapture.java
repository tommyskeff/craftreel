package dev.tommyjs.craftreel.record.entity;

import com.github.retrooper.packetevents.protocol.entity.type.EntityType;
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes;
import dev.tommyjs.craftreel.platform.MinecraftPlatform;
import dev.tommyjs.craftreel.platform.record.PlayerProfile;
import dev.tommyjs.craftreel.platform.record.RecordPlatform;
import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.entity.EntityAnimationType;
import dev.tommyjs.craftreel.protocol.entity.EntityCollect;
import dev.tommyjs.craftreel.protocol.entity.EntityEquipment;
import dev.tommyjs.craftreel.protocol.entity.EntityEquipmentDelta;
import dev.tommyjs.craftreel.protocol.entity.EntityMeta;
import dev.tommyjs.craftreel.protocol.entity.EntityMetadata;
import dev.tommyjs.craftreel.protocol.entity.EntityMetadataDelta;
import dev.tommyjs.craftreel.protocol.entity.EntityMetadataValue;
import dev.tommyjs.craftreel.protocol.entity.EntityPose;
import dev.tommyjs.craftreel.protocol.entity.EntityPotionEffectState;
import dev.tommyjs.craftreel.protocol.entity.EntityPresence;
import dev.tommyjs.craftreel.protocol.entity.EntityVelocity;
import dev.tommyjs.craftreel.protocol.entity.PlayerMeta;
import dev.tommyjs.craftreel.protocol.item.ItemStack;
import dev.tommyjs.craftreel.record.MinecraftRecording;
import dev.tommyjs.craftreel.util.Identifier;
import dev.tommyjs.reel.recorder.EntityRecorder;
import io.github.retrooper.packetevents.util.SpigotConversionUtil;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class EntityCapture {

    private static final double VELOCITY_EPSILON = 1.0e-3;
    private static final int POSE_KEYFRAME_INTERVAL = 600;

    private static final Map<org.bukkit.entity.EntityType, EntityType> LEGACY_TYPE_FALLBACK = buildFallback();

    private final MinecraftRecording recording;
    private final Entity entity;
    private final Identifier worldId;

    private final UUID id = UUID.randomUUID();
    private EntityRecorder recorder;
    private EntityPose lastPose;
    private EntityPose lastKeyframe;
    private final Map<Integer, EntityMetadataValue> lastMeta = new LinkedHashMap<>();
    private final Map<Integer, ItemStack> lastEquipment = new LinkedHashMap<>();
    private final Map<Integer, org.bukkit.inventory.ItemStack> lastBukkitEquipment = new HashMap<>();
    private EntityPotionEffectState lastPotion;
    private final boolean tracksVelocity;
    private EntityVelocity lastVelocity;
    private int poseTick = 1;
    private boolean active;

    private static final ItemStack EMPTY = ItemStack.EMPTY;

    public EntityCapture(MinecraftRecording recording, Entity entity, Identifier worldId) {
        this.recording = recording;
        this.entity = entity;
        this.worldId = worldId;
        this.tracksVelocity = !(entity instanceof LivingEntity);
        this.active = snapshot();

        if (active) {
            recordInitialMetadata();
            recordInitialPotion();
            recordInitialVelocity();
        }
    }

    public void tick() {
        if (!active || recorder == null) {
            return;
        }

        EntityPose pose = getEntityPose(entity);
        boolean keyframeTick = poseTick++ % POSE_KEYFRAME_INTERVAL == 0;
        if (keyframeTick && !pose.equals(lastKeyframe)) {
            recorder.recordState(CraftReelProtocol.Tracks.ENTITY_POSE, pose);
            lastPose = pose;
            lastKeyframe = pose;
        } else if (!pose.equals(lastPose)) {
            recorder.recordDelta(CraftReelProtocol.Tracks.ENTITY_POSE, lastPose.to(pose));
            lastPose = pose;
        }

        Map<Integer, EntityMetadataValue> values = readMetadata();
        for (Map.Entry<Integer, EntityMetadataValue> entry : values.entrySet()) {
            int index = entry.getKey();
            EntityMetadataValue after = entry.getValue();
            EntityMetadataValue before = lastMeta.get(index);

            if (before == null) {
                lastMeta.put(index, after);
                continue;
            }

            if (!before.equals(after)) {
                recorder.recordDelta(CraftReelProtocol.Tracks.ENTITY_METADATA, new EntityMetadataDelta(index, before, after));
                lastMeta.put(index, after);
            }
        }

        EntityPotionEffectState potion = snapshotPotion();
        if (potion != null && !potion.equals(lastPotion)) {
            recorder.recordState(CraftReelProtocol.Tracks.ENTITY_POTION, potion);
            lastPotion = potion;
        }

        Map<Integer, ItemStack> equipment = currentEquipment();
        for (Map.Entry<Integer, ItemStack> entry : equipment.entrySet()) {
            int slot = entry.getKey();
            ItemStack after = entry.getValue();
            ItemStack before = lastEquipment.getOrDefault(slot, EMPTY);
            if (!before.equals(after)) {
                recorder.recordDelta(CraftReelProtocol.Tracks.ENTITY_EQUIPMENT, new EntityEquipmentDelta(slot, before, after));
                lastEquipment.put(slot, after);
            }
        }

        if (tracksVelocity) {
            EntityVelocity velocity = velocityOf(entity);
            if (changed(lastVelocity, velocity)) {
                recorder.recordEvent(CraftReelProtocol.Tracks.ENTITY_VELOCITY, velocity);
                lastVelocity = velocity;
            }
        }
    }

    public void onAnimation(EntityAnimationType type) {
        if (active && recorder != null) {
            recorder.recordEvent(CraftReelProtocol.Tracks.ENTITY_ANIMATION, type);
        }
    }

    public @NotNull UUID id() {
        return id;
    }

    public void onCollected(@NotNull EntityCapture collector, int amount) {
        if (active && recorder != null) {
            recorder.recordEvent(CraftReelProtocol.Tracks.ENTITY_COLLECT, new EntityCollect(collector.id(), amount));
        }
    }

    public void remove() {
        if (active && recorder != null) {
            recorder.recordState(CraftReelProtocol.Tracks.ENTITY_PRESENCE, new EntityPresence(false));
            recorder.close();
        }
        stop();
    }

    public void stop() {
        recorder = null;
        active = false;
    }

    public boolean isActive() {
        return active;
    }

    private boolean snapshot() {
        EntityPose pose = getEntityPose(entity);
        if (entity instanceof Player player) {
            recorder = recording.getRecorder().createEntity(CraftReelProtocol.Entities.PLAYER);
            PlayerProfile profile = platform().readProfile(player);
            recorder.recordState(CraftReelProtocol.Tracks.PLAYER_META, new PlayerMeta(id, worldId, profile.id(),
                profile.name(), profile.skinValue(), profile.skinSignature()));
            recorder.recordState(CraftReelProtocol.Tracks.ENTITY_POSE, pose);
            recorder.recordState(CraftReelProtocol.Tracks.ENTITY_PRESENCE, new EntityPresence(true));
            recordEquipment();
            lastPose = pose;
            lastKeyframe = pose;
            return true;
        }

        EntityType type = resolveType(entity);
        if (type == null) {
            return false;
        }

        recorder = recording.getRecorder().createEntity(CraftReelProtocol.Entities.ENTITY);
        recorder.recordState(CraftReelProtocol.Tracks.ENTITY_META, new EntityMeta(id, worldId, type.getName().toString(),
            platform().objectData(entity)));
        recorder.recordState(CraftReelProtocol.Tracks.ENTITY_POSE, pose);
        recorder.recordState(CraftReelProtocol.Tracks.ENTITY_PRESENCE, new EntityPresence(true));
        recordEquipment();
        lastPose = pose;
        lastKeyframe = pose;
        return true;
    }

    private void recordInitialMetadata() {
        Map<Integer, EntityMetadataValue> values = readMetadata();
        if (!values.isEmpty()) {
            recorder.recordState(CraftReelProtocol.Tracks.ENTITY_METADATA, new EntityMetadata(values));
            lastMeta.putAll(values);
        }
    }

    private void recordInitialPotion() {
        EntityPotionEffectState potion = snapshotPotion();
        if (potion != null && !potion.effects().isEmpty()) {
            recorder.recordState(CraftReelProtocol.Tracks.ENTITY_POTION, potion);
            lastPotion = potion;
        }
    }

    private void recordInitialVelocity() {
        if (!tracksVelocity) {
            return;
        }
        EntityVelocity velocity = velocityOf(entity);
        if (changed(null, velocity)) {
            recorder.recordEvent(CraftReelProtocol.Tracks.ENTITY_VELOCITY, velocity);
            lastVelocity = velocity;
        }
    }

    private static Map<org.bukkit.entity.EntityType, EntityType> buildFallback() {
        Map<org.bukkit.entity.EntityType, EntityType> map = new EnumMap<>(org.bukkit.entity.EntityType.class);
        mapFallback(map, "SPLASH_POTION", "minecraft:potion");
        mapFallback(map, "EGG", "minecraft:egg");
        mapFallback(map, "FISHING_HOOK", "minecraft:fishing_bobber");
        return map;
    }

    private static void mapFallback(Map<org.bukkit.entity.EntityType, EntityType> map, String bukkit, String pe) {
        try {
            EntityType resolved = EntityTypes.getByName(pe);
            if (resolved != null) {
                map.put(org.bukkit.entity.EntityType.valueOf(bukkit), resolved);
            }
        } catch (RuntimeException ignored) {
        }
    }

    private static EntityType resolveType(Entity entity) {
        try {
            EntityType type = SpigotConversionUtil.fromBukkitEntityType(entity.getType());
            if (type != null) {
                return type;
            }
        } catch (RuntimeException ignored) {
        }
        return LEGACY_TYPE_FALLBACK.get(entity.getType());
    }

    private static EntityVelocity velocityOf(Entity entity) {
        Vector v = entity.getVelocity();
        return new EntityVelocity(v.getX(), v.getY(), v.getZ());
    }

    private static boolean changed(EntityVelocity before, EntityVelocity after) {
        if (before == null) {
            return after.x() != 0 || after.y() != 0 || after.z() != 0;
        }
        double dx = after.x() - before.x();
        double dy = after.y() - before.y();
        double dz = after.z() - before.z();
        return dx * dx + dy * dy + dz * dz > VELOCITY_EPSILON * VELOCITY_EPSILON;
    }

    private EntityPotionEffectState snapshotPotion() {
        if (!(entity instanceof LivingEntity living)) {
            return null;
        }
        return new EntityPotionEffectState(platform().readPotionEffects(living));
    }

    private Map<Integer, EntityMetadataValue> readMetadata() {
        Map<Integer, EntityMetadataValue> out = new LinkedHashMap<>();
        try {
            for (Map.Entry<Integer, byte[]> entry : platform().readMetadata(entity).entrySet()) {
                out.put(entry.getKey(), EntityMetadataValue.of(entry.getValue()));
            }
        } catch (RuntimeException ignored) {
        }
        return out;
    }

    private void recordEquipment() {
        if (!(entity instanceof LivingEntity)) {
            return;
        }
        Map<Integer, ItemStack> current = currentEquipment();
        Map<Integer, ItemStack> items = new LinkedHashMap<>();
        for (Map.Entry<Integer, ItemStack> entry : current.entrySet()) {
            if (!EMPTY.equals(entry.getValue())) {
                items.put(entry.getKey(), entry.getValue());
            }
        }
        recorder.recordState(CraftReelProtocol.Tracks.ENTITY_EQUIPMENT, new EntityEquipment(items));
        lastEquipment.putAll(current);
    }

    private Map<Integer, ItemStack> currentEquipment() {
        Map<Integer, ItemStack> items = new LinkedHashMap<>();
        if (!(entity instanceof LivingEntity living)) {
            return items;
        }
        for (Map.Entry<Integer, org.bukkit.inventory.ItemStack> entry : platform().readEquipment(living).entrySet()) {
            int slot = entry.getKey();
            org.bukkit.inventory.ItemStack item = entry.getValue();
            org.bukkit.inventory.ItemStack previous = lastBukkitEquipment.get(slot);
            if (previous != null && previous.equals(item) && lastEquipment.containsKey(slot)) {
                items.put(slot, lastEquipment.get(slot));
                continue;
            }
            lastBukkitEquipment.put(slot, item == null ? null : item.clone());
            items.put(slot, convertItem(item));
        }
        return items;
    }

    private static ItemStack convertItem(org.bukkit.inventory.ItemStack item) {
        try {
            byte[] nbt = platform().serializeItem(item);
            return nbt == null ? EMPTY : ItemStack.of(nbt);
        } catch (RuntimeException e) {
            return EMPTY;
        }
    }

    private static RecordPlatform platform() {
        return MinecraftPlatform.get().record();
    }

    private static EntityPose getEntityPose(Entity entity) {
        Location l = entity.getLocation();
        return new EntityPose(l.getX(), l.getY(), l.getZ(), l.getYaw(), l.getPitch(), l.getYaw());
    }

}
