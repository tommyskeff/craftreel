package dev.tommyjs.craftreel.protocol.block;

import dev.tommyjs.craftreel.util.Identifier;
import dev.tommyjs.reel.track.codec.Codec;
import io.netty.buffer.ByteBuf;
import org.jetbrains.annotations.NotNull;

public class BlockOverlayMetaCodec implements Codec<BlockOverlayMeta> {

    @Override
    public void encode(@NotNull ByteBuf buffer, @NotNull BlockOverlayMeta value) {
        Identifier.CODEC.encode(buffer, value.id());
    }

    @Override
    public @NotNull BlockOverlayMeta decode(@NotNull ByteBuf buffer) {
        return new BlockOverlayMeta(Identifier.CODEC.decode(buffer));
    }

}
