package dev.tommyjs.craftreel.converter;

import dev.tommyjs.arcade.mcv.mappings.ConversionReport;
import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.recording.RecordingMeta;
import dev.tommyjs.reel.recorder.ReelRecorder;
import dev.tommyjs.reel.replay.ReplayCursor;
import dev.tommyjs.reel.replay.update.EntityUpdate;
import dev.tommyjs.reel.replay.update.TrackUpdate;
import dev.tommyjs.reel.track.EntityTypeHandle;
import dev.tommyjs.reel.track.EventTrackModel;
import dev.tommyjs.reel.track.SnapshotTrackModel;
import dev.tommyjs.reel.track.TrackHandle;
import dev.tommyjs.reel.track.TrackRegistry;
import dev.tommyjs.reel.track.codec.StringCodec;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExtraTrackTest {

    private static final EntityTypeHandle NOTES = EntityTypeHandle.of("test:notes");
    private static final TrackHandle<String, Void> TITLE = TrackHandle.of("test:title", String.class, Void.class);
    private static final TrackHandle<Void, String> NOTE = TrackHandle.of("test:note", Void.class, String.class);
    private static final TrackRegistry TRACKS = CraftReelProtocol.defaultTrackRegistry()
        .register(TITLE, new TitleModel(), StringCodec.INSTANCE)
        .register(NOTE, new NoteModel(), StringCodec.INSTANCE)
        .build();

    @TempDir
    Path directory;

    @Test
    void copiesRegisteredTracksAndAppliesTranslators() throws IOException {
        Path source = directory.resolve("source.reel");
        Path converted = directory.resolve("converted.reel");
        write(source);

        ConversionReport report = new ConversionReport();
        ReelConverter.builder(MinecraftVersion.V26_3)
            .report(report)
            .tracks(TRACKS)
            .translator(NOTE, new TrackTranslator<>() {
                @Override
                public String event(@NotNull String event, @NotNull TranslationScope scope) {
                    return event.equals("drop") ? null : event + " on " + scope.target().minecraftVersion();
                }
            })
            .build()
            .convert(source, converted);

        List<String> values = read(converted);
        assertEquals(List.of("title: match", "note: hello on 26.3"), values);
        assertTrue(report.warnings().isEmpty(), report.warnings().toString());
    }

    @Test
    void dropsUnregisteredTracks() throws IOException {
        Path source = directory.resolve("source.reel");
        Path converted = directory.resolve("converted.reel");
        write(source);

        ConversionReport report = new ConversionReport();
        new ReelConverter(MinecraftVersion.V26_3, report).convert(source, converted);

        assertTrue(report.warnings().stream().anyMatch(warning -> warning.contains("test:note")),
            report.warnings().toString());
    }

    private void write(Path file) throws IOException {
        try (ReelRecorder recorder = ReelRecorder.builder()
            .setTrackRegistry(TRACKS)
            .setWriter(writer -> writer.setFile(file))
            .build()) {
            recorder.createEntity(CraftReelProtocol.Entities.RECORDING)
                .recordState(CraftReelProtocol.Tracks.RECORDING_META, new RecordingMeta(47, "1.8.8"));
            var notes = recorder.createEntity(NOTES);
            notes.recordState(TITLE, "match");
            recorder.advanceFrame();
            notes.recordEvent(NOTE, "hello");
            recorder.advanceFrame();
            notes.recordEvent(NOTE, "drop");
            recorder.advanceFrame();
        }
    }

    private List<String> read(Path file) {
        List<String> values = new ArrayList<>();
        try (ReplayCursor cursor = ReplayCursor.fromFile(file, ReelRegistries.with(TRACKS).current())) {
            cursor.addListener(update -> {
                for (EntityUpdate entity : update.getEntities()) {
                    for (TrackUpdate<String, Void> step : entity.getUpdatesFor(TITLE)) {
                        if (step instanceof TrackUpdate.Snapshot<String, Void> snapshot) {
                            values.add("title: " + snapshot.state());
                        }
                    }
                    for (TrackUpdate<Void, String> step : entity.getUpdatesFor(NOTE)) {
                        if (step instanceof TrackUpdate.Event<Void, String> event) {
                            values.add("note: " + event.event());
                        }
                    }
                }
            });
            for (long frame = 0; frame < cursor.totalFrames(); frame++) {
                cursor.seek(frame);
            }
        }
        return values;
    }

    private static final class TitleModel implements SnapshotTrackModel<String> {
    }

    private static final class NoteModel implements EventTrackModel<String> {
    }

}
