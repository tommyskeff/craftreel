package dev.tommyjs.craftreel.converter.legacy;

import dev.tommyjs.craftreel.protocol.item.ItemStack;
import dev.tommyjs.reel.track.codec.Codec;
import io.netty.buffer.ByteBuf;
import org.jetbrains.annotations.NotNull;

public class LegacyItemStackCodec implements Codec<ItemStack> {

    public static final LegacyItemStackCodec INSTANCE = new LegacyItemStackCodec();

    @Override
    public void encode(@NotNull ByteBuf buffer, @NotNull ItemStack item) {
        LegacyItem.of(item).write(buffer);
    }

    @Override
    public @NotNull ItemStack decode(@NotNull ByteBuf buffer) {
        return LegacyItem.read(buffer).toItemStack();
    }

}
