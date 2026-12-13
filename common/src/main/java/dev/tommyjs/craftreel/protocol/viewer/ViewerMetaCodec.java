package dev.tommyjs.craftreel.protocol.viewer;

import dev.tommyjs.craftreel.util.Identifier;
import dev.tommyjs.reel.track.codec.Codec;
import io.netty.buffer.ByteBuf;
import org.jetbrains.annotations.NotNull;

public class ViewerMetaCodec implements Codec<ViewerMeta> {

    @Override
    public void encode(@NotNull ByteBuf buffer, @NotNull ViewerMeta value) {
        Identifier.CODEC.encode(buffer, value.id());
    }

    @Override
    public @NotNull ViewerMeta decode(@NotNull ByteBuf buffer) {
        return new ViewerMeta(Identifier.CODEC.decode(buffer));
    }

}
