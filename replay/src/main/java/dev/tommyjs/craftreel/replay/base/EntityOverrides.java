package dev.tommyjs.craftreel.replay.base;

import dev.tommyjs.craftreel.replay.MinecraftReplay;
import dev.tommyjs.craftreel.replay.entity.EntityOverride;
import dev.tommyjs.craftreel.replay.entity.VirtualEntity;
import dev.tommyjs.reel.scene.SceneResourceManager;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.UnaryOperator;

public final class EntityOverrides {

    public static final String KEY = "entity_overrides";

    private final Map<UUID, EntityOverride> overrides = new HashMap<>();
    private final Map<UUID, VirtualEntity> entities = new HashMap<>();

    public static @NotNull EntityOverrides of(@NotNull MinecraftReplay replay) {
        return of(replay.getScene().getResourceManager());
    }

    public static @NotNull EntityOverrides of(@NotNull SceneResourceManager resources) {
        synchronized (resources) {
            EntityOverrides existing = resources.find(BaseResources.ENTITY_OVERRIDES, KEY);
            if (existing != null) {
                return existing;
            }
            EntityOverrides created = new EntityOverrides();
            resources.publish(BaseResources.ENTITY_OVERRIDES, KEY, created);
            return created;
        }
    }

    public synchronized @NotNull EntityOverride get(@NotNull UUID id) {
        return overrides.getOrDefault(id, EntityOverride.NONE);
    }

    public synchronized void set(@NotNull UUID id, @NotNull EntityOverride override) {
        if (override.isEmpty()) {
            overrides.remove(id);
        } else {
            overrides.put(id, override);
        }
        VirtualEntity entity = entities.get(id);
        if (entity != null) {
            entity.setOverride(override);
        }
    }

    public synchronized void update(@NotNull UUID id, @NotNull UnaryOperator<EntityOverride> change) {
        set(id, change.apply(get(id)));
    }

    public void clear(@NotNull UUID id) {
        set(id, EntityOverride.NONE);
    }

    public synchronized void clearAll() {
        for (UUID id : Map.copyOf(overrides).keySet()) {
            clear(id);
        }
    }

    public synchronized void attach(@NotNull UUID id, @NotNull VirtualEntity entity) {
        entities.put(id, entity);
        EntityOverride override = overrides.get(id);
        if (override != null) {
            entity.setOverride(override);
        }
    }

    public synchronized void detach(@NotNull UUID id, @NotNull VirtualEntity entity) {
        entities.remove(id, entity);
    }

}
