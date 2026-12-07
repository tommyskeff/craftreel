package dev.tommyjs.craftreel.protocol.item;

import dev.tommyjs.craftreel.util.ByteBufUtil;
import dev.tommyjs.reel.track.codec.Codec;
import io.netty.buffer.ByteBuf;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;

public final class ItemStack {

    public static final ItemStack EMPTY = new ItemStack(new byte[0]);

    public static final Codec<ItemStack> CODEC = new Codec<>() {
        @Override
        public void encode(@NotNull ByteBuf out, @NotNull ItemStack item) {
            ByteBufUtil.writeBytes(out, item.nbt);
        }

        @Override
        public @NotNull ItemStack decode(@NotNull ByteBuf in) {
            return of(ByteBufUtil.readBytes(in));
        }
    };

    private final byte[] nbt;

    private ItemStack(byte @NotNull [] nbt) {
        this.nbt = nbt;
    }

    public static @NotNull ItemStack of(byte @NotNull [] nbt) {
        return nbt.length == 0 ? EMPTY : new ItemStack(nbt.clone());
    }

    public byte @NotNull [] nbt() {
        return nbt.clone();
    }

    public boolean isEmpty() {
        return nbt.length == 0;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ItemStack item && Arrays.equals(nbt, item.nbt);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(nbt);
    }

    @Override
    public String toString() {
        return isEmpty() ? "ItemStack[empty]" : "ItemStack[" + nbt.length + " bytes]";
    }

}
