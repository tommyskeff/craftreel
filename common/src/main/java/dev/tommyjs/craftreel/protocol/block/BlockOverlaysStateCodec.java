package dev.tommyjs.craftreel.protocol.block;

import dev.tommyjs.craftreel.util.ByteBufUtil;
import dev.tommyjs.reel.track.codec.Codec;
import io.netty.buffer.ByteBuf;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

public class BlockOverlaysStateCodec implements Codec<BlockOverlays> {

    @Override
    public void encode(@NotNull ByteBuf buffer, @NotNull BlockOverlays value) {
        ByteBufUtil.writeVarInt(buffer, value.blocks().size());
        value.blocks().forEach((position, state) -> {
            buffer.writeLong(position);
            ByteBufUtil.writeVarInt(buffer, state);
        });
    }

    @Override
    public @NotNull BlockOverlays decode(@NotNull ByteBuf buffer) {
        int count = ByteBufUtil.readVarInt(buffer);
        Map<Long, Integer> blocks = new HashMap<>(count);
        for (int index = 0; index < count; index++) {
            blocks.put(buffer.readLong(), ByteBufUtil.readVarInt(buffer));
        }
        return new BlockOverlays(blocks);
    }

}
