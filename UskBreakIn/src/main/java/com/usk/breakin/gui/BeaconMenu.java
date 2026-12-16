package com.usk.breakin.gui;

import com.usk.breakin.UskBreakInPlugin;
import com.usk.breakin.domain.Beacon;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public class BeaconMenu {

    private final UskBreakInPlugin plugin;
    private final Beacon beacon;
    private final String title = "§8Protection Beacon";

    public BeaconMenu(UskBreakInPlugin plugin, Beacon beacon) {
        this.plugin = plugin;
        this.beacon = beacon;
    }

    public void open(Player player) {
        BeaconMenuHolder holder = new BeaconMenuHolder(beacon);
        Inventory inv = Bukkit.createInventory(holder, 27, title);
        holder.setInventory(inv);

        String status;
        if (beacon.isProtected()) {
            status = "§aProtegido";
        } else if (beacon.isInChill()) {
            long remaining = beacon.getChillRemaining() / 1000;
            status = "§eChill (" + (remaining / 60) + "m " + (remaining % 60) + "s)";
        } else if (beacon.isExposed()) {
            status = "§cExposto - SEM PROTEÇÃO";
        } else {
            status = "§aProtegido";
        }

        inv.setItem(4, createItem(Material.BEACON, "§b§lProtection Beacon",
                "§7Level: §e" + beacon.getLevel(),
                "§7Status: " + status));

        List<String> upgradeLore = new ArrayList<>();
        upgradeLore.add("§7Current Level: §e" + beacon.getLevel());

        int maxLevel = plugin.getConfigManager().getMaxBeaconLevel();
        if (beacon.getLevel() < maxLevel) {
            int nextLevel = beacon.getLevel() + 1;
            upgradeLore.add("§7");
            upgradeLore.add("§e§lRequirements for Level " + nextLevel + ":");
            double cost = plugin.getConfigManager().getUpgradeCost(nextLevel);
            if (cost > 0) {
                upgradeLore.add("§f- §a$" + String.format("%,.0f", cost));
            }
            java.util.Map<org.bukkit.Material, Integer> items = plugin.getConfigManager().getRequiredItemsForLevel(nextLevel);
            for (java.util.Map.Entry<org.bukkit.Material, Integer> entry : items.entrySet()) {
                upgradeLore.add("§f- §b" + entry.getValue() + "x " + entry.getKey().name());
            }
        } else {
            upgradeLore.add("§7");
            upgradeLore.add("§cMaximum level reached.");
        }

        inv.setItem(11, createItem(Material.DIAMOND_SWORD, "§aUpgrade Beacon", upgradeLore.toArray(new String[0])));

        double repairCost = plugin.getConfigManager().getBeaconRepairCost();
        if (beacon.isProtected()) {
            inv.setItem(13, createItem(Material.ANVIL, "§a§lReparar Proteção",
                    "§7Clique para reparar e renovar a proteção.",
                    "§7Custo: §a$" + String.format("%,.0f", repairCost)));
        } else if (beacon.isInChill()) {
            long remaining = beacon.getChillRemaining() / 1000;
            inv.setItem(13, createItem(Material.ANVIL, "§e§lReparar Proteção (CHILL)",
                    "§7Compre a reparação para evitar exposição!",
                    "§7Restam: " + (remaining / 60) + "m " + (remaining % 60) + "s",
                    "§7Custo: §a$" + String.format("%,.0f", repairCost)));
        } else if (beacon.isExposed()) {
            inv.setItem(13, createItem(Material.ANVIL, "§c§lREPARAR PROTEÇÃO",
                    "§4§lTERRITÓRIO EXPOSTO!",
                    "§7Compre a reparação para restaurar a proteção.",
                    "§7Custo: §a$" + String.format("%,.0f", repairCost)));
        }

        inv.setItem(15, createItem(Material.BARRIER, "§cRemove Beacon", "§7Click to destroy the beacon."));
        inv.setItem(22, createItem(Material.PLAYER_HEAD, "§bManage Allies", "§7Click to add or remove allies."));
        boolean showing = plugin.getBeaconManager().isShowingBoundaries(player.getUniqueId());
        inv.setItem(16, createItem(Material.COMPASS, showing ? "§cHide Boundaries" : "§bShow Boundaries",
                showing ? "§7Click to hide territory boundaries." : "§7Show territory limits with particles."));

        inv.setItem(26, createItem(Material.OAK_DOOR, "§cClose", "§7Close menu"));

        fillEmpty(inv);
        player.openInventory(inv);
    }

    private ItemStack createItem(Material mat, String name, String... loreLines) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            List<String> lore = new ArrayList<>();
            for (String line : loreLines) {
                lore.add(line);
            }
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private void fillEmpty(Inventory inv) {
        ItemStack fill = createItem(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < inv.getSize(); i++) {
            if (inv.getItem(i) == null || inv.getItem(i).getType() == Material.AIR) {
                inv.setItem(i, fill);
            }
        }
    }
}
