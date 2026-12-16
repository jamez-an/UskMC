package com.usk.assist.listener;

import com.usk.assist.UskAssist;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.ItemDespawnEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

public class ItemListener implements Listener {

    private final UskAssist plugin;

    public ItemListener(UskAssist plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (!plugin.getConfigManager().isMenuItemEnabled()) return;
        if (!isMenuItem(event.getItem())) return;

        if (event.getAction() == org.bukkit.event.block.Action.RIGHT_CLICK_AIR ||
            event.getAction() == org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) {
            event.setCancelled(true);
            com.usk.assist.gui.MenuHolder.openMenu(plugin, event.getPlayer(), "main");
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (!plugin.getConfigManager().isMenuItemEnabled()) return;
        if (plugin.getConfig().getBoolean("menu-item.protection.prevent-drop", true)) {
            if (isMenuItem(event.getItemDrop().getItemStack())) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!plugin.getConfigManager().isMenuItemEnabled()) return;
        if (!(event.getWhoClicked() instanceof Player)) return;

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
        if (!plugin.getConfigManager().isMenuItemEnabled()) return;
        if (plugin.getConfig().getBoolean("menu-item.protection.prevent-place", true)) {
            if (isMenuItem(event.getItemInHand())) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        if (!plugin.getConfigManager().isMenuItemEnabled()) return;
        event.getDrops().removeIf(this::isMenuItem);
    }

    @EventHandler
    public void onDespawn(ItemDespawnEvent event) {
        if (!plugin.getConfigManager().isMenuItemEnabled()) return;
        if (plugin.getConfig().getBoolean("menu-item.protection.prevent-despawn", true)) {
            if (isMenuItem(event.getEntity().getItemStack())) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onSwapHand(PlayerSwapHandItemsEvent event) {
        if (!plugin.getConfigManager().isMenuItemEnabled()) return;
        if (isMenuItem(event.getMainHandItem()) || isMenuItem(event.getOffHandItem())) {
            event.setCancelled(true);
        }
    }

    private boolean isMenuItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(
            new NamespacedKey(plugin, "menu_item"),
            PersistentDataType.BYTE
        );
    }
}