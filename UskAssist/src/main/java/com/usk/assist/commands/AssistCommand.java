package com.usk.assist.commands;

import com.usk.assist.UskAssist;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class AssistCommand implements CommandExecutor {

    private final UskAssist plugin;

    public AssistCommand(UskAssist plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Apenas jogadores podem usar este comando!");
            return true;
        }

        if (!player.hasPermission("uskassist.use")) {
            player.sendMessage(plugin.getConfigManager().getUniversalNoPermissionMessage());
            return true;
        }

        if (!plugin.getConfigManager().isUniversalEnabled()) {
            player.sendMessage(plugin.getConfigManager().getUniversalDisabledMessage());
            return true;
        }

        if (!plugin.getConfigManager().isMenuItemEnabled()) {
            player.sendMessage(plugin.getConfigManager().getUniversalDisabledMessage());
            return true;
        }

        player.getInventory().remove(plugin.createMenuItem(player));
        plugin.giveMenuItem(player);
        player.sendMessage(plugin.getConfigManager().getUniversalGiveMessage());
        return true;
    }
}