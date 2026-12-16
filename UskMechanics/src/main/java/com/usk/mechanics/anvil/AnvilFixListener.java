package com.usk.mechanics.anvil;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Map;

public class AnvilFixListener implements Listener {

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        capEnchants(event.getResult());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onClickAnvilResult(InventoryClickEvent event) {
        if (event.getInventory().getType() != InventoryType.ANVIL) return;
        if (event.getRawSlot() != 2) return;
        if (!(event.getWhoClicked() instanceof Player)) return;

        event.setCurrentItem(capEnchants(event.getCurrentItem()));
    }

    private ItemStack capEnchants(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) return item;

        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        boolean changed = false;
        Map<Enchantment, Integer> enchants = meta.getEnchants();
        if (enchants.isEmpty()) return item;

        for (Map.Entry<Enchantment, Integer> entry : enchants.entrySet()) {
            int max = entry.getKey().getMaxLevel();
            if (entry.getValue() > max) {
                meta.removeEnchant(entry.getKey());
                meta.addEnchant(entry.getKey(), max, true);
                changed = true;
            }
        }

        if (changed) {
            item.setItemMeta(meta);
        }
        return item;
    }
}
