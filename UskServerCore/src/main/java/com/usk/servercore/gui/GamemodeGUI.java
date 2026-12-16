package com.usk.servercore.gui;

import com.usk.servercore.UskServerCore;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

public class GamemodeGUI {

    private final UskServerCore plugin;

    public GamemodeGUI(UskServerCore plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        MenuHolder holder = new MenuHolder(plugin, "gamemode");
        Inventory inv = Bukkit.createInventory(holder, 27, "§8Selecionar Gamemode");
        holder.setInventory(inv);

        GameMode current = player.getGameMode();

        inv.setItem(10, MainMenuGUI.createItem(
                Material.IRON_SWORD,
                (current == GameMode.SURVIVAL ? "§a✔ " : "§7") + "Survival",
                "§7Modo sobrevivência"
        ));
        inv.setItem(12, MainMenuGUI.createItem(
                Material.GOLDEN_APPLE,
                (current == GameMode.CREATIVE ? "§a✔ " : "§7") + "Creative",
                "§7Modo criativo"
        ));
        inv.setItem(14, MainMenuGUI.createItem(
                Material.EXPERIENCE_BOTTLE,
                (current == GameMode.ADVENTURE ? "§a✔ " : "§7") + "Adventure",
                "§7Modo aventura"
        ));
        inv.setItem(16, MainMenuGUI.createItem(
                Material.ENDER_EYE,
                (current == GameMode.SPECTATOR ? "§a✔ " : "§7") + "Spectator",
                "§7Modo espectador"
        ));
        inv.setItem(22, MainMenuGUI.createItem(Material.BARRIER, "§cBack", "§7Back to main menu"));

        MainMenuGUI.fillEmpty(inv);
        player.openInventory(inv);
        plugin.getGuiManager().registerOpenMenu(player.getUniqueId(), "gamemode");
    }
}
