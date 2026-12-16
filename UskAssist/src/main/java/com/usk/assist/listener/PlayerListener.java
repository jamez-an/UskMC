package com.usk.assist.listener;

import com.usk.assist.UskAssist;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataType;

import java.util.*;

public class PlayerListener implements Listener {

    private final UskAssist plugin;
    private final Set<UUID> javaPlayers;

    public PlayerListener(UskAssist plugin) {
        this.plugin = plugin;
        this.javaPlayers = new HashSet<>();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        javaPlayers.remove(player.getUniqueId());
    }

    private void giveMenuItem(Player player) {
        var config = plugin.getConfigManager();
        if (!config.isMenuItemEnabled()) return;
        if (isBedrockPlayer(player)) return;

        Material material = Material.matchMaterial(config.getMenuItemMaterial());
        if (material == null) material = Material.COMPASS;

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;

        String name = plugin.getPlaceholderUtil().parse(player, config.getMenuItemName());
        meta.setDisplayName(name);

        List<String> lore = new ArrayList<>();
        for (String line : config.getMenuItemLore()) {
            lore.add(plugin.getPlaceholderUtil().parse(player, line));
        }
        meta.setLore(lore);

        if (config.getMenuItemModelData() > 0) {
            meta.setCustomModelData(config.getMenuItemModelData());
        }

        if (config.isMenuItemUnbreakable()) {
            meta.setUnbreakable(true);
        }

        if (config.isMenuItemHideFlags()) {
            meta.addItemFlags(org.bukkit.inventory.ItemFlag.values());
        }

        var key = new NamespacedKey(plugin, "menu_item");
        meta.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);

        item.setItemMeta(meta);

        int slot = config.getMenuItemSlot();
        player.getInventory().setItem(slot, item);
    }

    private boolean isBedrockPlayer(Player player) {
        try {
            var floodgateClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
            var getInstance = floodgateClass.getMethod("getInstance");
            var api = getInstance.invoke(null);
            var isFloodgatePlayer = floodgateClass.getMethod("isFloodgatePlayer", UUID.class);
            return (boolean) isFloodgatePlayer.invoke(api, player.getUniqueId());
        } catch (Exception e) {
            return false;
        }
    }
}