package dev.tommyjs.craftreel.platform.v26_3;

import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

public final class NmsCodecs {

    private NmsCodecs() {
    }

    public static @NotNull RegistryAccess registries() {
        return MinecraftServer.getServer().registryAccess();
    }

    public static byte @NotNull [] writeNbt(@NotNull CompoundTag tag) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            NbtIo.write(tag, new DataOutputStream(out));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out.toByteArray();
    }

    public static @NotNull CompoundTag readNbt(byte @NotNull [] nbt) {
        try {
            return NbtIo.read(new DataInputStream(new ByteArrayInputStream(nbt)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static byte @Nullable [] writeItem(@NotNull ItemStack item) {
        if (item.isEmpty()) {
            return null;
        }
        Tag tag = ItemStack.CODEC.encodeStart(registries().createSerializationContext(NbtOps.INSTANCE), item)
            .getOrThrow();
        return writeNbt((CompoundTag) tag);
    }

    public static @NotNull ItemStack readItem(byte @NotNull [] nbt) {
        return ItemStack.CODEC.parse(registries().createSerializationContext(NbtOps.INSTANCE), readNbt(nbt))
            .result()
            .orElse(ItemStack.EMPTY);
    }

}
