package com.usk.breakin.gui;

import com.usk.breakin.UskBreakInPlugin;
import com.usk.breakin.domain.Beacon;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

public class GuiListener implements Listener {

    private final UskBreakInPlugin plugin;

    public GuiListener(UskBreakInPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        // Beacon purchase GUI
        if (event.getView().title().equals("§8Comprar Beacon - $10,000")) {
            event.setCancelled(true);
            ItemStack clicked = event.getCurrentItem();
            if (clicked == null || !clicked.hasItemMeta()) return;

            String displayName = clicked.getItemMeta().getDisplayName();

            if (displayName.equals("§a§lCONFIRMAR")) {
                handlePurchaseConfirm(player);
            } else if (displayName.equals("§c§lCANCELAR")) {
                player.closeInventory();
                player.sendMessage("§cCompra cancelada.");
            }
            return;
        }

        // Beacon menu GUI
        if (event.getInventory().getHolder() instanceof BeaconMenuHolder holder) {
            event.setCancelled(true);

            ItemStack clicked = event.getCurrentItem();
            if (clicked == null || !clicked.hasItemMeta()) return;

            String displayName = clicked.getItemMeta().getDisplayName();
            Beacon beacon = holder.getBeacon();

            if (displayName.equals("§aUpgrade Beacon")) {
                handleUpgrade(player, beacon);
            } else if (displayName.contains("Reparar Proteção")) {
                handleRepair(player, beacon);
            } else if (displayName.equals("§bManage Allies")) {
                player.closeInventory();
                plugin.getAllyManager().startAllyPrompt(player, beacon);
            } else if (displayName.equals("§bShow Boundaries") || displayName.equals("§cHide Boundaries")) {
                plugin.getBeaconManager().showBoundaries(player, beacon);
                new BeaconMenu(plugin, beacon).open(player);
            } else if (displayName.equals("§cRemove Beacon")) {
                handleRemove(player, beacon);
            } else if (displayName.equals("§cClose")) {
                player.closeInventory();
            }
        } else if (event.getInventory().getHolder() instanceof RaidEntryHolder holder) {
            event.setCancelled(true);

            int slot = event.getRawSlot();
            if (slot < 0 || slot >= event.getInventory().getSize()) return;

            RaidEntryGUI.handleClick(player, slot, holder.getBeacon());
        }
    }

    private void handlePurchaseConfirm(Player player) {
        double price = plugin.getConfigManager().getBeaconBasePrice();

        if (plugin.getVaultEconomy().getEconomy() == null) {
            player.sendMessage(ChatColor.RED + "Economia não disponível.");
            return;
        }

        if (!plugin.getVaultEconomy().getEconomy().has(player, price)) {
            player.sendMessage(ChatColor.RED + "Você precisa de $" + String.format("%,.0f", price) + " para comprar um beacon.");
            return;
        }

        plugin.getVaultEconomy().getEconomy().withdrawPlayer(player, price);
        sendToDynamicShop(price);

        player.getInventory().addItem(plugin.getBeaconManager().getBeaconItem(plugin));
        player.closeInventory();
        player.sendMessage(ChatColor.GREEN + "Beacon comprado! Coloque-o no chão para ativar a proteção.");
    }

    private void handleRemove(Player player, Beacon beacon) {
        if (beacon.getOwnerUuid().equals(player.getUniqueId())) {
            plugin.getBeaconManager().removeBeacon(beacon.getId());
            beacon.getLocation().getBlock().setType(Material.AIR);
            beacon.getLocation().getWorld().dropItemNaturally(beacon.getLocation(), plugin.getBeaconManager().getBeaconItem(plugin));
            player.sendMessage(ChatColor.GREEN + "Beacon removido.");
            player.closeInventory();
        } else {
            player.sendMessage(ChatColor.RED + "Apenas o dono pode remover o beacon.");
        }
    }

    private void handleRepair(Player player, Beacon beacon) {
        double cost = plugin.getConfigManager().getBeaconRepairCost();

        if (plugin.getVaultEconomy().getEconomy() == null) {
            player.sendMessage(ChatColor.RED + "Economia não disponível.");
            return;
        }

        if (!plugin.getVaultEconomy().getEconomy().has(player, cost)) {
            player.sendMessage(ChatColor.RED + "Você precisa de $" + String.format("%,.0f", cost) + " para reparar a proteção.");
            return;
        }

        plugin.getVaultEconomy().getEconomy().withdrawPlayer(player, cost);
        sendToDynamicShop(cost);

        beacon.setRaidEndTime(0);
        beacon.save();

        player.sendMessage(ChatColor.GREEN + "Proteção reparada! O território agora está seguro.");
        new BeaconMenu(plugin, beacon).open(player);
    }

    private void handleUpgrade(Player player, Beacon beacon) {
        int nextLevel = beacon.getLevel() + 1;
        int maxLevel = plugin.getConfigManager().getMaxBeaconLevel();

        if (nextLevel > maxLevel) {
            player.sendMessage(ChatColor.RED + "Beacon já está no nível máximo (" + maxLevel + ").");
            return;
        }

        double cost = plugin.getConfigManager().getUpgradeCost(nextLevel);
        Map<Material, Integer> requiredItems = plugin.getConfigManager().getRequiredItemsForLevel(nextLevel);

        for (Map.Entry<Material, Integer> entry : requiredItems.entrySet()) {
            if (!player.getInventory().containsAtLeast(new ItemStack(entry.getKey()), entry.getValue())) {
                player.sendMessage(ChatColor.RED + "Você precisa de " + entry.getValue() + "x " + entry.getKey().name() + " para upar para level " + nextLevel + ".");
                return;
            }
        }

        if (plugin.getVaultEconomy().getEconomy() != null) {
            if (!plugin.getVaultEconomy().getEconomy().has(player, cost)) {
                player.sendMessage(ChatColor.RED + "Você precisa de $" + String.format("%,.0f", cost) + " para upar.");
                return;
            }
            plugin.getVaultEconomy().getEconomy().withdrawPlayer(player, cost);
            sendToDynamicShop(cost);
        }

        for (Map.Entry<Material, Integer> entry : requiredItems.entrySet()) {
            player.getInventory().removeItem(new ItemStack(entry.getKey(), entry.getValue()));
        }

        beacon.setLevel(nextLevel);
        beacon.save();
        player.sendMessage(ChatColor.GREEN + "Beacon upado para Level " + nextLevel + "!");
        new BeaconMenu(plugin, beacon).open(player);
    }

    private void sendToDynamicShop(double amount) {
        try {
            org.bukkit.plugin.Plugin ds = org.bukkit.Bukkit.getPluginManager().getPlugin("DynamicShop");
            if (ds != null) {
                Object svc = ds.getClass().getMethod("getShopService").invoke(ds);
                svc.getClass().getMethod("addServerBalance", double.class).invoke(svc, amount);
                svc.getClass().getMethod("save").invoke(svc);
            }
        } catch (Exception ignored) {}
    }
}
