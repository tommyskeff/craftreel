package dev.tommyjs.craftreel.converter.data;

import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.nbt.NBT;
import com.github.retrooper.packetevents.protocol.nbt.NBTCompound;
import com.github.retrooper.packetevents.protocol.nbt.NBTLimiter;
import com.github.retrooper.packetevents.protocol.nbt.serializer.DefaultNBTSerializer;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import dev.tommyjs.arcade.mcv.mappings.nbt.NbtCompound;
import dev.tommyjs.arcade.mcv.mappings.nbt.NbtReader;
import dev.tommyjs.arcade.mcv.mappings.nbt.NbtWriter;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.jetbrains.annotations.NotNull;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

public final class PacketData {

    private static final int LEGACY_TERMINATOR = 0x7F;
    private static final int TERMINATOR = 0xFF;

    private PacketData() {
    }

    public static byte @NotNull [] encodeEntry(@NotNull ServerVersion version, @NotNull EntityData<?> data) {
        ByteBuf buffer = Unpooled.buffer();
        try {
            PacketWrapper<?> wrapper = PacketWrapper.createUniversalPacketWrapper(buffer, version);
            wrapper.writeEntityMetadata(List.of(data));
            byte[] bytes = new byte[buffer.readableBytes() - 1];
            buffer.readBytes(bytes);
            return bytes;
        } finally {
            buffer.release();
        }
    }

    public static @NotNull EntityData<?> decodeEntry(@NotNull ServerVersion version, byte @NotNull [] entry) {
        ByteBuf buffer = Unpooled.buffer(entry.length + 1);
        try {
            buffer.writeBytes(entry);
            buffer.writeByte(version.isOlderThan(ServerVersion.V_1_9) ? LEGACY_TERMINATOR : TERMINATOR);
            PacketWrapper<?> wrapper = PacketWrapper.createUniversalPacketWrapper(buffer, version);
            List<EntityData<?>> data = wrapper.readEntityMetadata();
            if (data.size() != 1) {
                throw new IllegalArgumentException("a metadata entry holds " + data.size() + " values, expected 1");
            }
            return data.getFirst();
        } finally {
            buffer.release();
        }
    }

    public static @NotNull NbtCompound toMcv(@NotNull NBTCompound compound) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            DefaultNBTSerializer.INSTANCE.serializeTag(out, compound, true);
            return NbtReader.read(bytes.toByteArray());
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    public static @NotNull NBTCompound toPacketEvents(@NotNull NbtCompound compound) {
        return readCompound(NbtWriter.write(compound));
    }

    public static @NotNull NBTCompound readCompound(byte @NotNull [] bytes) {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes))) {
            NBT nbt = DefaultNBTSerializer.INSTANCE.deserializeTag(NBTLimiter.noop(), in, true);
            if (!(nbt instanceof NBTCompound compound)) {
                throw new IllegalArgumentException("the NBT root is not a compound");
            }
            return compound;
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    public static @NotNull NbtCompound readMcv(byte @NotNull [] bytes) {
        try {
            return NbtReader.read(bytes);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

}
