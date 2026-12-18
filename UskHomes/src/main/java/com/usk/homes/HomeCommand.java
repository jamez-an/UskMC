package com.usk.homes;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class HomeCommand implements CommandExecutor, TabCompleter {

    private final UskHomes plugin;

    public HomeCommand(UskHomes plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Só jogadores podem usar este comando.");
            return true;
        }

        Player player = (Player) sender;

        if (args.length == 0) {
            plugin.getHomeGUI().openGUI(player);
            return true;
        }

        String name = String.join(" ", args);

        Home home = plugin.getHomeManager().getHome(player.getUniqueId(), name);
        if (home == null) {
            player.sendMessage(ChatColor.RED + "Home '" + name + "' não encontrada. Veja suas homes com /homes.");
            return true;
        }

        Location loc = home.getLocation();
        if (loc == null) {
            player.sendMessage(ChatColor.RED + "O mundo dessa home não está mais disponível.");
            return true;
        }

        plugin.getTeleportManager().teleportWithDelay(player, loc, plugin.getConfig().getInt("teleport-delay", 5));

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player) || args.length != 1) return List.of();

        return plugin.getHomeManager().getPlayerHomes(player.getUniqueId()).keySet().stream()
                .filter(name -> name.toLowerCase().startsWith(args[0].toLowerCase()))
                .toList();
    }
}
