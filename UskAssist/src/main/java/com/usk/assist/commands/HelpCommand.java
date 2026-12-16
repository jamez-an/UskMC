package com.usk.assist.commands;

import com.usk.assist.UskAssist;
import com.usk.assist.gui.MenuHolder;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class HelpCommand implements CommandExecutor {

    private final UskAssist plugin;

    public HelpCommand(UskAssist plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cApenas jogadores podem usar este comando.");
            return true;
        }

        if (!player.hasPermission("uskassist.use")) {
            player.sendMessage("§cSem permissão.");
            return true;
        }

        MenuHolder.openMenu(plugin, player, "help");
        return true;
    }
}
