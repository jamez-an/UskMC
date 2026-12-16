package com.usk.homes;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;

public class DelHomeCommand implements CommandExecutor, TabCompleter {

    private final UskHomes plugin;

    public DelHomeCommand(UskHomes plugin) {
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

        Home home = plugin.getHomeManager().getHome(player.getUniqueId(), name);
        if (home == null) {
            player.sendMessage(ChatColor.RED + "Home '" + name + "' not found.");
            return true;
        }

        plugin.getHomeManager().deleteHome(player.getUniqueId(), name);
        player.sendMessage(ChatColor.GREEN + "Home '" + name + "' deleted successfully!");

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player) || args.length == 0) return List.of();

        String partial = String.join(" ", args).toLowerCase();
        return plugin.getHomeManager().getPlayerHomes(player.getUniqueId()).keySet().stream()
                .filter(name -> name.toLowerCase().startsWith(partial))
                .toList();
    }
}
