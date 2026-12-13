package dev.tommyjs.craftreel.replay.base;

import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.marker.Marker;
import dev.tommyjs.craftreel.protocol.marker.MarkerList;
import dev.tommyjs.reel.recorder.EntityRecorder;
import dev.tommyjs.reel.recorder.ReelRecorder;
import dev.tommyjs.reel.scene.SceneResourceKey;
import dev.tommyjs.reel.scene.SceneResourceManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class ReplayMarkersTest {

    @TempDir
    Path directory;

    @Test
    void readsEveryMarkerInARecording() throws IOException {
        Path file = directory.resolve("markers.reel");
        Marker start = new Marker(2, "round_start", Optional.of("{\"round\":1}"));
        Marker end = new Marker(30, "round_end", Optional.empty());
        try (ReelRecorder recorder = ReelRecorder.builder()
            .setTrackRegistry(CraftReelProtocol.defaultTrackRegistry().build())
            .setWriter(writer -> writer.setFile(file))
            .build()) {
            EntityRecorder markers = recorder.createEntity(CraftReelProtocol.Entities.MARKERS);
            markers.recordState(CraftReelProtocol.Tracks.MARKER_LIST, MarkerList.EMPTY);
            advance(recorder, 2);
            markers.recordEvent(CraftReelProtocol.Tracks.MARKER, start);
            markers.recordState(CraftReelProtocol.Tracks.MARKER_LIST, new MarkerList(List.of(start)));
            advance(recorder, 28);
            markers.recordEvent(CraftReelProtocol.Tracks.MARKER, end);
            markers.recordState(CraftReelProtocol.Tracks.MARKER_LIST, new MarkerList(List.of(start, end)));
            advance(recorder, 100);
        }

        assertEquals(List.of(start, end), ReplayMarkers.read(file));
    }

    @Test
    void listenersHearMarkersAsPlaybackReachesThem() {
        Resources resources = new Resources();
        ReplayMarkers markers = ReplayMarkers.of(resources);
        assertSame(markers, ReplayMarkers.of(resources));
        List<Marker> heard = new ArrayList<>();
        Marker marker = new Marker(5, "bed_broken", Optional.empty());
        markers.addListener(heard::add);

        markers.update(List.of(marker));
        markers.reached(marker);

        assertEquals(List.of(marker), markers.passed());
        assertEquals(List.of(marker), heard);
    }

    private static final class Resources implements SceneResourceManager {

        private final Map<SceneResourceKey<?, ?>, Map<Object, Object>> values = new HashMap<>();

        @Override
        public <K, V> void publish(@NotNull SceneResourceKey<K, V> key, @NotNull K id, @NotNull V value) {
            values.computeIfAbsent(key, ignored -> new HashMap<>()).put(id, value);
        }

        @Override
        public <K, V> void unpublish(@NotNull SceneResourceKey<K, V> key, @NotNull K id) {
            values.getOrDefault(key, new HashMap<>()).remove(id);
        }

        @Override
        @SuppressWarnings("unchecked")
        public <K, V> @Nullable V find(@NotNull SceneResourceKey<K, V> key, @NotNull K id) {
            return (V) values.getOrDefault(key, Map.of()).get(id);
        }

        @Override
        @SuppressWarnings("unchecked")
        public <K, V> @NotNull Collection<V> getResources(@NotNull SceneResourceKey<K, V> key) {
            return (Collection<V>) values.getOrDefault(key, Map.of()).values();
        }

    }

    private static void advance(ReelRecorder recorder, int frames) {
        for (int frame = 0; frame < frames; frame++) {
            recorder.advanceFrame();
        }
    }

}
