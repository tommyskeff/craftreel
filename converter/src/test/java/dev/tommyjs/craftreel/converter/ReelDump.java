package dev.tommyjs.craftreel.converter;

import dev.tommyjs.reel.replay.ReplayCursor;
import dev.tommyjs.reel.replay.update.EntityTrackUpdate;
import dev.tommyjs.reel.replay.update.TrackUpdate;
import dev.tommyjs.reel.track.EntityTypeHandle;
import dev.tommyjs.reel.track.TrackHandle;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

record ReelDump(long totalFrames, List<Step> steps) {

    static ReelDump read(Path file) {
        List<Step> steps = new ArrayList<>();
        long total;
        try (ReplayCursor cursor = ReplayCursor.fromFile(file, ReelRegistries.DEFAULT.current())) {
            total = cursor.totalFrames();
            long[] frame = {0};
            cursor.addListener(update -> {
                for (EntityTrackUpdate step : update.getUpdates()) {
                    steps.add(new Step(frame[0], step.getEntity().getEntityId(), step.getEntity().getEntityType(),
                        step.getTrack(), step.getUpdate()));
                }
            });
            for (; frame[0] < total; frame[0]++) {
                cursor.seek(frame[0]);
            }
        }
        return new ReelDump(total, steps);
    }

    List<Step> steps(EntityTypeHandle type, TrackHandle<?, ?> track) {
        return steps.stream().filter(step -> step.type().equals(type) && step.track().equals(track)).toList();
    }

    @SuppressWarnings("unchecked")
    <S> S state(EntityTypeHandle type, TrackHandle<S, ?> track) {
        for (Step step : steps(type, track)) {
            if (step.update() instanceof TrackUpdate.Snapshot<?, ?> snapshot) {
                return (S) snapshot.state();
            }
        }
        throw new AssertionError("no " + track.identifier() + " state on " + type.identifier());
    }

    @SuppressWarnings("unchecked")
    <D> List<Timed<D>> changes(EntityTypeHandle type, TrackHandle<?, D> track) {
        List<Timed<D>> changes = new ArrayList<>();
        for (Step step : steps(type, track)) {
            if (step.update() instanceof TrackUpdate.Delta<?, ?> delta) {
                changes.add(new Timed<>(step.frame(), (D) delta.delta()));
            } else if (step.update() instanceof TrackUpdate.Event<?, ?> event) {
                changes.add(new Timed<>(step.frame(), (D) event.event()));
            }
        }
        return changes;
    }

    record Step(long frame, long entityId, EntityTypeHandle type, TrackHandle<?, ?> track, TrackUpdate<?, ?> update) {
    }

    record Timed<D>(long frame, D value) {
    }

}
