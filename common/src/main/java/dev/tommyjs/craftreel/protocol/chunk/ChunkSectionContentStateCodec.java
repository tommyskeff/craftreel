package dev.tommyjs.craftreel.protocol.chunk;

import dev.tommyjs.craftreel.util.ByteBufUtil;
import dev.tommyjs.reel.track.codec.Codec;
import io.netty.buffer.ByteBuf;
import org.jetbrains.annotations.NotNull;

public class ChunkSectionContentStateCodec implements Codec<ChunkSectionContent> {

    @Override
    public void encode(@NotNull ByteBuf buffer, @NotNull ChunkSectionContent state) {
        for (int value : state.states()) {
            ByteBufUtil.writeVarInt(buffer, value);
        }
    }

    @Override
    public @NotNull ChunkSectionContent decode(@NotNull ByteBuf buffer) {
        int[] states = new int[ChunkSectionContent.SECTION_SIZE];
        for (int i = 0; i < states.length; i++) {
            states[i] = ByteBufUtil.readVarInt(buffer);
        }
        return new ChunkSectionContent(states);
    }

}
