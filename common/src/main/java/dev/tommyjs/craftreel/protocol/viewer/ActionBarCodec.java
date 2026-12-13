package dev.tommyjs.craftreel.protocol.viewer;

import dev.tommyjs.craftreel.protocol.text.ComponentCodec;
import dev.tommyjs.reel.track.codec.Codec;
import io.netty.buffer.ByteBuf;
import org.jetbrains.annotations.NotNull;

public class ActionBarCodec implements Codec<ActionBar> {

    @Override
    public void encode(@NotNull ByteBuf buffer, @NotNull ActionBar value) {
        ComponentCodec.INSTANCE.encode(buffer, value.text());
    }

    @Override
    public @NotNull ActionBar decode(@NotNull ByteBuf buffer) {
        return new ActionBar(ComponentCodec.INSTANCE.decode(buffer));
    }

}
