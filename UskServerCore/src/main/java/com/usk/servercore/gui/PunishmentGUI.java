package com.usk.servercore.gui;

import com.usk.servercore.UskServerCore;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.UUID;

public class PunishmentGUI {

    private final UskServerCore plugin;
    private final UUID targetUuid;

    public PunishmentGUI(UskServerCore plugin, UUID targetUuid) {
        this.plugin = plugin;
        this.targetUuid = targetUuid;
    }

    public void open(Player viewer) {
        String name = plugin.getPlayerManager().getPlayerName(targetUuid);

        MenuHolder holder = new MenuHolder(plugin, "punishment", targetUuid);
        Inventory inv = Bukkit.createInventory(holder, 45, "§8Punições: §e" + name);
        holder.setInventory(inv);

        inv.setItem(10, MainMenuGUI.createItem(Material.IRON_DOOR, "§cKick", "§7Kickar o jogador"));
        inv.setItem(12, MainMenuGUI.createItem(Material.RED_CONCRETE, "§4Ban", "§7Banir permanentemente"));
        inv.setItem(14, MainMenuGUI.createItem(Material.ORANGE_CONCRETE, "§6Tempban 1h", "§7Banir por 1 hora"));
        inv.setItem(16, MainMenuGUI.createItem(Material.YELLOW_CONCRETE, "§6Tempban 1d", "§7Banir por 1 dia"));
        inv.setItem(19, MainMenuGUI.createItem(Material.IRON_BARS, "§8Jail", "§7Prender o jogador"));
        inv.setItem(21, MainMenuGUI.createItem(Material.PAPER, "§aWarn", "§7Advertir o jogador"));
        inv.setItem(23, MainMenuGUI.createItem(Material.BARRIER, "§cMute", "§7Silenciar o jogador"));
        inv.setItem(25, MainMenuGUI.createItem(Material.YELLOW_CONCRETE, "§6TempMute 30min", "§7Mute temporário"));
        inv.setItem(28, MainMenuGUI.createItem(Material.BROWN_CONCRETE, "§6Tempban 7d", "§7Banir por 7 dias"));
        inv.setItem(30, MainMenuGUI.createItem(Material.YELLOW_CONCRETE, "§6TempMute 1d", "§7Mute por 1 dia"));
        inv.setItem(32, MainMenuGUI.createItem(Material.LIME_CONCRETE, "§aUnban", "§7Desbanir o jogador"));
        inv.setItem(34, MainMenuGUI.createItem(Material.LIME_CONCRETE, "§aUnmute", "§7Desmutar o jogador"));
        inv.setItem(40, MainMenuGUI.createItem(Material.BARRIER, "§cBack", "§7Back"));

        MainMenuGUI.fillEmpty(inv);
        viewer.openInventory(inv);
        plugin.getGuiManager().registerOpenMenu(viewer.getUniqueId(), "punishment");
    }
}
