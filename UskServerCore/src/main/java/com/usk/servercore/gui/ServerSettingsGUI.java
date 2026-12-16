package com.usk.servercore.gui;

import com.usk.servercore.UskServerCore;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

public class ServerSettingsGUI {

    private final UskServerCore plugin;

    public ServerSettingsGUI(UskServerCore plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        MenuHolder holder = new MenuHolder(plugin, "server_settings");
        String worldName = player.getWorld().getName();
        Inventory inv = Bukkit.createInventory(holder, 54, "§8Configurações §7- " + worldName);
        holder.setInventory(inv);

        inv.setItem(10, MainMenuGUI.createItem(Material.RED_BED,
                "§aPorcentagem de Sono",
                "§7Atual: §f" + plugin.getConfigManager().getSleepPercentage() + "%",
                "§7Clique para alterar"));

        inv.setItem(12, MainMenuGUI.createItem(Material.CLOCK,
                "§aHorário - Dia",
                "§7Definir horário para dia"));

        inv.setItem(14, MainMenuGUI.createItem(Material.CLOCK,
                "§9Horário - Noite",
                "§7Definir horário para noite"));

        inv.setItem(16, MainMenuGUI.createItem(Material.LIGHT_BLUE_CONCRETE,
                "§aClima Ensolarado",
                "§7Definir clima para limpo"));

        inv.setItem(28, MainMenuGUI.createItem(Material.GRAY_CONCRETE,
                "§aClima Chuvoso (Tempestade)",
                "§7Definir clima para tempestade"));

        inv.setItem(49, MainMenuGUI.createItem(Material.BARRIER, "§cBack", "§7Back to main menu"));
        MainMenuGUI.fillEmpty(inv);
        player.openInventory(inv);
        plugin.getGuiManager().registerOpenMenu(player.getUniqueId(), "server_settings");
    }
}
