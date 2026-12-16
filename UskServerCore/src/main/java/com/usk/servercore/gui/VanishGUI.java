package com.usk.servercore.gui;

import com.usk.servercore.UskServerCore;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

public class VanishGUI {

    private final UskServerCore plugin;

    public VanishGUI(UskServerCore plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        MenuHolder holder = new MenuHolder(plugin, "vanish");
        Inventory inv = Bukkit.createInventory(holder, 27, "§8Vanish");
        holder.setInventory(inv);

        boolean isVanished = plugin.getVanishBridge().isVanished(player.getUniqueId());

        if (isVanished) {
            inv.setItem(13, MainMenuGUI.createItem(Material.ENDER_EYE, "§aVisível",
                    "§7Você está §ainvisível",
                    "§7Clique para ficar §evisível",
                    "§7Invisíveis: §f" + plugin.getVanishBridge().getVanishedCount()));
        } else {
            inv.setItem(13, MainMenuGUI.createItem(Material.ENDER_PEARL, "§7Invisível",
                    "§7Você está §evisível",
                    "§7Clique para ficar §ainvisível",
                    "§7Invisíveis: §f" + plugin.getVanishBridge().getVanishedCount()));
        }

        inv.setItem(22, MainMenuGUI.createItem(Material.BARRIER, "§cBack", "§7Back to main menu"));
        MainMenuGUI.fillEmpty(inv);
        player.openInventory(inv);
        plugin.getGuiManager().registerOpenMenu(player.getUniqueId(), "vanish");
    }
}
