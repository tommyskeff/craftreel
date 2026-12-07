package dev.tommyjs.craftreel.platform.replay;

import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ReplayPlatform {

    @NotNull ReplayWorld createWorld(@NotNull Plugin plugin, @NotNull World.Environment environment);

    @NotNull ItemStack uiItem(@NotNull UiItem item);

    @NotNull ItemStack playerHead(@NotNull UUID id, @Nullable String name, @Nullable String skinValue,
                                  @Nullable String skinSignature);

    void playUiSound(@NotNull Player player, @NotNull UiSound sound, float pitch);

    default @NotNull String soundName(@NotNull String sound) {
        return sound;
    }

    com.github.retrooper.packetevents.protocol.item.@NotNull ItemStack packetItem(byte @NotNull [] nbt);

    @NotNull List<EntityData<?>> entityData(@NotNull Collection<byte[]> entries);

    int healthMetadataIndex();

    double maxBorderDiameter();

    @Nullable PaintingSize paintingSize(int variant);

    boolean isChunkSent(@NotNull Player player, int chunkX, int chunkZ);

    void freezeTime(@NotNull World world);

}
