package dev.tommyjs.craftreel.converter;

import dev.tommyjs.arcade.mcv.mappings.ConversionReport;
import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.recording.RecordingMeta;
import dev.tommyjs.craftreel.protocol.text.TextContext;
import dev.tommyjs.craftreel.protocol.title.TitleUpdate;
import dev.tommyjs.reel.recorder.EntityRecorder;
import dev.tommyjs.reel.recorder.ReelRecorder;
import dev.tommyjs.reel.replay.ReplayCursor;
import dev.tommyjs.reel.replay.update.EntityUpdate;
import dev.tommyjs.reel.replay.update.TrackUpdate;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TitleUpdateConversionTest {

    private static final List<TitleUpdate> UPDATES = List.of(
        new TitleUpdate.Times(5, 40, 10),
        new TitleUpdate.Subtitle(Component.text("Fight!")),
        new TitleUpdate.Text(Component.text("Round 2")),
        new TitleUpdate.Clear(true));

    @TempDir
    Path directory;

    @Test
    void copiesTitleUpdates() throws IOException {
        Path source = directory.resolve("source.reel");
        Path converted = directory.resolve("converted.reel");
        try (ReelRecorder recorder = ReelRecorder.builder()
            .setTrackRegistry(CraftReelProtocol.defaultTrackRegistry().build())
            .setWriter(writer -> writer.setFile(source))
            .build()) {
            recorder.createEntity(CraftReelProtocol.Entities.RECORDING)
                .recordState(CraftReelProtocol.Tracks.RECORDING_META, new RecordingMeta(47, "1.8.8"));
            EntityRecorder text = recorder.createEntity(CraftReelProtocol.Entities.TEXT);
            text.recordState(CraftReelProtocol.Tracks.TEXT_META, new TextContext(CraftReelProtocol.Defaults.TEXT));
            for (TitleUpdate update : UPDATES) {
                recorder.advanceFrame();
                text.recordEvent(CraftReelProtocol.Tracks.TITLE_UPDATE, update);
            }
            recorder.advanceFrame();
        }

        ConversionReport report = new ConversionReport();
        new ReelConverter(MinecraftVersion.V26_3, report).convert(source, converted);

        assertEquals(UPDATES, read(converted));
        assertTrue(report.warnings().isEmpty(), report.warnings().toString());
    }

    private static List<TitleUpdate> read(Path file) {
        List<TitleUpdate> updates = new ArrayList<>();
        try (ReplayCursor cursor = ReplayCursor.fromFile(file, CraftReelProtocol.defaultTrackRegistry().build())) {
            cursor.addListener(update -> {
                for (EntityUpdate entity : update.getEntities()) {
                    for (TrackUpdate<Void, TitleUpdate> step : entity.getUpdatesFor(CraftReelProtocol.Tracks.TITLE_UPDATE)) {
                        if (step instanceof TrackUpdate.Event<Void, TitleUpdate> event) {
                            updates.add(event.event());
                        }
                    }
                }
            });
            for (long frame = 0; frame < cursor.totalFrames(); frame++) {
                cursor.seek(frame);
            }
        }
        return updates;
    }

}
