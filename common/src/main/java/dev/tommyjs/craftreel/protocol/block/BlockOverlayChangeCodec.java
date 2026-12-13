package dev.tommyjs.craftreel.protocol.block;

import dev.tommyjs.craftreel.util.ByteBufUtil;
import dev.tommyjs.reel.track.codec.Codec;
import io.netty.buffer.ByteBuf;
import org.jetbrains.annotations.NotNull;

import java.util.OptionalInt;

public class BlockOverlayChangeCodec implements Codec<BlockOverlayChange> {

    @Override
    public void encode(@NotNull ByteBuf buffer, @NotNull BlockOverlayChange value) {
        buffer.writeLong(value.position());
        write(buffer, value.previous());
        write(buffer, value.next());
    }

    @Override
    public @NotNull BlockOverlayChange decode(@NotNull ByteBuf buffer) {
        long position = buffer.readLong();
        OptionalInt previous = read(buffer);
        return new BlockOverlayChange(position, previous, read(buffer));
    }

    private static void write(ByteBuf buffer, OptionalInt state) {
        buffer.writeBoolean(state.isPresent());
        if (state.isPresent()) {
            ByteBufUtil.writeVarInt(buffer, state.getAsInt());
        }
    }

    private static OptionalInt read(ByteBuf buffer) {
        return buffer.readBoolean() ? OptionalInt.of(ByteBufUtil.readVarInt(buffer)) : OptionalInt.empty();
    }

}
