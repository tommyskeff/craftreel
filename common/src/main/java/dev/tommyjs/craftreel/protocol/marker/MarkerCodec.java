package dev.tommyjs.craftreel.protocol.marker;

import dev.tommyjs.reel.track.codec.Codec;
import dev.tommyjs.reel.track.codec.StringCodec;
import io.netty.buffer.ByteBuf;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public class MarkerCodec implements Codec<Marker> {

    @Override
    public void encode(@NotNull ByteBuf buffer, @NotNull Marker value) {
        write(buffer, value);
    }

    @Override
    public @NotNull Marker decode(@NotNull ByteBuf buffer) {
        return read(buffer);
    }

    static void write(ByteBuf buffer, Marker marker) {
        buffer.writeLong(marker.frame());
        StringCodec.INSTANCE.encode(buffer, marker.name());
        buffer.writeBoolean(marker.data().isPresent());
        marker.data().ifPresent(data -> StringCodec.INSTANCE.encode(buffer, data));
    }

    static Marker read(ByteBuf buffer) {
        long frame = buffer.readLong();
        String name = StringCodec.INSTANCE.decode(buffer);
        Optional<String> data = buffer.readBoolean()
            ? Optional.of(StringCodec.INSTANCE.decode(buffer)) : Optional.empty();
        return new Marker(frame, name, data);
    }

}
