package dev.tommyjs.craftreel.protocol.title;

import dev.tommyjs.craftreel.protocol.text.ComponentCodec;
import dev.tommyjs.reel.track.codec.Codec;
import io.netty.buffer.ByteBuf;
import org.jetbrains.annotations.NotNull;

public class TitleUpdateCodec implements Codec<TitleUpdate> {

    private static final int TEXT = 0;
    private static final int SUBTITLE = 1;
    private static final int TIMES = 2;
    private static final int CLEAR = 3;

    @Override
    public void encode(@NotNull ByteBuf buffer, @NotNull TitleUpdate update) {
        if (update instanceof TitleUpdate.Text text) {
            buffer.writeByte(TEXT);
            ComponentCodec.INSTANCE.encode(buffer, text.title());
        } else if (update instanceof TitleUpdate.Subtitle subtitle) {
            buffer.writeByte(SUBTITLE);
            ComponentCodec.INSTANCE.encode(buffer, subtitle.subtitle());
        } else if (update instanceof TitleUpdate.Times times) {
            buffer.writeByte(TIMES);
            buffer.writeInt(times.fadeIn());
            buffer.writeInt(times.stay());
            buffer.writeInt(times.fadeOut());
        } else if (update instanceof TitleUpdate.Clear clear) {
            buffer.writeByte(CLEAR);
            buffer.writeBoolean(clear.reset());
        } else {
            throw new IllegalArgumentException("Unknown title update: " + update);
        }
    }

    @Override
    public @NotNull TitleUpdate decode(@NotNull ByteBuf buffer) {
        int type = buffer.readUnsignedByte();
        return switch (type) {
            case TEXT -> new TitleUpdate.Text(ComponentCodec.INSTANCE.decode(buffer));
            case SUBTITLE -> new TitleUpdate.Subtitle(ComponentCodec.INSTANCE.decode(buffer));
            case TIMES -> new TitleUpdate.Times(buffer.readInt(), buffer.readInt(), buffer.readInt());
            case CLEAR -> new TitleUpdate.Clear(buffer.readBoolean());
            default -> throw new IllegalStateException("Unknown title update type: " + type);
        };
    }

}
