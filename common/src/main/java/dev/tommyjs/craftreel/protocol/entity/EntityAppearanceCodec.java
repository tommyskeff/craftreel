package dev.tommyjs.craftreel.protocol.entity;

import dev.tommyjs.craftreel.protocol.item.ItemStack;
import dev.tommyjs.craftreel.protocol.text.ComponentCodec;
import dev.tommyjs.craftreel.util.ByteBufUtil;
import dev.tommyjs.reel.track.codec.Codec;
import io.netty.buffer.ByteBuf;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.BiConsumer;
import java.util.function.Function;

public class EntityAppearanceCodec implements Codec<EntityAppearance> {

    @Override
    public void encode(@NotNull ByteBuf buffer, @NotNull EntityAppearance value) {
        write(buffer, value.glowing(), ByteBuf::writeBoolean);
        write(buffer, value.invisible(), ByteBuf::writeBoolean);
        write(buffer, value.name(), ComponentCodec.INSTANCE::encode);
        write(buffer, value.nameVisible(), ByteBuf::writeBoolean);
        ByteBufUtil.writeVarInt(buffer, value.equipment().size());
        new TreeMap<>(value.equipment()).forEach((slot, item) -> {
            ByteBufUtil.writeVarInt(buffer, slot);
            ItemStack.CODEC.encode(buffer, item);
        });
    }

    @Override
    public @NotNull EntityAppearance decode(@NotNull ByteBuf buffer) {
        Optional<Boolean> glowing = read(buffer, ByteBuf::readBoolean);
        Optional<Boolean> invisible = read(buffer, ByteBuf::readBoolean);
        Optional<Component> name = read(buffer, ComponentCodec.INSTANCE::decode);
        Optional<Boolean> nameVisible = read(buffer, ByteBuf::readBoolean);
        int count = ByteBufUtil.readVarInt(buffer);
        Map<Integer, ItemStack> equipment = new TreeMap<>();
        for (int index = 0; index < count; index++) {
            equipment.put(ByteBufUtil.readVarInt(buffer), ItemStack.CODEC.decode(buffer));
        }
        return new EntityAppearance(glowing, invisible, name, nameVisible, equipment);
    }

    private static <T> void write(ByteBuf buffer, Optional<T> value, BiConsumer<ByteBuf, T> writer) {
        buffer.writeBoolean(value.isPresent());
        value.ifPresent(present -> writer.accept(buffer, present));
    }

    private static <T> Optional<T> read(ByteBuf buffer, Function<ByteBuf, T> reader) {
        return buffer.readBoolean() ? Optional.of(reader.apply(buffer)) : Optional.empty();
    }

}
