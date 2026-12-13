package dev.tommyjs.craftreel.record;

import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.title.Title;
import dev.tommyjs.craftreel.protocol.title.TitleUpdate;
import dev.tommyjs.reel.recorder.ReelRecorder;
import dev.tommyjs.reel.replay.ReplayCursor;
import dev.tommyjs.reel.replay.update.EntityUpdate;
import dev.tommyjs.reel.replay.update.TrackUpdate;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TextRecorderTest {

    @TempDir
    Path directory;

    @Test
    void recordsTitlePartsOnTheirOwn() throws IOException {
        Path file = directory.resolve("titles.reel");
        Component title = Component.text("Round 2");
        Component subtitle = Component.text("Fight!");
        try (ReelRecorder recorder = ReelRecorder.builder()
            .setTrackRegistry(CraftReelProtocol.defaultTrackRegistry().build())
            .setWriter(writer -> writer.setFile(file))
            .build()) {
            TextRecorder text = TextRecorder.attach(recording(recorder), CraftReelProtocol.Defaults.TEXT);
            text.recordTitleTimes(5, 40, 10);
            text.recordSubtitle(subtitle);
            text.recordTitle(title);
            recorder.advanceFrame();
            text.recordClearTitle();
            text.recordResetTitle();
            text.recordTitle(title, subtitle, 1, 2, 3);
            recorder.advanceFrame();
        }

        assertEquals(List.of(
            new TitleUpdate.Times(5, 40, 10),
            new TitleUpdate.Subtitle(subtitle),
            new TitleUpdate.Text(title),
            new TitleUpdate.Clear(false),
            new TitleUpdate.Clear(true),
            new Title(title, subtitle, 1, 2, 3)), read(file));
    }

    private static MinecraftRecording recording(ReelRecorder recorder) {
        return (MinecraftRecording) Proxy.newProxyInstance(TextRecorderTest.class.getClassLoader(),
            new Class<?>[]{MinecraftRecording.class}, (proxy, method, args) -> {
                if (method.getName().equals("getRecorder")) {
                    return recorder;
                }
                throw new UnsupportedOperationException(method.getName());
            });
    }

    private static List<Object> read(Path file) {
        List<Object> events = new ArrayList<>();
        try (ReplayCursor cursor = ReplayCursor.fromFile(file, CraftReelProtocol.defaultTrackRegistry().build())) {
            cursor.addListener(update -> {
                for (EntityUpdate entity : update.getEntities()) {
                    for (TrackUpdate<Void, TitleUpdate> step : entity.getUpdatesFor(CraftReelProtocol.Tracks.TITLE_UPDATE)) {
                        if (step instanceof TrackUpdate.Event<Void, TitleUpdate> event) {
                            events.add(event.event());
                        }
                    }
                    for (TrackUpdate<Void, Title> step : entity.getUpdatesFor(CraftReelProtocol.Tracks.TITLE)) {
                        if (step instanceof TrackUpdate.Event<Void, Title> event) {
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
