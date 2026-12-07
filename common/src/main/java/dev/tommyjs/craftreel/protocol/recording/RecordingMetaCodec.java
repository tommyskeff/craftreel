package dev.tommyjs.craftreel.protocol.recording;

import dev.tommyjs.craftreel.util.ByteBufUtil;
import dev.tommyjs.reel.track.codec.Codec;
import dev.tommyjs.reel.track.codec.StringCodec;
import io.netty.buffer.ByteBuf;
import org.jetbrains.annotations.NotNull;

public class RecordingMetaCodec implements Codec<RecordingMeta> {

    @Override
    public void encode(@NotNull ByteBuf buffer, @NotNull RecordingMeta meta) {
        ByteBufUtil.writeVarInt(buffer, meta.protocolVersion());
        StringCodec.INSTANCE.encode(buffer, meta.minecraftVersion());
    }

    @Override
    public @NotNull RecordingMeta decode(@NotNull ByteBuf buffer) {
        return new RecordingMeta(ByteBufUtil.readVarInt(buffer), StringCodec.INSTANCE.decode(buffer));
    }

}
