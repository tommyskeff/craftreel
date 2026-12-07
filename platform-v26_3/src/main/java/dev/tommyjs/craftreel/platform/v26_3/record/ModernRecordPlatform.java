package dev.tommyjs.craftreel.platform.v26_3.record;

import com.destroystokyo.paper.profile.ProfileProperty;
import dev.tommyjs.craftreel.platform.record.PlayerProfile;
import dev.tommyjs.craftreel.platform.record.RecordPlatform;
import dev.tommyjs.craftreel.platform.record.WorldHook;
import dev.tommyjs.craftreel.platform.v26_3.NmsCodecs;
import dev.tommyjs.craftreel.protocol.entity.EntityEquipment;
import dev.tommyjs.craftreel.protocol.entity.EntityPotionEffect;
import dev.tommyjs.craftreel.protocol.entity.HangingFacing;
import dev.tommyjs.craftreel.protocol.entity.ObjectData;
import dev.tommyjs.craftreel.protocol.world.WorldBorderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.block.BlockFace;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.craftbukkit.entity.CraftEntity;
import org.bukkit.craftbukkit.entity.CraftFallingBlock;
import org.bukkit.craftbukkit.entity.CraftLivingEntity;
import org.bukkit.craftbukkit.entity.CraftPainting;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.entity.Entity;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Painting;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ModernRecordPlatform implements RecordPlatform {

    private static final int SECTION_SIZE = 16 * 16 * 16;
    private static final long MILLIS_PER_TICK = 50L;
    private static final int TICKS_PER_SECOND = 20;

    private final MetadataEncoder metadata = new MetadataEncoder();

    @Override
    public @NotNull WorldHook hook(@NotNull Plugin plugin, @NotNull World world) {
        return ModernWorldHook.of(plugin, world);
    }

    @Override
    public int minSectionY(@NotNull World world) {
        return world.getMinHeight() >> 4;
    }

    @Override
    public int maxSectionY(@NotNull World world) {
        return world.getMaxHeight() >> 4;
    }

    @Override
    public int @Nullable [] readSection(@NotNull Chunk chunk, int sectionY) {
        LevelChunk handle = level(chunk.getWorld()).getChunk(chunk.getX(), chunk.getZ());
        int index = handle.getSectionIndexFromSectionY(sectionY);
        if (index < 0 || index >= handle.getSectionsCount()) {
            return null;
        }
        LevelChunkSection section = handle.getSection(index);
        if (section.hasOnlyAir()) {
            return null;
        }
        PalettedContainer<net.minecraft.world.level.block.state.BlockState> container = section.getStates();
        int[] states = new int[SECTION_SIZE];
        for (int i = 0; i < SECTION_SIZE; i++) {
            states[i] = Block.getId(container.get(i & 15, i >> 8 & 15, i >> 4 & 15));
        }
        return states;
    }

    @Override
    public int readBlockState(@NotNull World world, int x, int y, int z) {
        return Block.getId(level(world).getBlockState(new BlockPos(x, y, z)));
    }

    @Override
    public byte @Nullable [] readBlockEntity(@NotNull World world, int x, int y, int z) {
        ServerLevel level = level(world);
        BlockEntity blockEntity = level.getBlockEntity(new BlockPos(x, y, z));
        if (blockEntity == null || blockEntity.getUpdatePacket() == null) {
            return null;
        }
        CompoundTag tag = blockEntity.saveWithFullMetadata(level.registryAccess());
        tag.remove("x");
        tag.remove("y");
        tag.remove("z");
        return NmsCodecs.writeNbt(tag);
    }

    @Override
    public @NotNull Map<Integer, byte[]> readMetadata(@NotNull Entity entity) {
        return metadata.encode(((CraftEntity) entity).getHandle().getEntityData().packAll());
    }

    @Override
    public byte @Nullable [] serializeItem(@Nullable ItemStack item) {
        if (item == null || item.isEmpty()) {
            return null;
        }
        return NmsCodecs.writeItem(CraftItemStack.asNMSCopy(item));
    }

    @Override
    public @NotNull Map<Integer, ItemStack> readEquipment(@NotNull LivingEntity entity) {
        Map<Integer, ItemStack> items = new LinkedHashMap<>();
        org.bukkit.inventory.EntityEquipment equipment = entity.getEquipment();
        if (equipment == null) {
            return items;
        }
        items.put(EntityEquipment.HELMET, equipment.getHelmet());
        items.put(EntityEquipment.CHESTPLATE, equipment.getChestplate());
        items.put(EntityEquipment.LEGGINGS, equipment.getLeggings());
        items.put(EntityEquipment.BOOTS, equipment.getBoots());
        items.put(EntityEquipment.MAIN_HAND, equipment.getItemInMainHand());
        items.put(EntityEquipment.OFF_HAND, equipment.getItemInOffHand());
        return items;
    }

    @Override
    public @NotNull List<EntityPotionEffect> readPotionEffects(@NotNull LivingEntity entity) {
        List<EntityPotionEffect> effects = new ArrayList<>();
        for (MobEffectInstance effect : ((CraftLivingEntity) entity).getHandle().getActiveEffects()) {
            effects.add(new EntityPotionEffect(BuiltInRegistries.MOB_EFFECT.getId(effect.getEffect().value()),
                effect.getAmplifier(), effect.getDuration(), effect.isAmbient(), effect.isVisible()));
        }
        return effects;
    }

    @Override
    public @NotNull PlayerProfile readProfile(@NotNull Player player) {
        com.destroystokyo.paper.profile.PlayerProfile profile = player.getPlayerProfile();
        for (ProfileProperty property : profile.getProperties()) {
            if (property.getName().equals("textures")) {
                return new PlayerProfile(player.getUniqueId(), player.getName(), property.getValue(),
                    property.getSignature());
            }
        }
        return new PlayerProfile(player.getUniqueId(), player.getName(), null, null);
    }

    @Override
    public @NotNull WorldBorderState readWorldBorder(@NotNull World world) {
        WorldBorder border = world.getWorldBorder();
        net.minecraft.world.level.border.WorldBorder handle = level(world).getWorldBorder();
        return new WorldBorderState(border.getCenter().getX(), border.getCenter().getZ(), border.getSize(),
            handle.getLerpTarget(), Math.max(0L, handle.getLerpTime() * MILLIS_PER_TICK), border.getWarningDistance(),
            border.getWarningTimeTicks() / TICKS_PER_SECOND);
    }

    @Override
    public int objectData(@NotNull Entity entity) {
        if (entity instanceof FallingBlock falling) {
            return ObjectData.fallingBlock(Block.getId(((CraftFallingBlock) falling).getHandle().getBlockState()));
        }
        if (entity instanceof ItemFrame frame) {
            HangingFacing facing = hangingFacing(frame.getFacing());
            return facing == null ? 0 : ObjectData.itemFrame(facing);
        }
        if (entity instanceof Painting painting) {
            HangingFacing facing = hangingFacing(painting.getFacing());
            if (facing == null) {
                return 0;
            }
            int variant = NmsCodecs.registries().lookupOrThrow(Registries.PAINTING_VARIANT)
                .getId(((CraftPainting) painting).getHandle().getVariant().value());
            return ObjectData.painting(variant, facing);
        }
        return 0;
    }

    private static ServerLevel level(World world) {
        return ((CraftWorld) world).getHandle();
    }

    private static @Nullable HangingFacing hangingFacing(BlockFace face) {
        return switch (face) {
            case SOUTH -> HangingFacing.SOUTH;
            case WEST -> HangingFacing.WEST;
            case NORTH -> HangingFacing.NORTH;
            case EAST -> HangingFacing.EAST;
            default -> null;
        };
    }

}
