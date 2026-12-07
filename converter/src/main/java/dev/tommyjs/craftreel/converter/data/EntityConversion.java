package dev.tommyjs.craftreel.converter.data;

import com.github.retrooper.packetevents.protocol.entity.type.EntityType;
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.protocol.potion.PotionType;
import com.github.retrooper.packetevents.protocol.potion.PotionTypes;
import com.github.retrooper.packetevents.protocol.world.painting.PaintingVariant;
import com.github.retrooper.packetevents.protocol.world.painting.PaintingVariants;
import dev.tommyjs.arcade.mcv.mappings.ConversionReport;
import dev.tommyjs.arcade.mcv.mappings.legacy.LegacyNameTable;
import dev.tommyjs.craftreel.protocol.entity.EntityPotionEffect;
import dev.tommyjs.craftreel.protocol.entity.ObjectData;
import dev.tommyjs.craftreel.protocol.entity.PaintingArt;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

public final class EntityConversion {

    private static final String FALLING_BLOCK = "minecraft:falling_block";
    private static final String PAINTING = "minecraft:painting";
    private static final Map<String, String> UPGRADED_NAMES = Map.of(
        "minecraft:boat", "minecraft:oak_boat",
        "minecraft:potion", "minecraft:splash_potion"
    );
    private static final Map<String, String> DOWNGRADED_NAMES = Map.of(
        "minecraft:oak_boat", "minecraft:boat",
        "minecraft:splash_potion", "minecraft:potion",
        "minecraft:glow_item_frame", "minecraft:item_frame"
    );

    private final ConversionReport report;
    private final BlockConversion blocks;

    public EntityConversion(@NotNull ConversionReport report, @NotNull BlockConversion blocks) {
        this.report = report;
        this.blocks = blocks;
    }

    public @Nullable String upgradeType(@NotNull String type) {
        return convertType(type, UPGRADED_NAMES, ClientVersion.V_26_3, "26.3");
    }

    public @Nullable String downgradeType(@NotNull String type) {
        return convertType(type, DOWNGRADED_NAMES, ClientVersion.V_1_8, "1.8");
    }

    public @Nullable Integer upgradeObjectData(@NotNull String legacyType, int objectData) {
        if (legacyType.equals(FALLING_BLOCK)) {
            return ObjectData.fallingBlock(blocks.upgrade(ObjectData.fallingBlockState(objectData)));
        }
        if (legacyType.equals(PAINTING) && ObjectData.hasHanging(objectData)) {
            PaintingArt art = PaintingArt.byId(ObjectData.paintingVariant(objectData));
            PaintingVariant variant = art == null ? null
                : PaintingVariants.getByName(LegacyNameTable.paintingVariant(art.title()));
            if (variant == null) {
                report.warn("dropped a 1.8 painting with unknown art " + ObjectData.paintingVariant(objectData));
                return null;
            }
            return ObjectData.painting(variant.getId(ClientVersion.V_26_3), ObjectData.hangingFacing(objectData));
        }
        return otherObjectData(legacyType, objectData, "1.8");
    }

    public @Nullable Integer downgradeObjectData(@NotNull String modernType, int objectData) {
        if (modernType.equals(FALLING_BLOCK)) {
            return ObjectData.fallingBlock(blocks.downgrade(ObjectData.fallingBlockState(objectData)));
        }
        if (modernType.equals(PAINTING) && ObjectData.hasHanging(objectData)) {
            PaintingVariant variant = PaintingVariants.getById(ClientVersion.V_26_3,
                ObjectData.paintingVariant(objectData));
            String motive = variant == null ? null : LegacyNameTable.motive(variant.getName().toString());
            PaintingArt art = motive == null ? null : paintingArt(motive);
            if (art == null) {
                report.warn("dropped a 26.3 painting " + (variant == null ? ObjectData.paintingVariant(objectData)
                    : variant.getName()) + " that 1.8 does not have");
                return null;
            }
            return ObjectData.painting(art.id(), ObjectData.hangingFacing(objectData));
        }
        return otherObjectData(modernType, objectData, "26.3");
    }

    public @Nullable EntityPotionEffect upgradePotion(@NotNull EntityPotionEffect effect) {
        return convertPotion(effect, ClientVersion.V_1_8, ClientVersion.V_26_3, "26.3");
    }

    public @Nullable EntityPotionEffect downgradePotion(@NotNull EntityPotionEffect effect) {
        return convertPotion(effect, ClientVersion.V_26_3, ClientVersion.V_1_8, "1.8");
    }

    private @Nullable String convertType(String type, Map<String, String> renames, ClientVersion target,
                                         String targetName) {
        if (exists(type, target)) {
            return type;
        }
        String renamed = renames.get(type);
        if (renamed != null && exists(renamed, target)) {
            return renamed;
        }
        report.warn("dropped entity " + type + " that " + targetName + " does not have");
        return null;
    }

    private static boolean exists(String name, ClientVersion version) {
        EntityType type = EntityTypes.getByName(name);
        return type != null && type.getId(version) >= 0;
    }

    private Integer otherObjectData(String type, int objectData, String from) {
        if (objectData != 0 && !ObjectData.hasHanging(objectData)) {
            report.warn("cleared the " + from + " object data of " + type);
            return 0;
        }
        return objectData;
    }

    private @Nullable EntityPotionEffect convertPotion(EntityPotionEffect effect, ClientVersion source,
                                                       ClientVersion target, String targetName) {
        PotionType type = PotionTypes.getById(source, effect.typeId());
        int id = type == null ? -1 : type.getId(target);
        if (id < 0) {
            report.warn("dropped potion effect " + (type == null ? effect.typeId() : type.getName()) + " that "
                + targetName + " does not have");
            return null;
        }
        return new EntityPotionEffect(id, effect.amplifier(), effect.duration(), effect.ambient(), effect.particles());
    }

    private static @Nullable PaintingArt paintingArt(String motive) {
        for (PaintingArt art : PaintingArt.values()) {
            if (art.title().equals(motive)) {
                return art;
            }
        }
        return null;
    }

}
