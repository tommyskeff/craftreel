package dev.tommyjs.craftreel.converter.data;

import dev.tommyjs.arcade.mcv.mappings.ConversionReport;
import dev.tommyjs.arcade.mcv.mappings.legacy.LegacySoundMapping;
import dev.tommyjs.craftreel.protocol.world.SoundEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class SoundConversion {

    private static final String NAMESPACE = "minecraft:";
    public static final Map<String, String> MISSING_UPGRADES = Map.ofEntries(
        Map.entry("game.neutral.die", "entity.generic.death"),
        Map.entry("fire.ignite", "item.flintandsteel.use"),
        Map.entry("fireworks.largeBlast", "entity.firework_rocket.large_blast"),
        Map.entry("liquid.lavapop", "block.lava.pop"),
        Map.entry("mob.ghast.fireball", "entity.ghast.shoot"),
        Map.entry("mob.zombiepig.zpig", "entity.zombified_piglin.ambient"),
        Map.entry("mob.zombiepig.zpigangry", "entity.zombified_piglin.angry"),
        Map.entry("mob.zombiepig.zpigdeath", "entity.zombified_piglin.death"),
        Map.entry("mob.zombiepig.zpighurt", "entity.zombified_piglin.hurt"),
        Map.entry("note.bass", "block.note_block.bass"),
        Map.entry("random.bow", "entity.arrow.shoot"),
        Map.entry("random.bowhit", "entity.arrow.hit"),
        Map.entry("random.chestclosed", "block.chest.close"),
        Map.entry("random.chestopen", "block.chest.open"),
        Map.entry("random.click", "block.lever.click"),
        Map.entry("random.fizz", "block.fire.extinguish"),
        Map.entry("creeper.primed", "entity.creeper.primed"),
        Map.entry("dig.glass", "block.glass.break"),
        Map.entry("random.pop", "entity.item.pickup")
    );
    private static final Map<String, String> MISSING_DOWNGRADES = inverse(MISSING_UPGRADES);

    private final ConversionReport report;
    private final LegacySoundMapping mapping;

    public SoundConversion(@NotNull ConversionReport report) {
        this.report = report;
        this.mapping = LegacySoundMapping.instance();
    }

    public @Nullable SoundEvent upgrade(@NotNull SoundEvent event) {
        Optional<String> sound = mapping.upgrade(event.sound())
            .or(() -> Optional.ofNullable(MISSING_UPGRADES.get(event.sound())).map(name -> NAMESPACE + name));
        return convert(event, sound, "1.8", "26.3");
    }

    public @Nullable SoundEvent downgrade(@NotNull SoundEvent event) {
        String path = event.sound().startsWith(NAMESPACE) ? event.sound().substring(NAMESPACE.length())
            : event.sound();
        Optional<String> sound = Optional.ofNullable(MISSING_DOWNGRADES.get(path)).or(() -> mapping.downgrade(path));
        return convert(event, sound, "26.3", "1.8");
    }

    private @Nullable SoundEvent convert(SoundEvent event, Optional<String> sound, String from, String to) {
        if (sound.isEmpty()) {
            report.warn("dropped " + from + " sound " + event.sound() + " that " + to + " does not have");
            return null;
        }
        return new SoundEvent(sound.get(), event.x(), event.y(), event.z(), event.volume(), event.pitch());
    }

    private static Map<String, String> inverse(Map<String, String> map) {
        Map<String, String> inverse = new HashMap<>();
        map.forEach((key, value) -> inverse.put(value, key));
        return Map.copyOf(inverse);
    }

}
