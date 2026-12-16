package com.usk.homes;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class SetHomeCommand implements CommandExecutor {

    private final UskHomes plugin;

    public SetHomeCommand(UskHomes plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Only players can use this command.");
            return true;
        }

        Player player = (Player) sender;
        String name = (args.length > 0) ? String.join(" ", args) : "home";

        int homeCount = plugin.getHomeManager().getPlayerHomes(player.getUniqueId()).size();
        int maxHomes = plugin.getHomeManager().getMaxHomes(player);
        if (homeCount >= maxHomes) {
            player.sendMessage(ChatColor.RED + "You have reached the maximum number of homes (" + maxHomes + ").");
            return true;
        }

        if (homeCount >= 3) {
            double cost = plugin.getConfig().getDouble("sethome-cost", 500.0);
            if (plugin.getVaultManager().getEconomy() != null && cost > 0) {
                if (!plugin.getVaultManager().getEconomy().has(player, cost)) {
                    player.sendMessage(ChatColor.RED + "You don't have enough money to set a home. Cost: $" + cost);
                    return true;
                }
                plugin.getVaultManager().getEconomy().withdrawPlayer(player, cost);
            }
        }

        plugin.getHomeManager().setHome(player.getUniqueId(), name, player.getLocation());
        player.sendMessage(ChatColor.GREEN + "Home '" + name + "' set successfully!");

        return true;
    }
}
