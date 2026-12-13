package dev.tommyjs.craftreel.converter.translate;

import dev.tommyjs.craftreel.converter.TrackTranslator;
import dev.tommyjs.craftreel.converter.TranslationScope;
import dev.tommyjs.craftreel.converter.MinecraftVersion;
import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.block.BlockOverlayChange;
import dev.tommyjs.craftreel.protocol.block.BlockOverlays;
import dev.tommyjs.craftreel.protocol.entity.EntityAppearance;
import dev.tommyjs.craftreel.protocol.item.ItemStack;
import dev.tommyjs.craftreel.protocol.viewer.ViewerSound;
import dev.tommyjs.craftreel.protocol.world.ParticleEvent;
import dev.tommyjs.craftreel.protocol.world.SoundEvent;
import dev.tommyjs.craftreel.protocol.world.WorldBorderState;
import dev.tommyjs.craftreel.protocol.world.WorldEvent;
import dev.tommyjs.reel.recorder.EntityRecorder;
import dev.tommyjs.reel.replay.update.EntityUpdate;
import dev.tommyjs.reel.replay.update.TrackUpdate;
import dev.tommyjs.reel.track.EntityTypeHandle;
import dev.tommyjs.reel.track.TrackHandle;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

public class EntityTranslation {

    protected final TranslationContext context;
    private final EntityTypeHandle type;
    private EntityRecorder target;
    private boolean dropped;

    public EntityTranslation(@NotNull TranslationContext context, @NotNull EntityTypeHandle type) {
        this.context = context;
        this.type = type;
    }

    public final void apply(@NotNull EntityUpdate update) {
        if (dropped) {
            return;
        }
        translate(update);
    }

    protected void translate(@NotNull EntityUpdate update) {
        for (TrackHandle<?, ?> track : update.getTracks()) {
            copyTrack(update, track);
        }
    }

    public void close() {
        if (target != null) {
            target.close();
            target = null;
        }
    }

    protected final void drop() {
        dropped = true;
        close();
    }

    protected final boolean isDropped() {
        return dropped;
    }

    protected final @NotNull EntityRecorder target() {
        if (target == null) {
            target = context.recorder().createEntity(type);
        }
        return target;
    }

    protected final boolean hasTarget() {
        return target != null;
    }

    protected final <S, D> void copyTrack(@NotNull EntityUpdate update, @NotNull TrackHandle<S, D> track) {
        for (TrackUpdate<S, D> step : update.getUpdatesFor(track)) {
            copy(track, step);
        }
    }

    @SuppressWarnings("unchecked")
    protected final <S, D> void copy(@NotNull TrackHandle<S, D> track, @NotNull TrackUpdate<S, D> step) {
        TrackTranslator<S, D> translator = context.translator(track);
        if (translator != null) {
            translate(track, step, translator);
            return;
        }
        switch (step) {
            case TrackUpdate.Snapshot<S, D> snapshot -> target().recordState(track, convertState(track, snapshot.state()));
            case TrackUpdate.Delta<S, D> delta -> target().recordDelta(track, convertDelta(track, delta.delta()));
            case TrackUpdate.Event<S, D> event -> {
                D converted = convertEvent(track, event.event());
                if (converted != null) {
                    target().recordEvent((TrackHandle<Void, D>) track, converted);
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    private <S, D> void translate(TrackHandle<S, D> track, TrackUpdate<S, D> step, TrackTranslator<S, D> translator) {
        TranslationScope scope = context.scope();
        switch (step) {
            case TrackUpdate.Snapshot<S, D> snapshot -> {
                S state = translator.state(snapshot.state(), scope);
                if (state != null) {
                    target().recordState(track, state);
                }
            }
            case TrackUpdate.Delta<S, D> delta -> {
                D converted = translator.delta(delta.delta(), scope);
                if (converted != null) {
                    target().recordDelta(track, converted);
                }
            }
            case TrackUpdate.Event<S, D> event -> {
                D converted = translator.event(event.event(), scope);
                if (converted != null) {
                    target().recordEvent((TrackHandle<Void, D>) track, converted);
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    private <S> S convertState(TrackHandle<S, ?> track, S state) {
        if (track.equals(CraftReelProtocol.Tracks.WORLD_BORDER)) {
            WorldBorderState border = (WorldBorderState) state;
            MinecraftVersion target = context.target();
            return (S) new WorldBorderState(border.centerX(), border.centerZ(),
                target.clampBorderDiameter(border.diameter()), target.clampBorderDiameter(border.targetDiameter()),
                border.remainingMillis(), border.warningBlocks(), border.warningSeconds());
        }
        if (track.equals(CraftReelProtocol.Tracks.ENTITY_APPEARANCE)) {
            return (S) convertAppearance((EntityAppearance) state);
        }
        if (track.equals(CraftReelProtocol.Tracks.BLOCK_OVERLAYS)) {
            Map<Long, Integer> blocks = new HashMap<>();
            ((BlockOverlays) state).blocks().forEach((position, block) -> blocks.put(position, convertBlock(block)));
            return (S) new BlockOverlays(blocks);
        }
        return state;
    }

    @SuppressWarnings("unchecked")
    private <D> D convertDelta(TrackHandle<?, D> track, D delta) {
        if (track.equals(CraftReelProtocol.Tracks.BLOCK_OVERLAYS)) {
            BlockOverlayChange change = (BlockOverlayChange) delta;
            return (D) new BlockOverlayChange(change.position(), convertBlock(change.previous()),
                convertBlock(change.next()));
        }
        return delta;
    }

    private EntityAppearance convertAppearance(EntityAppearance appearance) {
        Map<Integer, ItemStack> equipment = new HashMap<>();
        appearance.equipment().forEach((slot, item) -> equipment.put(slot, context.converter().item(item)));
        return new EntityAppearance(appearance.glowing(), appearance.invisible(), appearance.name(),
            appearance.nameVisible(), equipment);
    }

    private int convertBlock(int state) {
        return context.converter().blockState(state, null);
    }

    private OptionalInt convertBlock(OptionalInt state) {
        return state.isPresent() ? OptionalInt.of(convertBlock(state.getAsInt())) : OptionalInt.empty();
    }

    @SuppressWarnings("unchecked")
    private <D> @Nullable D convertEvent(TrackHandle<?, D> track, D event) {
        if (track.equals(CraftReelProtocol.Tracks.SOUND)) {
            return (D) context.converter().sound((SoundEvent) event);
        }
        if (track.equals(CraftReelProtocol.Tracks.PARTICLE)) {
            return (D) context.converter().particle((ParticleEvent) event);
        }
        if (track.equals(CraftReelProtocol.Tracks.WORLD_EVENT)) {
            return (D) context.converter().worldEvent((WorldEvent) event);
        }
        if (track.equals(CraftReelProtocol.Tracks.VIEWER_SOUND)) {
            ViewerSound sound = (ViewerSound) event;
            SoundEvent converted = context.converter().sound(new SoundEvent(sound.sound(), 0, 0, 0, sound.volume(),
                sound.pitch()));
            return converted == null ? null
                : (D) new ViewerSound(converted.sound(), converted.volume(), converted.pitch());
        }
        return event;
    }

    protected static <S, D> @NotNull List<TrackUpdate<S, D>> updates(@NotNull EntityUpdate update,
                                                                     @NotNull TrackHandle<S, D> track) {
        return update.getUpdatesFor(track);
    }

}
