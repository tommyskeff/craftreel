package dev.tommyjs.craftreel.protocol.viewer;

import dev.tommyjs.reel.track.codec.Codec;
import dev.tommyjs.reel.track.codec.StringCodec;
import io.netty.buffer.ByteBuf;
import org.jetbrains.annotations.NotNull;

public class ViewerSoundCodec implements Codec<ViewerSound> {

    @Override
    public void encode(@NotNull ByteBuf buffer, @NotNull ViewerSound value) {
        StringCodec.INSTANCE.encode(buffer, value.sound());
        buffer.writeFloat(value.volume());
        buffer.writeFloat(value.pitch());
    }

    @Override
    public @NotNull ViewerSound decode(@NotNull ByteBuf buffer) {
        return new ViewerSound(StringCodec.INSTANCE.decode(buffer), buffer.readFloat(), buffer.readFloat());
    }

}
