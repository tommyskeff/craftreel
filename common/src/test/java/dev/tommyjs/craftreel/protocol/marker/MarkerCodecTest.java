package dev.tommyjs.craftreel.protocol.marker;

import dev.tommyjs.reel.track.codec.Codec;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MarkerCodecTest {

    private final Marker withData = new Marker(40, "round_start", Optional.of("{\"round\":2}"));
    private final Marker withoutData = new Marker(120, "bed_broken", Optional.empty());

    @Test
    void markersSurviveEncoding() {
        assertEquals(withData, roundTrip(new MarkerCodec(), withData));
        assertEquals(withoutData, roundTrip(new MarkerCodec(), withoutData));
    }

    @Test
    void markerListsSurviveEncoding() {
        MarkerList list = new MarkerList(List.of(withData, withoutData));
        assertEquals(list, roundTrip(new MarkerListCodec(), list));
        assertEquals(MarkerList.EMPTY, roundTrip(new MarkerListCodec(), MarkerList.EMPTY));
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
