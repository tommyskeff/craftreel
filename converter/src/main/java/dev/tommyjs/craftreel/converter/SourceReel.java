package dev.tommyjs.craftreel.converter;

import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.recording.RecordingMeta;
import dev.tommyjs.reel.replay.ReplayCursor;
import dev.tommyjs.reel.replay.update.EntityUpdate;
import dev.tommyjs.reel.replay.update.TrackUpdate;
import dev.tommyjs.reel.storage.model.SegmentEntry;
import dev.tommyjs.reel.storage.model.TrackDefinition;
import dev.tommyjs.reel.storage.model.TrackDirectory;
import dev.tommyjs.reel.storage.reader.ReelReader;
import dev.tommyjs.reel.storage.reader.ReelReaderBuilder;
import dev.tommyjs.reel.storage.writer.LayerStrategy;
import dev.tommyjs.reel.track.TrackRegistry;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

public record SourceReel(@NotNull Path path, @NotNull ReelRegistries registries, boolean legacy,
                         @NotNull RecordingMeta meta,
                         @NotNull MinecraftVersion version, long totalFrames, long segmentLength,
                         @NotNull LayerStrategy layers, @NotNull List<String> unknownTracks) {

    private static final long DEFAULT_SEGMENT_LENGTH = 1200;

    public static @NotNull SourceReel open(@NotNull Path path) throws IOException {
        return open(path, ReelRegistries.DEFAULT);
    }

    public static @NotNull SourceReel open(@NotNull Path path, @NotNull ReelRegistries registries) throws IOException {
        boolean legacy;
        long totalFrames;
        long segmentLength;
        LayerStrategy layers;
        List<String> trackIds = new ArrayList<>();
        try (ReelReader reader = new ReelReaderBuilder(path).build()) {
            legacy = reader.readTypeDirectory().get(CraftReelProtocol.Entities.RECORDING.identifier()) == null;
            totalFrames = reader.getTotalFrames();
            List<SegmentEntry> segments = reader.readSegmentDirectory().segments();
            segmentLength = segments.isEmpty() ? DEFAULT_SEGMENT_LENGTH
                : Math.max(1, segments.getFirst().endFrame() - segments.getFirst().startFrame());
            TrackDirectory tracks = reader.readTrackDirectory();
            layers = new LayerStrategy(tracks.layerStrides());
            for (TrackDefinition track : tracks.trackTypes()) {
                trackIds.add(track.identifier());
            }
        }
        RecordingMeta meta = legacy ? MinecraftVersion.V1_8.recordingMeta() : readMeta(path, totalFrames, registries);
        MinecraftVersion version = MinecraftVersion.byProtocol(meta.protocolVersion());
        if (version == null) {
            throw new IOException(path + " was recorded on Minecraft " + meta.minecraftVersion() + " (protocol "
                + meta.protocolVersion() + "); the converter reads 1.8 and 26.3");
        }
        TrackRegistry registry = legacy ? registries.legacy() : registries.current();
        List<String> unknownTracks = trackIds.stream().filter(track -> registry.get(track) == null).sorted().toList();
        return new SourceReel(path, registries, legacy, meta, version, totalFrames, segmentLength, layers,
            unknownTracks);
    }

    public @NotNull TrackRegistry registry() {
        return legacy ? registries.legacy() : registries.current();
    }

    public @NotNull ReplayCursor cursor() {
        return ReplayCursor.fromFile(path, registry());
    }

    public @NotNull String formatName() {
        return legacy ? "CraftReel 0.9" : "current";
    }

    public boolean needsConversion(@NotNull MinecraftVersion target) {
        return legacy || version != target;
    }

    private static RecordingMeta readMeta(Path path, long totalFrames, ReelRegistries registries) throws IOException {
        if (totalFrames <= 0) {
            throw new IOException(path + " has no frames");
        }
        AtomicReference<RecordingMeta> meta = new AtomicReference<>();
        try (ReplayCursor cursor = ReplayCursor.fromFile(path, registries.current())) {
            cursor.addListener(update -> {
                for (EntityUpdate entity : update.getEntities()) {
                    for (TrackUpdate<RecordingMeta, Void> step : entity.getUpdatesFor(
                        CraftReelProtocol.Tracks.RECORDING_META)) {
                        if (step instanceof TrackUpdate.Snapshot<RecordingMeta, Void> snapshot) {
                            meta.set(snapshot.state());
                        }
                    }
                }
            });
            cursor.seek(0);
        }
        if (meta.get() == null) {
            throw new IOException(path + " has a recording entity without recording metadata at frame 0");
        }
        return meta.get();
    }

}
