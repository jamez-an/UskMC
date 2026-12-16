package com.usk.assist.commands;

import com.usk.assist.UskAssist;
import com.usk.assist.gui.PlayerListHolder;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class DuelCommand implements CommandExecutor {

    private final UskAssist plugin;

    public DuelCommand(UskAssist plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cApenas jogadores podem usar este comando.");
            return true;
        }
        if (!player.hasPermission("uskassist.use")) {
            return true;
        }

        if (args.length == 0) {
            player.openInventory(new PlayerListHolder(plugin, player, "duel").getInventory());
            return true;
        }

        player.performCommand("duelsoptimised:duel " + String.join(" ", args));
        return true;
    }
}
