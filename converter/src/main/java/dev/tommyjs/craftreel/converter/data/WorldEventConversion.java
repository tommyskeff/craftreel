package dev.tommyjs.craftreel.converter.data;

import dev.tommyjs.arcade.mcv.mappings.ConversionReport;
import dev.tommyjs.craftreel.protocol.world.WorldEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

public final class WorldEventConversion {

    private static final int SMOKE = 2000;
    private static final int BLOCK_BREAK = 2001;
    private static final int POTION_SPLASH = 2002;
    private static final int WATER_BOTTLE_COLOUR = 0x385DC6;
    private static final Map<Integer, Integer> UPGRADES = Map.ofEntries(
        Map.entry(1000, 1000), Map.entry(1001, 1001), Map.entry(1002, 1002), Map.entry(1004, 1009),
        Map.entry(1007, 1015), Map.entry(1008, 1016), Map.entry(1009, 1018), Map.entry(1010, 1019),
        Map.entry(1011, 1020), Map.entry(1012, 1021), Map.entry(1013, 1023), Map.entry(1014, 1024),
        Map.entry(1015, 1025), Map.entry(1016, 1026), Map.entry(1017, 1027), Map.entry(1018, 1028),
        Map.entry(1020, 1029), Map.entry(1021, 1030), Map.entry(1022, 1031), Map.entry(SMOKE, SMOKE),
        Map.entry(BLOCK_BREAK, BLOCK_BREAK), Map.entry(POTION_SPLASH, POTION_SPLASH), Map.entry(2003, 2003),
        Map.entry(2004, 2004), Map.entry(2005, 1505)
    );
    private static final Map<Integer, Integer> DOWNGRADES = inverse(UPGRADES);
    private static final int[] LEGACY_SMOKE_TO_DIRECTION = {2, 2, 2, 4, 1, 5, 3, 3, 3};
    private static final int[] DIRECTION_TO_LEGACY_SMOKE = {4, 4, 1, 7, 3, 5};
    private static final int LEGACY_SMOKE_CENTRE = 4;

    private final ConversionReport report;
    private final BlockConversion blocks;

    public WorldEventConversion(@NotNull ConversionReport report, @NotNull BlockConversion blocks) {
        this.report = report;
        this.blocks = blocks;
    }

    public @Nullable WorldEvent upgrade(@NotNull WorldEvent event) {
        Integer type = UPGRADES.get(event.type());
        if (type == null) {
            report.warn("dropped 1.8 world event " + event.type() + " that 26.3 does not have");
            return null;
        }
        int data = switch (event.type()) {
            case SMOKE -> upgradeSmoke(event.data());
            case BLOCK_BREAK -> blocks.upgradeCombined(event.data());
            case POTION_SPLASH -> {
                report.warn("used the water bottle colour for a 1.8 potion splash");
                yield WATER_BOTTLE_COLOUR;
            }
            default -> event.data();
        };
        return new WorldEvent(type, event.x(), event.y(), event.z(), data);
    }

    public @Nullable WorldEvent downgrade(@NotNull WorldEvent event) {
        Integer type = DOWNGRADES.get(event.type());
        if (type == null) {
            report.warn("dropped 26.3 world event " + event.type() + " that 1.8 does not have");
            return null;
        }
        int data = switch (type) {
            case SMOKE -> downgradeSmoke(event.data());
            case BLOCK_BREAK -> blocks.downgradeCombined(event.data());
            case POTION_SPLASH -> {
                report.warn("used a water bottle for a 26.3 potion splash");
                yield 0;
            }
            default -> event.data();
        };
        return new WorldEvent(type, event.x(), event.y(), event.z(), data);
    }

    private int upgradeSmoke(int data) {
        if (data < 0 || data >= LEGACY_SMOKE_TO_DIRECTION.length || data % 2 == 0) {
            report.warn("rounded a 1.8 smoke direction to the nearest 26.3 direction");
        }
        return LEGACY_SMOKE_TO_DIRECTION[Math.floorMod(data, LEGACY_SMOKE_TO_DIRECTION.length)];
    }

    private int downgradeSmoke(int direction) {
        if (direction < 0 || direction >= DIRECTION_TO_LEGACY_SMOKE.length) {
            report.warn("used the centre for an unknown 26.3 smoke direction");
            return LEGACY_SMOKE_CENTRE;
        }
        if (DIRECTION_TO_LEGACY_SMOKE[direction] == LEGACY_SMOKE_CENTRE) {
            report.warn("used the centre for a vertical 26.3 smoke direction");
        }
        return DIRECTION_TO_LEGACY_SMOKE[direction];
    }

    private static Map<Integer, Integer> inverse(Map<Integer, Integer> map) {
        Map<Integer, Integer> inverse = new HashMap<>();
        map.forEach((key, value) -> inverse.put(value, key));
        return Map.copyOf(inverse);
    }

}
