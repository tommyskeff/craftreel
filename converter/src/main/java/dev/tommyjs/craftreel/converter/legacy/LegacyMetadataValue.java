package dev.tommyjs.craftreel.converter.legacy;

import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes;
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import dev.tommyjs.craftreel.converter.data.PacketData;
import dev.tommyjs.craftreel.protocol.entity.EntityMetadataValue;
import dev.tommyjs.reel.track.codec.StringCodec;
import io.netty.buffer.ByteBuf;
import org.jetbrains.annotations.NotNull;

public final class LegacyMetadataValue {

    private static final int BYTE = 0;
    private static final int SHORT = 1;
    private static final int INT = 2;
    private static final int FLOAT = 3;
    private static final int STRING = 4;
    private static final int BOOLEAN = 5;
    private static final int ITEMSTACK = 6;

    private LegacyMetadataValue() {
    }

    public static @NotNull EntityMetadataValue read(@NotNull ByteBuf in, int index) {
        int type = in.readByte();
        EntityData<?> data = switch (type) {
            case BYTE -> new EntityData<>(index, EntityDataTypes.BYTE, in.readByte());
            case SHORT -> new EntityData<>(index, EntityDataTypes.SHORT, in.readShort());
            case INT -> new EntityData<>(index, EntityDataTypes.INT, in.readInt());
            case FLOAT -> new EntityData<>(index, EntityDataTypes.FLOAT, in.readFloat());
            case STRING -> new EntityData<>(index, EntityDataTypes.STRING, StringCodec.INSTANCE.decode(in));
            case BOOLEAN -> new EntityData<>(index, EntityDataTypes.BYTE, (byte) (in.readBoolean() ? 1 : 0));
            case ITEMSTACK -> new EntityData<>(index, EntityDataTypes.ITEMSTACK, LegacyItem.read(in).toPacketEvents());
            default -> throw new IllegalStateException("Unknown 0.9 metadata type " + type);
        };
        return EntityMetadataValue.of(PacketData.encodeEntry(ServerVersion.V_1_8_8, data));
    }

    public static void write(@NotNull ByteBuf out, @NotNull EntityMetadataValue value) {
        Object data = PacketData.decodeEntry(ServerVersion.V_1_8_8, value.entry()).getValue();
        if (data instanceof Byte b) {
            out.writeByte(BYTE).writeByte(b);
        } else if (data instanceof Short s) {
            out.writeByte(SHORT).writeShort(s);
        } else if (data instanceof Integer i) {
            out.writeByte(INT).writeInt(i);
        } else if (data instanceof Float f) {
            out.writeByte(FLOAT).writeFloat(f);
        } else if (data instanceof String string) {
            out.writeByte(STRING);
            StringCodec.INSTANCE.encode(out, string);
        } else if (data instanceof ItemStack item) {
            out.writeByte(ITEMSTACK);
            LegacyItem.of(item).write(out);
        } else {
            throw new IllegalArgumentException("0.9 reels cannot hold the metadata value " + data);
        }
    }

}
