package com.usk.assist.gui;

import com.usk.assist.UskAssist;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

public class PlayerListHolder implements InventoryHolder {

    private final Inventory inventory;
    private final String commandType;

    public PlayerListHolder(UskAssist plugin, Player viewer, String commandType) {
        this.commandType = commandType;
        String title = commandType.equalsIgnoreCase("tpahere")
            ? "§5§lTPAHere - Escolha um jogador"
            : commandType.equalsIgnoreCase("duel")
                ? "§c§lDuel - Escolha um jogador"
                : "§d§lTPA - Escolha um jogador";
        this.inventory = Bukkit.createInventory(this, 54, title);
        populate(plugin, viewer);
    }

    private void populate(UskAssist plugin, Player viewer) {
        ItemStack filler = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        var meta = filler.getItemMeta();
        if (meta != null) meta.setDisplayName(" ");
        filler.setItemMeta(meta);
        for (int i = 0; i < 54; i++) {
            inventory.setItem(i, filler);
        }

        inventory.setItem(49, createBackItem());

        int slot = 0;
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.equals(viewer) || slot >= 45) continue;

            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta skull = (SkullMeta) head.getItemMeta();
            if (skull != null) {
                skull.setOwningPlayer(online);
                skull.setDisplayName(ChatColor.GREEN + online.getName());
                skull.setLore(java.util.Arrays.asList(
                    ChatColor.GRAY + "Clique para " + (commandType.equals("tpahere") ? "chamar" : "teleportar"),
                    ChatColor.GRAY + online.getName()
                ));
                head.setItemMeta(skull);
            }
            inventory.setItem(slot++, head);
        }
    }

    private ItemStack createBackItem() {
        ItemStack item = new ItemStack(Material.ARROW);
        var meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.RED + "Voltar");
        }
        item.setItemMeta(meta);
        return item;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public String getCommandType() {
        return commandType;
    }
}
