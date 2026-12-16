package com.usk.servercore.gui;

import com.usk.servercore.UskServerCore;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;

public class PlayerListGUI {

    private final UskServerCore plugin;
    private final String mode;

    public PlayerListGUI(UskServerCore plugin) {
        this(plugin, "");
    }

    public PlayerListGUI(UskServerCore plugin, String mode) {
        this.plugin = plugin;
        this.mode = mode != null ? mode : "";
    }

    public void open(Player viewer) {
        List<Player> onlinePlayers = new ArrayList<>(plugin.getServer().getOnlinePlayers());
        int size = 54;

        String menuId = mode.isEmpty() ? "player_list" : "player_list:" + mode;
        MenuHolder holder = new MenuHolder(plugin, menuId);
        Inventory inv = Bukkit.createInventory(holder, size, "§8Jogadores §7(" + onlinePlayers.size() + ")");
        holder.setInventory(inv);

        String clickMsg;
        switch (mode) {
            case "tp": clickMsg = "§eClique para teleportar"; break;
            case "tphere": clickMsg = "§eClique para trazer"; break;
            case "punish": clickMsg = "§eClique para punir"; break;
            case "invsee": clickMsg = "§eClique para ver inventário"; break;
            case "enderchest": clickMsg = "§eClique para ver ender chest"; break;
            default: clickMsg = "§eClique para gerenciar"; break;
        }

        int slot = 0;
        for (Player player : onlinePlayers) {
            if (slot >= 45) break;

            boolean vanished = plugin.getVanishBridge().isVanished(player.getUniqueId());
            if (vanished && !viewer.hasPermission("servercore.vanish.see")) continue;

            ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) skull.getItemMeta();
            if (meta != null) {
                meta.setOwningPlayer(player);
                meta.setDisplayName((vanished ? "§7[VANISH] " : "§a") + player.getName());
                List<String> lore = new ArrayList<>();
                lore.add("§7UUID: " + player.getUniqueId());
                lore.add("§7Mundo: §f" + player.getWorld().getName());
                lore.add("§7Gamemode: §f" + player.getGameMode().name());
                if (plugin.getEconomyManager().isAvailable()) {
                    lore.add("§7Saldo: §f" + plugin.getEconomyManager().format(plugin.getEconomyManager().getBalance(player.getUniqueId())));
                }
                lore.add("§7Ping: §f" + player.getPing() + "ms");
                lore.add("");
                lore.add(clickMsg);
                meta.setLore(lore);
                skull.setItemMeta(meta);
            }
            inv.setItem(slot, skull);
            slot++;
        }

        inv.setItem(49, MainMenuGUI.createItem(Material.BARRIER, "§cBack", "§7Back to main menu"));
        MainMenuGUI.fillEmpty(inv);
        viewer.openInventory(inv);
        plugin.getGuiManager().registerOpenMenu(viewer.getUniqueId(), menuId);
    }
}
