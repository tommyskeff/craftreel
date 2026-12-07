package dev.tommyjs.craftreel.protocol.entity;

import dev.tommyjs.craftreel.util.ByteBufUtil;
import dev.tommyjs.reel.track.codec.Codec;
import io.netty.buffer.ByteBuf;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;

public final class EntityMetadataValue {

    public static final Codec<EntityMetadataValue> CODEC = new Codec<>() {
        @Override
        public void encode(@NotNull ByteBuf out, @NotNull EntityMetadataValue value) {
            ByteBufUtil.writeBytes(out, value.entry);
        }

        @Override
        public @NotNull EntityMetadataValue decode(@NotNull ByteBuf in) {
            return new EntityMetadataValue(ByteBufUtil.readBytes(in));
        }
    };

    private final byte[] entry;

    private EntityMetadataValue(byte @NotNull [] entry) {
        this.entry = entry;
    }

    public static @NotNull EntityMetadataValue of(byte @NotNull [] entry) {
        return new EntityMetadataValue(entry.clone());
    }

    public byte @NotNull [] entry() {
        return entry.clone();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof EntityMetadataValue value && Arrays.equals(entry, value.entry);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(entry);
    }

    @Override
    public String toString() {
        return "EntityMetadataValue[" + entry.length + " bytes]";
    }

}
