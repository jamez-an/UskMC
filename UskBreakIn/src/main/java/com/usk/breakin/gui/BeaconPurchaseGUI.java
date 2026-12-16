package com.usk.breakin.gui;

import com.usk.breakin.UskBreakInPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;

public class BeaconPurchaseGUI {

    private final UskBreakInPlugin plugin;
    private final Player player;

    public BeaconPurchaseGUI(UskBreakInPlugin plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
    }

    public void open() {
        Inventory inv = Bukkit.createInventory(null, 9, "§8Comprar Beacon - $10,000");

        // Beacon item showing cost
        ItemStack beaconItem = plugin.getBeaconManager().getBeaconItem(plugin);
        ItemMeta meta = beaconItem.getItemMeta();
        if (meta != null) {
            meta.setLore(Arrays.asList(
                    "§7",
                    "§e§lPreço: §a$10,000",
                    "§7Clique no CONFIRMAR para comprar.",
                    "§7O valor vai para o servidor."
            ));
            beaconItem.setItemMeta(meta);
        }
        inv.setItem(2, beaconItem);

        // Confirm
        inv.setItem(4, createItem(Material.LIME_DYE, "§a§lCONFIRMAR",
                "§7Clique para comprar o beacon por §a$10,000§7.",
                "§7O valor será descontado da sua conta."));

        // Cancel
        inv.setItem(6, createItem(Material.RED_DYE, "§c§lCANCELAR",
                "§7Clique para cancelar a compra."));

        // Fill
        ItemStack fill = createItem(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < 9; i++) {
            if (inv.getItem(i) == null) inv.setItem(i, fill);
        }

        player.openInventory(inv);
    }

    private ItemStack createItem(Material mat, String name, String... loreLines) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(Arrays.asList(loreLines));
            item.setItemMeta(meta);
        }
        return item;
    }
}
