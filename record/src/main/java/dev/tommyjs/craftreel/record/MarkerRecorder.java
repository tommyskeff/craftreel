package dev.tommyjs.craftreel.record;

import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.marker.Marker;
import dev.tommyjs.craftreel.protocol.marker.MarkerList;
import dev.tommyjs.craftreel.protocol.marker.MarkersMeta;
import dev.tommyjs.craftreel.util.Identifier;
import dev.tommyjs.reel.recorder.EntityRecorder;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class MarkerRecorder {

    private final MinecraftRecording recording;
    private final EntityRecorder recorder;
    private final List<Marker> markers = new ArrayList<>();

    private MarkerRecorder(MinecraftRecording recording, EntityRecorder recorder) {
        this.recording = recording;
        this.recorder = recorder;
    }

    public static @NotNull MarkerRecorder attach(@NotNull MinecraftRecording recording, @NotNull Identifier identifier) {
        EntityRecorder recorder = recording.getRecorder().createEntity(CraftReelProtocol.Entities.MARKERS);
        recorder.recordState(CraftReelProtocol.Tracks.MARKERS_META, new MarkersMeta(identifier));
        recorder.recordState(CraftReelProtocol.Tracks.MARKER_LIST, MarkerList.EMPTY);
        return new MarkerRecorder(recording, recorder);
    }

    public static @NotNull MarkerRecorder attachDefault(@NotNull MinecraftRecording recording) {
        return recording.getDefault(MarkerRecorder.class, r -> attach(r, CraftReelProtocol.Defaults.MARKERS));
    }

    public @NotNull Marker recordMarker(@NotNull String name, @NotNull Optional<String> data) {
        Marker marker = new Marker(recording.getCurrentFrame(), name, data);
        markers.add(marker);
        recorder.recordEvent(CraftReelProtocol.Tracks.MARKER, marker);
        recorder.recordState(CraftReelProtocol.Tracks.MARKER_LIST, new MarkerList(markers));
        return marker;
    }

    public @NotNull List<Marker> markers() {
        return List.copyOf(markers);
    }

}
