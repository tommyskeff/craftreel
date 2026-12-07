package dev.tommyjs.craftreel.platform.record;

import dev.tommyjs.craftreel.protocol.entity.EntityPotionEffect;
import dev.tommyjs.craftreel.protocol.world.WorldBorderState;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

public interface RecordPlatform {

    @NotNull WorldHook hook(@NotNull Plugin plugin, @NotNull World world);

    int minSectionY(@NotNull World world);

    int maxSectionY(@NotNull World world);

    int @Nullable [] readSection(@NotNull Chunk chunk, int sectionY);

    int readBlockState(@NotNull World world, int x, int y, int z);

    byte @Nullable [] readBlockEntity(@NotNull World world, int x, int y, int z);

    @NotNull Map<Integer, byte[]> readMetadata(@NotNull Entity entity);

    byte @Nullable [] serializeItem(@Nullable ItemStack item);

    @NotNull Map<Integer, ItemStack> readEquipment(@NotNull LivingEntity entity);

    @NotNull List<EntityPotionEffect> readPotionEffects(@NotNull LivingEntity entity);

    @NotNull PlayerProfile readProfile(@NotNull Player player);

    @NotNull WorldBorderState readWorldBorder(@NotNull World world);

    int objectData(@NotNull Entity entity);

}
