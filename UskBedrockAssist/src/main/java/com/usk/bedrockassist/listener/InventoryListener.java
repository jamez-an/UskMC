package com.usk.bedrockassist.listener;

import com.usk.bedrockassist.UskBedrockAssist;
import com.usk.bedrockassist.menu.BedrockMenuItem;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class InventoryListener implements Listener {

    private final UskBedrockAssist plugin;
    private final Set<UUID> bedrockGuiViewers;

    public InventoryListener(UskBedrockAssist plugin) {
        this.plugin = plugin;
        this.bedrockGuiViewers = ConcurrentHashMap.newKeySet();
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        if (!plugin.getFloodgateUtil().isBedrockPlayer(player)) return;

        if (event.getInventory().getHolder() instanceof BedrockInventoryHolder) {
            event.setCancelled(true);

            int slot = event.getRawSlot();
            if (slot < 0 || slot >= event.getInventory().getSize()) return;

            BedrockInventoryHolder holder = (BedrockInventoryHolder) event.getInventory().getHolder();
            String formId = holder.getFormId();

            if (formId != null && !formId.isEmpty()) {
                plugin.getFormManager().openForm(player, formId);
                player.closeInventory();
            }
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        if (!plugin.getFloodgateUtil().isBedrockPlayer(player)) return;

        if (event.getInventory().getHolder() instanceof BedrockInventoryHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        bedrockGuiViewers.remove(player.getUniqueId());
    }

    public boolean isViewingBedrockGui(Player player) {
        return bedrockGuiViewers.contains(player.getUniqueId());
    }

    public static class BedrockInventoryHolder implements org.bukkit.inventory.InventoryHolder {

        private final String formId;
        private final String title;

        public BedrockInventoryHolder(String formId, String title) {
            this.formId = formId;
            this.title = title;
        }

        @Override
        public org.bukkit.inventory.Inventory getInventory() {
            return null;
        }

        public String getFormId() {
            return formId;
        }

        public String getTitle() {
            return title;
        }
    }
}