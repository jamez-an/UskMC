package com.usk.servercore.commands;

import com.usk.servercore.UskServerCore;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ServerCoreCommand implements CommandExecutor {

    private final UskServerCore plugin;

    public ServerCoreCommand(UskServerCore plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("This command is for players only.");
            return true;
        }

        Player player = (Player) sender;

        if (args.length == 0) {
            plugin.getGuiManager().openMainMenu(player);
            return true;
        }

        if (args[0].equalsIgnoreCase("reload") && player.hasPermission("servercore.admin")) {
            plugin.getConfigManager().load();
            player.sendMessage(ChatColor.GREEN + "Configurações recarregadas.");
        } else {
            player.sendMessage(ChatColor.RED + "Subcomando desconhecido. Use /servercore");
        }

        return true;
    }
}
