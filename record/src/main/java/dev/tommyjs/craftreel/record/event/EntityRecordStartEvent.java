package dev.tommyjs.craftreel.record.event;

import dev.tommyjs.craftreel.record.MinecraftRecording;
import org.bukkit.entity.Entity;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public class EntityRecordStartEvent extends RecordingEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final @NotNull Entity entity;
    private final @NotNull UUID recordedId;

    public EntityRecordStartEvent(@NotNull MinecraftRecording recording, @NotNull Entity entity,
                                  @NotNull UUID recordedId) {
        super(recording);
        this.entity = entity;
        this.recordedId = recordedId;
    }

    public @NotNull Entity getEntity() {
        return entity;
    }

    public @NotNull UUID getRecordedId() {
        return recordedId;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

}
