package dev.tommyjs.craftreel.protocol.viewer;

import dev.tommyjs.craftreel.util.Identifier;
import dev.tommyjs.reel.track.codec.Codec;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.OptionalLong;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ViewerCodecTest {

    @Test
    void bossBarsSurviveEncoding() {
        BossBarState shown = BossBarState.shown(Component.text("Bed destroyed", NamedTextColor.RED), 0.25f,
            BossBar.Color.RED);
        assertEquals(shown, roundTrip(new BossBarStateCodec(), shown));
        assertEquals(BossBarState.HIDDEN, roundTrip(new BossBarStateCodec(), BossBarState.HIDDEN));
    }

    @Test
    void bossBarProgressIsClamped() {
        assertEquals(1, BossBarState.shown(Component.empty(), 4, BossBar.Color.BLUE).progress());
        assertEquals(0, BossBarState.shown(Component.empty(), -1, BossBar.Color.BLUE).progress());
    }

    @Test
    void viewerEventsSurviveEncoding() {
        ActionBar bar = new ActionBar(Component.text("+1 kill", NamedTextColor.GOLD));
        assertEquals(bar, roundTrip(new ActionBarCodec(), bar));
        ViewerSound sound = new ViewerSound("minecraft:block.note_block.pling", 0.5f, 1.5f);
        assertEquals(sound, roundTrip(new ViewerSoundCodec(), sound));
        ViewerMeta meta = new ViewerMeta(Identifier.of("craftreel", "viewer/default"));
        assertEquals(meta, roundTrip(new ViewerMetaCodec(), meta));
    }

    @Test
    void environmentsSurviveEncoding() {
        ViewerEnvironment environment = ViewerEnvironment.NONE.withTime(OptionalLong.of(18000))
            .withBorder(Optional.of(new ViewerBorder(10.5, -20, 64)));
        assertEquals(environment, roundTrip(new ViewerEnvironmentCodec(), environment));
        assertEquals(ViewerEnvironment.NONE, roundTrip(new ViewerEnvironmentCodec(), ViewerEnvironment.NONE));
    }

    static <T> T roundTrip(Codec<T> codec, T value) {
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
