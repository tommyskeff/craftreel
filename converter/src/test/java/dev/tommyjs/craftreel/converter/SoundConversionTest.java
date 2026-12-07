package dev.tommyjs.craftreel.converter;

import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.protocol.sound.Sound;
import com.github.retrooper.packetevents.protocol.sound.Sounds;
import dev.tommyjs.arcade.mcv.mappings.legacy.ViaMappingReader;
import dev.tommyjs.craftreel.converter.data.PacketEventsRuntime;
import dev.tommyjs.craftreel.converter.data.SoundConversion;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SoundConversionTest {

    @Test
    void fallbackSoundsExistIn1_8And26_3() {
        PacketEventsRuntime.start();
        List<String> legacySounds = ViaMappingReader.identifiers("assets/viaversion/data/identifiers-1.8.nbt", "sounds");
        SoundConversion.MISSING_UPGRADES.forEach((legacy, modern) -> {
            assertTrue(legacySounds.contains(legacy), legacy);
            Sound sound = Sounds.getByName("minecraft:" + modern);
            assertNotNull(sound, modern);
            assertTrue(sound.getId(ClientVersion.V_26_3) >= 0, modern);
        });
    }

}
