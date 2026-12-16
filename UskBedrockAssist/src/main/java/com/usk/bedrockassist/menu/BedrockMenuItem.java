package com.usk.bedrockassist.menu;

import com.usk.bedrockassist.UskBedrockAssist;
import com.usk.bedrockassist.util.PlaceholderUtil;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.ItemDespawnEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public class BedrockMenuItem implements Listener {

    private final UskBedrockAssist plugin;
    private final Set<UUID> registeredPlayers;
    private boolean registered;
    private String itemNbtTag;

    public BedrockMenuItem(UskBedrockAssist plugin) {
        this.plugin = plugin;
        this.registeredPlayers = new HashSet<>();
        this.registered = false;
        this.itemNbtTag = "uskbedrockassist:menu_item";
    }

    public void registerMenuItem() {
        registered = true;
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (plugin.getFloodgateUtil().shouldUseForms(player)) {
                giveMenuItem(player);
            }
        }
    }

    public void unregisterMenuItem() {
        registered = false;
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            removeMenuItem(player);
        }
    }

    public boolean isRegistered() {
        return registered;
    }

    public void giveMenuItem(Player player) {
        if (!registered) return;
        if (!plugin.getFloodgateUtil().shouldUseForms(player)) return;
        if (hasMenuItemAnywhere(player)) return;

        ItemStack item = createMenuItem(player);
        int slot = plugin.getConfigManager().getMenuItemSlot();

        player.getInventory().setItem(slot, item);
        registeredPlayers.add(player.getUniqueId());
    }

    private boolean hasMenuItemAnywhere(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (isMenuItem(item)) return true;
        }
        for (ItemStack item : player.getInventory().getArmorContents()) {
            if (isMenuItem(item)) return true;
        }
        ItemStack offhand = player.getInventory().getItemInOffHand();
        if (isMenuItem(offhand)) return true;
        return false;
    }

    public void removeMenuItem(Player player) {
        for (int i = 0; i < player.getInventory().getSize(); i++) {
            ItemStack item = player.getInventory().getItem(i);
            if (isMenuItem(item)) {
                player.getInventory().setItem(i, null);
            }
        }
        registeredPlayers.remove(player.getUniqueId());
    }

    private ItemStack createMenuItem(Player player) {
        var config = plugin.getConfigManager();
        Material material = Material.matchMaterial(config.getMenuItemMaterial());
        if (material == null) material = Material.COMPASS;

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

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
            meta.addItemFlags(ItemFlag.values());
        }

        meta.getPersistentDataContainer().set(
            new org.bukkit.NamespacedKey(plugin, "menu_item"),
            org.bukkit.persistence.PersistentDataType.BYTE,
            (byte) 1
        );

        item.setItemMeta(meta);
        return item;
    }

    public void ensureItem(Player player) {
        if (!registered && plugin.getConfigManager().isMenuItemEnabled()) {
            registered = true;
        }
        if (!hasMenuItemAnywhere(player)) {
            giveMenuItem(player);
        }
    }

    public boolean isMenuItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(
            new org.bukkit.NamespacedKey(plugin, "menu_item"),
            org.bukkit.persistence.PersistentDataType.BYTE
        );
    }

    private boolean isMenuItemSlot(Player player, int slot) {
        return slot == plugin.getConfigManager().getMenuItemSlot();
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (!registered) return;
        if (!isMenuItem(event.getItem())) return;

        if (event.getAction() == org.bukkit.event.block.Action.RIGHT_CLICK_AIR ||
            event.getAction() == org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) {
            event.setCancelled(true);
            plugin.getFormManager().openForm(event.getPlayer(), "main");
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (!registered) return;
        if (plugin.getConfig().getBoolean("menu-item.protection.prevent-drop", true)) {
            if (isMenuItem(event.getItemDrop().getItemStack())) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!registered) return;
        if (!(event.getWhoClicked() instanceof Player player)) return;

        if (plugin.getConfig().getBoolean("menu-item.protection.prevent-move", true)) {
            ItemStack current = event.getCurrentItem();
            ItemStack cursor = event.getCursor();

            if (isMenuItem(current) || isMenuItem(cursor)) {
                if (event.getSlot() != plugin.getConfigManager().getMenuItemSlot()) {
                    event.setCancelled(true);
                }
            }
        }
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        if (!registered) return;
        if (plugin.getConfig().getBoolean("menu-item.protection.prevent-place", true)) {
            if (isMenuItem(event.getItemInHand())) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        if (!registered) return;
        event.getDrops().removeIf(this::isMenuItem);
    }

    @EventHandler
    public void onDespawn(ItemDespawnEvent event) {
        if (!registered) return;
        if (plugin.getConfig().getBoolean("menu-item.protection.prevent-despawn", true)) {
            if (isMenuItem(event.getEntity().getItemStack())) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onSwapHand(PlayerSwapHandItemsEvent event) {
        if (!registered) return;
        if (isMenuItem(event.getMainHandItem()) || isMenuItem(event.getOffHandItem())) {
            event.setCancelled(true);
        }
    }
}