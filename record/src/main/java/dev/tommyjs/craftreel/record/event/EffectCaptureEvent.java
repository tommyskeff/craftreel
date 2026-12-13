package dev.tommyjs.craftreel.record.event;

import dev.tommyjs.craftreel.record.MinecraftRecording;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class EffectCaptureEvent extends RecordingEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final @NotNull World world;
    private final @Nullable Player recipient;
    private final @NotNull Object effect;
    private boolean cancelled;

    public EffectCaptureEvent(@NotNull MinecraftRecording recording, @NotNull World world, @Nullable Player recipient,
                              @NotNull Object effect) {
        super(recording);
        this.world = world;
        this.recipient = recipient;
        this.effect = effect;
    }

    public @NotNull World getWorld() {
        return world;
    }

    public @Nullable Player getRecipient() {
        return recipient;
    }

    public @NotNull Object getEffect() {
        return effect;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

}
