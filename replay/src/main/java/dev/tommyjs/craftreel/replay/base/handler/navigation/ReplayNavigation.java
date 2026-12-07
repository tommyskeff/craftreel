package dev.tommyjs.craftreel.replay.base.handler.navigation;

import dev.tommyjs.craftreel.platform.MinecraftPlatform;
import dev.tommyjs.craftreel.platform.replay.UiItem;
import dev.tommyjs.craftreel.replay.reference.ReplayPlayer;
import org.bukkit.ChatColor;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.UUID;

public final class ReplayNavigation {

    public static final int COMPASS_SLOT = 0;
    public static final String COMPASS_NAME = "Spectate";

    private ReplayNavigation() {
    }

    public static boolean isCompass(@Nullable ItemStack item) {
        if (item == null || item.getType() != MinecraftPlatform.get().replay().uiItem(UiItem.COMPASS).getType() || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        return meta != null && meta.hasDisplayName()
            && COMPASS_NAME.equals(ChatColor.stripColor(meta.getDisplayName()));
    }

    public static ItemStack compass() {
        return named(MinecraftPlatform.get().replay().uiItem(UiItem.COMPASS), ChatColor.AQUA + COMPASS_NAME,
            ChatColor.GRAY + "Left-click to teleport to the next player",
            ChatColor.GRAY + "Right-click to pick a player",
            ChatColor.GRAY + "Right-click a player to see their view");
    }

    public static ItemStack head(ReplayPlayer player, boolean following) {
        ItemStack item = MinecraftPlatform.get().replay().playerHead(UUID.randomUUID(), player.name(),
            player.skinValue(), player.skinSignature());
        return named(item, (following ? ChatColor.GREEN : ChatColor.AQUA) + player.name(),
            following
                ? ChatColor.GRAY + "Currently seeing their view"
                : ChatColor.GRAY + "Click to teleport to them");
    }

    public static ItemStack freeCamera(boolean active) {
        return named(MinecraftPlatform.get().replay().uiItem(UiItem.BARRIER),
            (active ? ChatColor.GREEN : ChatColor.RED) + "Free camera",
            active
                ? ChatColor.GRAY + "Currently free"
                : ChatColor.GRAY + "Click to stop following");
    }

    private static ItemStack named(ItemStack item, String name, String... lore) {
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        if (lore.length > 0) {
            meta.setLore(Arrays.asList(lore));
        }
        item.setItemMeta(meta);
        return item;
    }

}
