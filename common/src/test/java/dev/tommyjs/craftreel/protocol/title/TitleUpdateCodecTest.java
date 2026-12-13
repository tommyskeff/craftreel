package dev.tommyjs.craftreel.protocol.title;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TitleUpdateCodecTest {

    private final TitleUpdateCodec codec = new TitleUpdateCodec();

    @Test
    void readsBackEveryUpdate() {
        List<TitleUpdate> updates = List.of(
            new TitleUpdate.Text(Component.text("Round 2", NamedTextColor.GOLD)),
            new TitleUpdate.Subtitle(Component.text("Fight!")),
            new TitleUpdate.Times(5, 40, 10),
            new TitleUpdate.Clear(false),
            new TitleUpdate.Clear(true));

        for (TitleUpdate update : updates) {
            ByteBuf buffer = Unpooled.buffer();
            try {
                codec.encode(buffer, update);
                assertEquals(update, codec.decode(buffer));
                assertEquals(0, buffer.readableBytes());
            } finally {
                buffer.release();
            }
        }
    }

    @Test
    void rejectsUnknownTypes() {
        ByteBuf buffer = Unpooled.buffer().writeByte(9);
        try {
            assertThrows(IllegalStateException.class, () -> codec.decode(buffer));
        } finally {
            buffer.release();
        }
    }

}
