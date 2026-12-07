package dev.tommyjs.craftreel.util;

import io.netty.buffer.ByteBuf;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class ByteBufUtil {

    private ByteBufUtil() {
    }

    public static void writeVarInt(@NotNull ByteBuf buffer, int value) {
        while ((value & ~0x7F) != 0) {
            buffer.writeByte((value & 0x7F) | 0x80);
            value >>>= 7;
        }
        buffer.writeByte(value);
    }

    public static int readVarInt(@NotNull ByteBuf buffer) {
        int value = 0;
        for (int shift = 0; shift < 35; shift += 7) {
            byte current = buffer.readByte();
            value |= (current & 0x7F) << shift;
            if ((current & 0x80) == 0) {
                return value;
            }
        }
        throw new IllegalStateException("VarInt is longer than 5 bytes");
    }

    public static void writeBytes(@NotNull ByteBuf buffer, byte @NotNull [] bytes) {
        writeVarInt(buffer, bytes.length);
        buffer.writeBytes(bytes);
    }

    public static byte @NotNull [] readBytes(@NotNull ByteBuf buffer) {
        byte[] bytes = new byte[readVarInt(buffer)];
        buffer.readBytes(bytes);
        return bytes;
    }

    public static void writeNullableBytes(@NotNull ByteBuf buffer, byte @Nullable [] bytes) {
        buffer.writeBoolean(bytes != null);
        if (bytes != null) {
            writeBytes(buffer, bytes);
        }
    }

    public static byte @Nullable [] readNullableBytes(@NotNull ByteBuf buffer) {
        return buffer.readBoolean() ? readBytes(buffer) : null;
    }

}
