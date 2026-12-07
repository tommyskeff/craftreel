package dev.tommyjs.craftreel.converter.legacy;

import dev.tommyjs.craftreel.protocol.block.BlockState;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionContentDelta;
import dev.tommyjs.reel.track.codec.Codec;
import io.netty.buffer.ByteBuf;
import org.jetbrains.annotations.NotNull;

public class LegacyChunkSectionContentDeltaCodec implements Codec<ChunkSectionContentDelta> {

    private static final int SINGLE = 0;
    private static final int MULTIPLE = 1;

    @Override
    public void encode(@NotNull ByteBuf buffer, @NotNull ChunkSectionContentDelta delta) {
        if (delta instanceof ChunkSectionContentDelta.BlockDelta block) {
            buffer.writeByte(SINGLE);
            encodeBlock(buffer, block);
        } else if (delta instanceof ChunkSectionContentDelta.MultiBlockDelta multiple) {
            buffer.writeByte(MULTIPLE);
            buffer.writeInt(multiple.blocks().length);
            for (ChunkSectionContentDelta.BlockDelta block : multiple.blocks()) {
                encodeBlock(buffer, block);
            }
        } else {
            throw new IllegalStateException("Unknown delta: " + delta);
        }
    }

    @Override
    public @NotNull ChunkSectionContentDelta decode(@NotNull ByteBuf buffer) {
        int type = buffer.readByte();
        return switch (type) {
            case SINGLE -> decodeBlock(buffer);
            case MULTIPLE -> {
                ChunkSectionContentDelta.BlockDelta[] blocks = new ChunkSectionContentDelta.BlockDelta[buffer.readInt()];
                for (int i = 0; i < blocks.length; i++) {
                    blocks[i] = decodeBlock(buffer);
                }
                yield new ChunkSectionContentDelta.MultiBlockDelta(blocks);
            }
            default -> throw new IllegalStateException("Unknown delta type: " + type);
        };
    }

    private static void encodeBlock(ByteBuf buffer, ChunkSectionContentDelta.BlockDelta block) {
        buffer.writeInt(block.x());
        buffer.writeInt(block.y());
        buffer.writeInt(block.z());
        buffer.writeShort(BlockState.legacyId(block.before()));
        buffer.writeByte(BlockState.legacyData(block.before()));
        buffer.writeShort(BlockState.legacyId(block.after()));
        buffer.writeByte(BlockState.legacyData(block.after()));
    }

    private static ChunkSectionContentDelta.BlockDelta decodeBlock(ByteBuf buffer) {
        return new ChunkSectionContentDelta.BlockDelta(buffer.readInt(), buffer.readInt(), buffer.readInt(),
            BlockState.legacy(buffer.readShort(), buffer.readByte()), BlockState.legacy(buffer.readShort(), buffer.readByte()));
    }

}
