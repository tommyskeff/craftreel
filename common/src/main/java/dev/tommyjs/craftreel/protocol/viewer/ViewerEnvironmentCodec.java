package dev.tommyjs.craftreel.protocol.viewer;

import dev.tommyjs.reel.track.codec.Codec;
import io.netty.buffer.ByteBuf;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.OptionalLong;

public class ViewerEnvironmentCodec implements Codec<ViewerEnvironment> {

    @Override
    public void encode(@NotNull ByteBuf buffer, @NotNull ViewerEnvironment value) {
        buffer.writeBoolean(value.time().isPresent());
        value.time().ifPresent(buffer::writeLong);
        buffer.writeBoolean(value.border().isPresent());
        value.border().ifPresent(border -> {
            buffer.writeDouble(border.centerX());
            buffer.writeDouble(border.centerZ());
            buffer.writeDouble(border.size());
        });
    }

    @Override
    public @NotNull ViewerEnvironment decode(@NotNull ByteBuf buffer) {
        OptionalLong time = buffer.readBoolean() ? OptionalLong.of(buffer.readLong()) : OptionalLong.empty();
        Optional<ViewerBorder> border = buffer.readBoolean()
            ? Optional.of(new ViewerBorder(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()))
            : Optional.empty();
        return new ViewerEnvironment(time, border);
    }

}
