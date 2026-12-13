package dev.tommyjs.craftreel.protocol.entity;

import dev.tommyjs.reel.track.codec.Codec;
import io.netty.buffer.ByteBuf;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public class EntityOverrideTargetCodec implements Codec<EntityOverrideTarget> {

    @Override
    public void encode(@NotNull ByteBuf buffer, @NotNull EntityOverrideTarget value) {
        buffer.writeLong(value.recordedId().getMostSignificantBits());
        buffer.writeLong(value.recordedId().getLeastSignificantBits());
    }

    @Override
    public @NotNull EntityOverrideTarget decode(@NotNull ByteBuf buffer) {
        return new EntityOverrideTarget(new UUID(buffer.readLong(), buffer.readLong()));
    }

}
