package com.usk.breakin.gui;

import com.usk.breakin.UskBreakInPlugin;
import com.usk.breakin.domain.Beacon;
import com.usk.breakin.domain.RaidType;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;

public class RaidEntryGUI {

    public static void open(Player player, Beacon beacon) {
        RaidEntryHolder holder = new RaidEntryHolder(beacon);
        Inventory inv = Bukkit.createInventory(holder, 9, "§8Invadir território?");
        holder.setInventory(inv);

        inv.setItem(2, createItem(Material.LIME_WOOL, "§a§lNÃO INVADIR", "§7Apenas passar pela área."));
        inv.setItem(4, createItem(Material.GOLD_INGOT, "§6§lINVADIR (Roubar)", "§7Quebrar/bloquear até o limite."));
        inv.setItem(6, createItem(Material.TNT, "§c§lINVADIR (Griefar)", "§7Destruir o beacon e tudo ao redor."));

        player.openInventory(inv);
    }

    public static void handleClick(Player player, int slot, Beacon beacon) {
        switch (slot) {
            case 2:
                player.closeInventory();
                player.sendMessage("§7Você optou por não invadir este território.");
                break;
            case 4:
                player.closeInventory();
                startRaid(player, beacon, RaidType.STEAL);
                break;
            case 6:
                player.closeInventory();
                startRaid(player, beacon, RaidType.GRIEF);
                break;
        }
    }

    public static void closeAndNoInvade(Player player) {
        player.closeInventory();
        player.sendMessage("§7Você optou por não invadir este território.");
    }

    private static void startRaid(Player player, Beacon beacon, RaidType type) {
        UskBreakInPlugin plugin = UskBreakInPlugin.getInstance();
        var raid = plugin.getRaidManager().startRaid(beacon.getId(), player.getUniqueId(), type);
        if (raid != null) {
            player.sendMessage("§aVocê declarou um ataque " + (type == RaidType.STEAL ? "para roubar" : "para griefar") + "! Duração: " + (plugin.getConfigManager().getMaxRaidDuration() / 60) + " minutos.");
        } else {
            player.sendMessage("§cNão foi possível iniciar o ataque. Talvez já esteja em andamento ou o território esteja em modo chill.");
        }
    }

    private static ItemStack createItem(Material mat, String name, String... loreLines) {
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
