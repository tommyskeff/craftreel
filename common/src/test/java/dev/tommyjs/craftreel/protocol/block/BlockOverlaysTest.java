package dev.tommyjs.craftreel.protocol.block;

import dev.tommyjs.reel.track.codec.Codec;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BlockOverlaysTest {

    @Test
    void positionsPackAndUnpack() {
        int[][] positions = {{0, 0, 0}, {-1, -64, -1}, {12345, 319, -54321}, {-30000000, 2047, 30000000 - 1}};
        for (int[] position : positions) {
            long packed = BlockOverlays.pack(position[0], position[1], position[2]);
            assertEquals(position[0], BlockOverlays.unpackX(packed));
            assertEquals(position[1], BlockOverlays.unpackY(packed));
            assertEquals(position[2], BlockOverlays.unpackZ(packed));
        }
    }

    @Test
    void changesApplyAndReverse() {
        long position = BlockOverlays.pack(1, 64, 2);
        BlockOverlayChange place = new BlockOverlayChange(position, OptionalInt.empty(), OptionalInt.of(42));
        BlockOverlaysModel model = new BlockOverlaysModel();

        BlockOverlays placed = model.applyDelta(BlockOverlays.EMPTY, place);

        assertEquals(Map.of(position, 42), placed.blocks());
        assertEquals(BlockOverlays.EMPTY, model.applyDelta(placed, model.reverse(place)));
    }

    @Test
    void overlaysSurviveEncoding() {
        BlockOverlays overlays = new BlockOverlays(Map.of(BlockOverlays.pack(1, 64, 2), 42,
            BlockOverlays.pack(-5, 10, 7), 9));
        assertEquals(overlays, roundTrip(new BlockOverlaysStateCodec(), overlays));
        BlockOverlayChange change = new BlockOverlayChange(BlockOverlays.pack(1, 64, 2), OptionalInt.of(1),
            OptionalInt.empty());
        assertEquals(change, roundTrip(new BlockOverlayChangeCodec(), change));
    }

    private static <T> T roundTrip(Codec<T> codec, T value) {
        ByteBuf buffer = Unpooled.buffer();
        try {
            codec.encode(buffer, value);
            T decoded = codec.decode(buffer);
            assertEquals(0, buffer.readableBytes());
            return decoded;
        } finally {
            buffer.release();
        }
    }

}
