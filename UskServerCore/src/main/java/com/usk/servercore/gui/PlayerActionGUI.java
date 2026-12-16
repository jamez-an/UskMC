package com.usk.servercore.gui;

import com.usk.servercore.UskServerCore;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.UUID;

public class PlayerActionGUI {

    private final UskServerCore plugin;
    private final UUID targetUuid;

    public PlayerActionGUI(UskServerCore plugin, UUID targetUuid) {
        this.plugin = plugin;
        this.targetUuid = targetUuid;
    }

    public void open(Player viewer) {
        Player target = plugin.getServer().getPlayer(targetUuid);
        String name = target != null ? target.getName() : plugin.getPlayerManager().getPlayerName(targetUuid);

        MenuHolder holder = new MenuHolder(plugin, "player_action", targetUuid);
        Inventory inv = Bukkit.createInventory(holder, 27, "§8Gerenciar: §e" + name);
        holder.setInventory(inv);

        inv.setItem(10, MainMenuGUI.createItem(Material.ENDER_PEARL, "§aTeleportar Até", "§7TP até o jogador"));
        inv.setItem(12, MainMenuGUI.createItem(Material.COMPASS, "§aTrazer Aqui", "§7TP do jogador até você"));
        inv.setItem(14, MainMenuGUI.createItem(Material.CHEST, "§aVer Inventário", "§7InvSee++: Visualizar inventário"));
        inv.setItem(15, MainMenuGUI.createItem(Material.ENDER_CHEST, "§aVer Ender Chest", "§7CustomEnderChest: Visualizar ender chest"));
        inv.setItem(16, MainMenuGUI.createItem(Material.GRASS_BLOCK, "§aAlterar Gamemode"));
        inv.setItem(19, MainMenuGUI.createItem(Material.ANVIL, "§cPunições", "§7Kick, Ban, Jail, Mute, Warn"));
        inv.setItem(20, MainMenuGUI.createItem(Material.ENDER_EYE, "§eVanish", "§7Alternar vanish do jogador"));
        inv.setItem(22, MainMenuGUI.createItem(Material.BARRIER, "§cBack", "§7Back to player list"));

        MainMenuGUI.fillEmpty(inv);
        viewer.openInventory(inv);
        plugin.getGuiManager().registerOpenMenu(viewer.getUniqueId(), "player_action");
    }
}
