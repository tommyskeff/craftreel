package dev.tommyjs.craftreel.converter.legacy;

import dev.tommyjs.craftreel.protocol.entity.EntityEquipmentDelta;
import dev.tommyjs.reel.track.codec.Codec;
import io.netty.buffer.ByteBuf;
import org.jetbrains.annotations.NotNull;

public class LegacyEntityEquipmentDeltaCodec implements Codec<EntityEquipmentDelta> {

    @Override
    public void encode(@NotNull ByteBuf buffer, @NotNull EntityEquipmentDelta delta) {
        buffer.writeInt(delta.slot());
        LegacyItemStackCodec.INSTANCE.encode(buffer, delta.before());
        LegacyItemStackCodec.INSTANCE.encode(buffer, delta.after());
    }

    @Override
    public @NotNull EntityEquipmentDelta decode(@NotNull ByteBuf buffer) {
        return new EntityEquipmentDelta(buffer.readInt(), LegacyItemStackCodec.INSTANCE.decode(buffer),
            LegacyItemStackCodec.INSTANCE.decode(buffer));
    }

}
