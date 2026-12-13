package dev.tommyjs.craftreel.record;

import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.reel.recorder.ReelRecorder;
import dev.tommyjs.reel.replay.ReplayCursor;
import dev.tommyjs.reel.replay.update.EntityUpdate;
import dev.tommyjs.reel.replay.update.TrackUpdate;
import dev.tommyjs.reel.track.TrackHandle;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class TestReel {

    private TestReel() {
    }

    public static ReelRecorder recorder(Path file) {
        return ReelRecorder.builder()
            .setTrackRegistry(CraftReelProtocol.defaultTrackRegistry().build())
            .setWriter(writer -> writer.setFile(file))
            .build();
    }

    public static <D> List<D> events(Path file, TrackHandle<Void, D> track) {
        List<D> events = new ArrayList<>();
        try (ReplayCursor cursor = ReplayCursor.fromFile(file, CraftReelProtocol.defaultTrackRegistry().build())) {
            cursor.addListener(update -> {
                for (EntityUpdate entity : update.getEntities()) {
                    for (TrackUpdate<Void, D> step : entity.getUpdatesFor(track)) {
                        if (step instanceof TrackUpdate.Event<Void, D> event) {
                            events.add(event.event());
                        }
                    }
                }
            });
            for (long frame = 0; frame < cursor.totalFrames(); frame++) {
                cursor.seek(frame);
            }
        }
        return events;
    }

}
