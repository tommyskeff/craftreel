package dev.tommyjs.craftreel.replay.base;

import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.marker.Marker;
import dev.tommyjs.craftreel.protocol.marker.MarkerList;
import dev.tommyjs.craftreel.replay.MinecraftReplay;
import dev.tommyjs.reel.replay.ReplayCursor;
import dev.tommyjs.reel.replay.update.EntityTrackUpdate;
import dev.tommyjs.reel.replay.update.TrackUpdate;
import dev.tommyjs.reel.scene.SceneResourceManager;
import dev.tommyjs.reel.track.TrackRegistry;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class ReplayMarkers {

    public static final String KEY = "replay_markers";

    private final List<Consumer<Marker>> listeners = new CopyOnWriteArrayList<>();
    private List<Marker> passed = List.of();

    public static @NotNull ReplayMarkers of(@NotNull MinecraftReplay replay) {
        return of(replay.getScene().getResourceManager());
    }

    public static @NotNull ReplayMarkers of(@NotNull SceneResourceManager resources) {
        synchronized (resources) {
            ReplayMarkers existing = resources.find(BaseResources.REPLAY_MARKERS, KEY);
            if (existing != null) {
                return existing;
            }
            ReplayMarkers created = new ReplayMarkers();
            resources.publish(BaseResources.REPLAY_MARKERS, KEY, created);
            return created;
        }
    }

    public static @NotNull List<Marker> read(@NotNull Path file) {
        return read(file, CraftReelProtocol.defaultTrackRegistry().build());
    }

    public static @NotNull List<Marker> read(@NotNull Path file, @NotNull TrackRegistry registry) {
        Map<Long, List<Marker>> lists = new HashMap<>();
        try (ReplayCursor cursor = ReplayCursor.fromFile(file, registry)) {
            cursor.addListener(update -> update.getUpdates().forEach(change -> collect(lists, change)));
            cursor.seek(Math.max(0, cursor.totalFrames() - 1));
        }
        return lists.values().stream().flatMap(List::stream)
            .sorted(Comparator.comparingLong(Marker::frame)).toList();
    }

    public synchronized @NotNull List<Marker> passed() {
        return passed;
    }

    public void addListener(@NotNull Consumer<Marker> listener) {
        listeners.add(listener);
    }

    public void removeListener(@NotNull Consumer<Marker> listener) {
        listeners.remove(listener);
    }

    public synchronized void update(@NotNull List<Marker> markers) {
        passed = List.copyOf(markers);
    }

    public void reached(@NotNull Marker marker) {
        listeners.forEach(listener -> listener.accept(marker));
    }

    private static void collect(Map<Long, List<Marker>> lists, EntityTrackUpdate change) {
        if (change.getTrack().equals(CraftReelProtocol.Tracks.MARKER_LIST)
            && change.getUpdate() instanceof TrackUpdate.Snapshot<?, ?> snapshot
            && snapshot.state() instanceof MarkerList list) {
            lists.put(change.getEntity().getEntityId(), list.markers());
        }
    }

}
