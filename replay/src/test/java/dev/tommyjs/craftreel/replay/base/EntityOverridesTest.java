package dev.tommyjs.craftreel.replay.base;

import com.github.retrooper.packetevents.manager.server.ServerVersion;
import dev.tommyjs.craftreel.replay.TestPacketEvents;
import dev.tommyjs.craftreel.replay.entity.EntityOverride;
import dev.tommyjs.craftreel.replay.entity.VirtualEntity;
import dev.tommyjs.reel.scene.SceneResourceKey;
import dev.tommyjs.reel.scene.SceneResourceManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntityOverridesTest {

    private final UUID id = UUID.randomUUID();

    @Test
    void sharesOneStorePerScene() {
        Resources resources = new Resources();
        assertSame(EntityOverrides.of(resources), EntityOverrides.of(resources));
    }

    @Test
    void appliesOverridesToEntitiesWhenTheySpawnAndWhenTheyChange() {
        TestPacketEvents.use(ServerVersion.V_26_3);
        EntityOverrides overrides = EntityOverrides.of(new Resources());
        EntityOverride glowing = EntityOverride.NONE.withGlowing(true);
        overrides.set(id, glowing);

        List<EntityOverride> first = new ArrayList<>();
        VirtualEntity entity = entity(first);
        overrides.attach(id, entity);
        assertEquals(List.of(glowing), first);

        overrides.update(id, override -> override.withInvisible(true));
        assertEquals(glowing.withInvisible(true).flagValues(), first.get(1).flagValues());

        overrides.detach(id, entity);
        List<EntityOverride> second = new ArrayList<>();
        overrides.attach(id, entity(second));
        assertEquals(1, second.size());
        assertEquals(2, first.size());

        overrides.clear(id);
        assertTrue(second.get(1).isEmpty());
        assertTrue(overrides.get(id).isEmpty());
    }

    private static VirtualEntity entity(List<EntityOverride> applied) {
        return (VirtualEntity) Proxy.newProxyInstance(EntityOverridesTest.class.getClassLoader(),
            new Class<?>[]{VirtualEntity.class}, (proxy, method, args) -> {
                if (method.getName().equals("setOverride")) {
                    applied.add((EntityOverride) args[0]);
                    return null;
                }
                return switch (method.getName()) {
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> null;
                };
            });
    }

    private static final class Resources implements SceneResourceManager {

        private final Map<SceneResourceKey<?, ?>, Map<Object, Object>> values = new HashMap<>();

        @Override
        public <K, V> void publish(@NotNull SceneResourceKey<K, V> key, @NotNull K id, @NotNull V value) {
            values.computeIfAbsent(key, ignored -> new HashMap<>()).put(id, value);
        }

        @Override
        public <K, V> void unpublish(@NotNull SceneResourceKey<K, V> key, @NotNull K id) {
            values.getOrDefault(key, new HashMap<>()).remove(id);
        }

        @Override
        @SuppressWarnings("unchecked")
        public <K, V> @Nullable V find(@NotNull SceneResourceKey<K, V> key, @NotNull K id) {
            return (V) values.getOrDefault(key, Map.of()).get(id);
        }

        @Override
        @SuppressWarnings("unchecked")
        public <K, V> @NotNull Collection<V> getResources(@NotNull SceneResourceKey<K, V> key) {
            return (Collection<V>) values.getOrDefault(key, Map.of()).values();
        }

    }

}
