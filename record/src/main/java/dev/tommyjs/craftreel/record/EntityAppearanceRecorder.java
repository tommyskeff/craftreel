package dev.tommyjs.craftreel.record;

import dev.tommyjs.craftreel.platform.MinecraftPlatform;
import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.entity.EntityAppearance;
import dev.tommyjs.craftreel.protocol.entity.EntityOverrideTarget;
import dev.tommyjs.craftreel.protocol.item.ItemStack;
import dev.tommyjs.reel.recorder.EntityRecorder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class EntityAppearanceRecorder {

    private final MinecraftRecording recording;
    private final Map<UUID, EntityRecorder> overrides = new HashMap<>();

    private EntityAppearanceRecorder(MinecraftRecording recording) {
        this.recording = recording;
    }

    public static @NotNull EntityAppearanceRecorder attach(@NotNull MinecraftRecording recording) {
        return new EntityAppearanceRecorder(recording);
    }

    public static @NotNull EntityAppearanceRecorder attachDefault(@NotNull MinecraftRecording recording) {
        return recording.getDefault(EntityAppearanceRecorder.class, EntityAppearanceRecorder::attach);
    }

    public static @NotNull ItemStack item(@Nullable org.bukkit.inventory.ItemStack item) {
        byte[] nbt = MinecraftPlatform.get().record().serializeItem(item);
        return nbt == null ? ItemStack.EMPTY : ItemStack.of(nbt);
    }

    public void recordAppearance(@NotNull UUID recordedId, @NotNull EntityAppearance appearance) {
        if (appearance.isEmpty()) {
            clear(recordedId);
            return;
        }
        overrides.computeIfAbsent(recordedId, this::create)
            .recordState(CraftReelProtocol.Tracks.ENTITY_APPEARANCE, appearance);
    }

    public void clear(@NotNull UUID recordedId) {
        EntityRecorder override = overrides.remove(recordedId);
        if (override != null) {
            override.close();
        }
    }

    private EntityRecorder create(UUID recordedId) {
        EntityRecorder override = recording.getRecorder().createEntity(CraftReelProtocol.Entities.ENTITY_OVERRIDE);
        override.recordState(CraftReelProtocol.Tracks.ENTITY_OVERRIDE_TARGET, new EntityOverrideTarget(recordedId));
        return override;
    }

}
