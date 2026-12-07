package dev.tommyjs.craftreel.converter.legacy;

import com.github.retrooper.packetevents.protocol.item.type.ItemType;
import com.github.retrooper.packetevents.protocol.item.type.ItemTypes;
import com.github.retrooper.packetevents.protocol.nbt.NBT;
import com.github.retrooper.packetevents.protocol.nbt.NBTCompound;
import com.github.retrooper.packetevents.protocol.nbt.NBTLimiter;
import com.github.retrooper.packetevents.protocol.nbt.serializer.DefaultNBTSerializer;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import dev.tommyjs.arcade.mcv.mappings.nbt.NbtCompound;
import dev.tommyjs.arcade.mcv.mappings.nbt.NbtNumber;
import dev.tommyjs.arcade.mcv.mappings.nbt.NbtString;
import dev.tommyjs.arcade.mcv.mappings.nbt.NbtTag;
import dev.tommyjs.arcade.mcv.mappings.nbt.NbtWriter;
import dev.tommyjs.craftreel.converter.data.LegacyItemNames;
import dev.tommyjs.craftreel.converter.data.PacketData;
import dev.tommyjs.craftreel.protocol.item.ItemStack;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufInputStream;
import io.netty.buffer.ByteBufOutputStream;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

public record LegacyItem(int id, int amount, int data, @Nullable NBTCompound nbt) {

    public static final LegacyItem EMPTY = new LegacyItem(0, 0, 0, null);

    public static @NotNull LegacyItem read(@NotNull ByteBuf in) {
        return new LegacyItem(in.readInt(), in.readInt(), in.readInt(), readNbt(in));
    }

    public void write(@NotNull ByteBuf out) {
        out.writeInt(id);
        out.writeInt(amount);
        out.writeInt(data);
        writeNbt(out, nbt);
    }

    public boolean isEmpty() {
        return amount <= 0 || id == 0;
    }

    public @NotNull ItemStack toItemStack() {
        if (isEmpty()) {
            return ItemStack.EMPTY;
        }
        String name = LegacyItemNames.instance().name(id);
        NbtCompound item = new NbtCompound();
        if (name == null) {
            item.putShort("id", id);
        } else {
            item.putString("id", name);
        }
        item.putByte("Count", amount).putShort("Damage", data);
        if (nbt != null && !nbt.isEmpty()) {
            item.put("tag", PacketData.toMcv(nbt));
        }
        return ItemStack.of(NbtWriter.write(item));
    }

    public static @NotNull LegacyItem of(@NotNull ItemStack item) {
        if (item.isEmpty()) {
            return EMPTY;
        }
        NbtCompound compound = PacketData.readMcv(item.nbt());
        NbtCompound tag = compound.getCompound("tag");
        return new LegacyItem(numericId(compound.get("id")), compound.getInt("Count", 1),
            compound.getInt("Damage", 0), tag == null ? null : PacketData.toPacketEvents(tag));
    }

    public @NotNull com.github.retrooper.packetevents.protocol.item.ItemStack toPacketEvents() {
        if (isEmpty()) {
            return com.github.retrooper.packetevents.protocol.item.ItemStack.EMPTY;
        }
        ItemType type = ItemTypes.getById(ClientVersion.V_1_8, id);
        if (type == null) {
            throw new IllegalArgumentException("1.8 has no item with id " + id);
        }
        com.github.retrooper.packetevents.protocol.item.ItemStack.Builder builder =
            com.github.retrooper.packetevents.protocol.item.ItemStack.builder()
                .type(type)
                .amount(amount)
                .legacyData(data);
        if (nbt != null) {
            builder.nbt(nbt);
        }
        return builder.build();
    }

    public static @NotNull LegacyItem of(@NotNull com.github.retrooper.packetevents.protocol.item.ItemStack item) {
        if (item.isEmpty()) {
            return EMPTY;
        }
        return new LegacyItem(item.getType().getId(ClientVersion.V_1_8), item.getAmount(),
            Math.max(item.getLegacyData(), 0), item.getNBT());
    }

    private static int numericId(@Nullable NbtTag id) {
        if (id instanceof NbtNumber number) {
            return number.intValue();
        }
        if (id instanceof NbtString name) {
            Integer numeric = LegacyItemNames.instance().id(name.value());
            if (numeric != null) {
                return numeric;
            }
        }
        throw new IllegalArgumentException("1.8 has no item " + id);
    }

    private static void writeNbt(@NotNull ByteBuf out, @Nullable NBTCompound nbt) {
        if (nbt == null || nbt.isEmpty()) {
            out.writeBoolean(false);
            return;
        }
        out.writeBoolean(true);
        try (DataOutputStream stream = new DataOutputStream(new ByteBufOutputStream(out))) {
            DefaultNBTSerializer.INSTANCE.serializeTag(stream, nbt, false);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static @Nullable NBTCompound readNbt(@NotNull ByteBuf in) {
        if (!in.readBoolean()) {
            return null;
        }
        try (DataInputStream stream = new DataInputStream(new ByteBufInputStream(in))) {
            NBT nbt = DefaultNBTSerializer.INSTANCE.deserializeTag(NBTLimiter.noop(), stream, false);
            return nbt instanceof NBTCompound compound ? compound : null;
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

}
