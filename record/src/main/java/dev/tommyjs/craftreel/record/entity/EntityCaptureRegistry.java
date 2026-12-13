package dev.tommyjs.craftreel.record.entity;

import dev.tommyjs.craftreel.platform.record.WorldListener;
import dev.tommyjs.craftreel.record.MinecraftRecording;
import dev.tommyjs.craftreel.record.RecordingError;
import dev.tommyjs.craftreel.record.event.EntityRecordEvent;
import dev.tommyjs.craftreel.record.event.EntityRecordStartEvent;
import dev.tommyjs.craftreel.record.world.ChunkBounds;
import dev.tommyjs.craftreel.util.Identifier;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class EntityCaptureRegistry implements WorldListener {

    private final MinecraftRecording recording;
    private final Identifier worldId;
    private final ChunkBounds bounds;
    private final Map<UUID, EntityCapture> captures = new LinkedHashMap<>();

    public EntityCaptureRegistry(MinecraftRecording recording, Identifier worldId, ChunkBounds bounds) {
        this.recording = recording;
        this.worldId = worldId;
        this.bounds = bounds;
    }

    public void add(Entity entity) {
        if (captures.containsKey(entity.getUniqueId())) {
            return;
        }
        Location loc = entity.getLocation();
        if (!bounds.contains(loc.getBlockX() >> 4, loc.getBlockZ() >> 4)) {
            return;
        }
        EntityRecordEvent event = new EntityRecordEvent(recording, entity);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return;
        }
        EntityCapture capture = new EntityCapture(recording, entity, worldId);
        if (capture.isActive()) {
            captures.put(entity.getUniqueId(), capture);
            Bukkit.getPluginManager().callEvent(new EntityRecordStartEvent(recording, entity, capture.id()));
        }
    }

    public void release(Entity entity) {
        EntityCapture capture = captures.remove(entity.getUniqueId());
        if (capture != null) {
            capture.remove();
        }
    }

    @Override
    public void onEntityAdd(@NotNull Entity entity) {
        add(entity);
    }

    @Override
    public void onEntityRemove(@NotNull Entity entity) {
        release(entity);
    }

    @Override
    public void onError(@NotNull Throwable error) {
        recording.reportError(new RecordingError(RecordingError.Stage.WORLD, error));
    }

    public int size() {
        return captures.size();
    }

    public void tickAll() {
        for (EntityCapture capture : captures.values()) {
            capture.tick();
        }
    }

    public void stopAll() {
        for (EntityCapture capture : captures.values()) {
            capture.stop();
        }
        captures.clear();
    }

    public EntityCapture byEntity(Entity entity) {
        return captures.get(entity.getUniqueId());
    }

}
