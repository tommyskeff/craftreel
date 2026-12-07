package dev.tommyjs.craftreel.converter;

import dev.tommyjs.arcade.mcv.mappings.ConversionReport;
import dev.tommyjs.craftreel.converter.data.DataConverter;
import dev.tommyjs.craftreel.converter.data.DowngradeConverter;
import dev.tommyjs.craftreel.converter.data.PacketEventsRuntime;
import dev.tommyjs.craftreel.converter.data.SameVersionConverter;
import dev.tommyjs.craftreel.converter.data.UpgradeConverter;
import dev.tommyjs.craftreel.converter.translate.ReelTranslator;
import dev.tommyjs.craftreel.converter.translate.TranslationContext;
import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.reel.recorder.ReelRecorder;
import dev.tommyjs.reel.replay.ReplayCursor;
import dev.tommyjs.reel.storage.ReelCompressor;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class ReelConverter {

    private static final int COMPRESSION_LEVEL = 9;

    private final MinecraftVersion target;
    private final ConversionReport report;

    public ReelConverter(@NotNull MinecraftVersion target, @NotNull ConversionReport report) {
        this.target = target;
        this.report = report;
    }

    public @NotNull SourceReel convert(@NotNull Path input, @NotNull Path output) throws IOException {
        PacketEventsRuntime.start();
        SourceReel source = SourceReel.open(input);
        Path parent = output.toAbsolutePath().getParent();
        Files.createDirectories(parent);
        Path temporary = output.resolveSibling(output.getFileName() + ".tmp");
        try {
            write(source, temporary);
            Files.move(temporary, output, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(temporary);
        }
        return source;
    }

    private void write(SourceReel source, Path output) throws IOException {
        reportUnknownTracks(source);
        ReelRecorder recorder = ReelRecorder.builder()
            .setTrackRegistry(ReelRegistries.current())
            .setSegmentLength(source.segmentLength())
            .setWriter(writer -> writer.setFile(output)
                .setLayerStrategy(source.layers())
                .setCompression(ReelCompressor.zstd(COMPRESSION_LEVEL)))
            .build();
        try (recorder; ReplayCursor cursor = source.cursor()) {
            recorder.createEntity(CraftReelProtocol.Entities.RECORDING)
                .recordState(CraftReelProtocol.Tracks.RECORDING_META, target.recordingMeta());
            ReelTranslator translator = new ReelTranslator(new TranslationContext(recorder,
                converter(source.version()), report, target, source.legacy()));
            cursor.addListener(translator);
            for (long frame = 0; frame < source.totalFrames(); frame++) {
                if (frame > 0) {
                    recorder.advanceFrame();
                }
                cursor.seek(frame);
                translator.checkFailure();
            }
        }
    }

    private void reportUnknownTracks(SourceReel source) {
        for (String track : source.unknownTracks()) {
            report.warn("dropped track " + track + " that the converter does not know");
        }
    }

    private DataConverter converter(MinecraftVersion source) {
        if (source == target) {
            return new SameVersionConverter();
        }
        return target == MinecraftVersion.V26_3 ? new UpgradeConverter(report) : new DowngradeConverter(report);
    }

}
