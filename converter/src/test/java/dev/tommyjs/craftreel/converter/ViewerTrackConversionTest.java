package dev.tommyjs.craftreel.converter;

import dev.tommyjs.arcade.mcv.mappings.ConversionReport;
import dev.tommyjs.arcade.mcv.mappings.registry.BlockStateRegistry;
import dev.tommyjs.craftreel.converter.data.PacketEventsRuntime;
import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.block.BlockOverlayChange;
import dev.tommyjs.craftreel.protocol.block.BlockOverlayMeta;
import dev.tommyjs.craftreel.protocol.block.BlockOverlays;
import dev.tommyjs.craftreel.protocol.viewer.ViewerSound;
import dev.tommyjs.reel.recorder.EntityRecorder;
import dev.tommyjs.reel.recorder.ReelRecorder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ViewerTrackConversionTest {

    private static final long POSITION = BlockOverlays.pack(1, 64, 2);

    @TempDir
    Path directory;

    @Test
    void convertsBlockOverlaysAndViewerSounds() throws IOException {
        Path legacy = directory.resolve("legacy.reel");
        Path converted = directory.resolve("modern.reel");
        write(legacy);

        new ReelConverter(MinecraftVersion.V26_3, new ConversionReport()).convert(legacy, converted);

        BlockStateRegistry registry = BlockStateRegistry.instance();
        int stone = registry.defaultState("minecraft:stone");
        int planks = registry.defaultState("minecraft:oak_planks");
        ReelDump got = ReelDump.read(converted);
        assertEquals(new BlockOverlays(Map.of(POSITION, stone)),
            got.state(CraftReelProtocol.Entities.BLOCK_OVERLAY, CraftReelProtocol.Tracks.BLOCK_OVERLAYS));
        assertEquals(List.of(new BlockOverlayChange(POSITION, OptionalInt.of(stone), OptionalInt.of(planks))),
            values(got.changes(CraftReelProtocol.Entities.BLOCK_OVERLAY, CraftReelProtocol.Tracks.BLOCK_OVERLAYS)));
        assertEquals(List.of(new ViewerSound(TestReels.MODERN_SOUND, 1, 1)),
            values(got.changes(CraftReelProtocol.Entities.VIEWER, CraftReelProtocol.Tracks.VIEWER_SOUND)));
    }

    private static void write(Path file) throws IOException {
        PacketEventsRuntime.start();
        try (ReelRecorder recorder = ReelRecorder.builder()
            .setTrackRegistry(ReelRegistries.DEFAULT.current())
            .setWriter(writer -> writer.setFile(file))
            .build()) {
            recorder.createEntity(CraftReelProtocol.Entities.RECORDING)
                .recordState(CraftReelProtocol.Tracks.RECORDING_META, MinecraftVersion.V1_8.recordingMeta());
            EntityRecorder overlay = recorder.createEntity(CraftReelProtocol.Entities.BLOCK_OVERLAY);
            overlay.recordState(CraftReelProtocol.Tracks.BLOCK_OVERLAY_META, new BlockOverlayMeta(TestReels.WORLD_ID));
            overlay.recordState(CraftReelProtocol.Tracks.BLOCK_OVERLAYS,
                new BlockOverlays(Map.of(POSITION, TestReels.LEGACY_STONE)));
            EntityRecorder viewer = recorder.createEntity(CraftReelProtocol.Entities.VIEWER);
            recorder.advanceFrame();
            overlay.recordDelta(CraftReelProtocol.Tracks.BLOCK_OVERLAYS, new BlockOverlayChange(POSITION,
                OptionalInt.of(TestReels.LEGACY_STONE), OptionalInt.of(TestReels.LEGACY_PLANKS)));
            viewer.recordEvent(CraftReelProtocol.Tracks.VIEWER_SOUND, new ViewerSound(TestReels.LEGACY_SOUND, 1, 1));
            recorder.advanceFrame();
            recorder.advanceFrame();
        }
    }

    private static <D> List<D> values(List<ReelDump.Timed<D>> changes) {
        return changes.stream().map(ReelDump.Timed::value).toList();
    }

}
