package dev.tommyjs.craftreel.converter.legacy;

import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionContent;
import dev.tommyjs.reel.track.codec.Codec;
import io.netty.buffer.ByteBuf;
import org.jetbrains.annotations.NotNull;

public class LegacyChunkSectionContentCodec implements Codec<ChunkSectionContent> {

    @Override
    public void encode(@NotNull ByteBuf buffer, @NotNull ChunkSectionContent state) {
        for (int value : state.states()) {
            buffer.writeChar(value);
        }
    }

    @Override
    public @NotNull ChunkSectionContent decode(@NotNull ByteBuf buffer) {
        int[] states = new int[ChunkSectionContent.SECTION_SIZE];
        for (int i = 0; i < states.length; i++) {
            states[i] = buffer.readChar();
        }
        return new ChunkSectionContent(states);
    }

}
