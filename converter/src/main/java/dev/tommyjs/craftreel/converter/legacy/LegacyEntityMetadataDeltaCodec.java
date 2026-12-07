package dev.tommyjs.craftreel.converter.legacy;

import dev.tommyjs.craftreel.protocol.entity.EntityMetadataDelta;
import dev.tommyjs.reel.track.codec.Codec;
import io.netty.buffer.ByteBuf;
import org.jetbrains.annotations.NotNull;

public class LegacyEntityMetadataDeltaCodec implements Codec<EntityMetadataDelta> {

    @Override
    public void encode(@NotNull ByteBuf buffer, @NotNull EntityMetadataDelta delta) {
        buffer.writeInt(delta.index());
        LegacyMetadataValue.write(buffer, delta.before());
        LegacyMetadataValue.write(buffer, delta.after());
    }

    @Override
    public @NotNull EntityMetadataDelta decode(@NotNull ByteBuf buffer) {
        int index = buffer.readInt();
        return new EntityMetadataDelta(index, LegacyMetadataValue.read(buffer, index),
            LegacyMetadataValue.read(buffer, index));
    }

}
