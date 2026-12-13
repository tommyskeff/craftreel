package dev.tommyjs.craftreel.protocol.viewer;

import dev.tommyjs.craftreel.protocol.text.ComponentCodec;
import dev.tommyjs.reel.track.codec.Codec;
import io.netty.buffer.ByteBuf;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

public class BossBarStateCodec implements Codec<BossBarState> {

    @Override
    public void encode(@NotNull ByteBuf buffer, @NotNull BossBarState value) {
        buffer.writeBoolean(value.shown());
        ComponentCodec.INSTANCE.encode(buffer, value.text());
        buffer.writeFloat(value.progress());
        buffer.writeByte(value.colour().ordinal());
    }

    @Override
    public @NotNull BossBarState decode(@NotNull ByteBuf buffer) {
        boolean shown = buffer.readBoolean();
        Component text = ComponentCodec.INSTANCE.decode(buffer);
        float progress = buffer.readFloat();
        return new BossBarState(shown, text, progress, BossBar.Color.values()[buffer.readUnsignedByte()]);
    }

}
