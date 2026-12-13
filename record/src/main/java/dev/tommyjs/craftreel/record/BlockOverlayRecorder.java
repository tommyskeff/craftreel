package dev.tommyjs.craftreel.record;

import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.block.BlockOverlayChange;
import dev.tommyjs.craftreel.protocol.block.BlockOverlayMeta;
import dev.tommyjs.craftreel.protocol.block.BlockOverlays;
import dev.tommyjs.craftreel.util.Identifier;
import dev.tommyjs.reel.recorder.EntityRecorder;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;

public final class BlockOverlayRecorder {

    private final EntityRecorder recorder;
    private final Map<Long, Integer> blocks = new HashMap<>();

    private BlockOverlayRecorder(EntityRecorder recorder) {
        this.recorder = recorder;
    }

    public static @NotNull BlockOverlayRecorder attach(@NotNull MinecraftRecording recording, @NotNull Identifier world) {
        EntityRecorder recorder = recording.getRecorder().createEntity(CraftReelProtocol.Entities.BLOCK_OVERLAY);
        recorder.recordState(CraftReelProtocol.Tracks.BLOCK_OVERLAY_META, new BlockOverlayMeta(world));
        recorder.recordState(CraftReelProtocol.Tracks.BLOCK_OVERLAYS, BlockOverlays.EMPTY);
        return new BlockOverlayRecorder(recorder);
    }

    public void setBlock(int x, int y, int z, int blockState) {
        change(BlockOverlays.pack(x, y, z), OptionalInt.of(blockState));
    }

    public void removeBlock(int x, int y, int z) {
        change(BlockOverlays.pack(x, y, z), OptionalInt.empty());
    }

    public int size() {
        return blocks.size();
    }

    public void stop() {
        recorder.close();
    }

    private void change(long position, OptionalInt next) {
        Integer replaced = next.isPresent() ? blocks.put(position, next.getAsInt()) : blocks.remove(position);
        OptionalInt previous = replaced == null ? OptionalInt.empty() : OptionalInt.of(replaced);
        if (!previous.equals(next)) {
            recorder.recordDelta(CraftReelProtocol.Tracks.BLOCK_OVERLAYS, new BlockOverlayChange(position, previous, next));
        }
    }

}
