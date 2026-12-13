package dev.tommyjs.craftreel.protocol.entity;

import dev.tommyjs.craftreel.protocol.item.ItemStack;
import dev.tommyjs.reel.track.codec.Codec;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntityAppearanceCodecTest {

    @Test
    void appearancesSurviveEncoding() {
        EntityAppearance appearance = EntityAppearance.NONE
            .withGlowing(Optional.of(true))
            .withInvisible(Optional.of(false))
            .withName(Optional.of(Component.text("Red team", NamedTextColor.RED)))
            .withNameVisible(Optional.of(true))
            .withEquipment(EntityEquipment.HELMET, Optional.of(ItemStack.of(new byte[] {1, 2, 3})))
            .withEquipment(EntityEquipment.BODY, Optional.of(ItemStack.of(new byte[] {4})));

        assertEquals(appearance, roundTrip(new EntityAppearanceCodec(), appearance));
        assertEquals(EntityAppearance.NONE, roundTrip(new EntityAppearanceCodec(), EntityAppearance.NONE));
    }

    @Test
    void anAppearanceWithNothingSetIsEmpty() {
        assertTrue(EntityAppearance.NONE.isEmpty());
        EntityAppearance helmet = EntityAppearance.NONE
            .withEquipment(EntityEquipment.HELMET, Optional.of(ItemStack.of(new byte[] {1})));
        assertFalse(helmet.isEmpty());
        assertTrue(helmet.withEquipment(EntityEquipment.HELMET, Optional.empty()).isEmpty());
    }

    @Test
    void targetsSurviveEncoding() {
        EntityOverrideTarget target = new EntityOverrideTarget(UUID.randomUUID());
        assertEquals(target, roundTrip(new EntityOverrideTargetCodec(), target));
    }

    private static <T> T roundTrip(Codec<T> codec, T value) {
        ByteBuf buffer = Unpooled.buffer();
        try {
            codec.encode(buffer, value);
            T decoded = codec.decode(buffer);
            assertEquals(0, buffer.readableBytes());
            return decoded;
        } finally {
            buffer.release();
        }
    }

}
