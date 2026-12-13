package dev.tommyjs.craftreel.protocol.marker;

import dev.tommyjs.craftreel.util.Identifier;
import dev.tommyjs.reel.track.codec.Codec;
import io.netty.buffer.ByteBuf;
import org.jetbrains.annotations.NotNull;

public class MarkersMetaCodec implements Codec<MarkersMeta> {

    @Override
    public void encode(@NotNull ByteBuf buffer, @NotNull MarkersMeta value) {
        Identifier.CODEC.encode(buffer, value.id());
    }

    @Override
    public @NotNull MarkersMeta decode(@NotNull ByteBuf buffer) {
        return new MarkersMeta(Identifier.CODEC.decode(buffer));
    }

}
