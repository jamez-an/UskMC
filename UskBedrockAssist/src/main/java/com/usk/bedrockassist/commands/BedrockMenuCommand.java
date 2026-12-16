package com.usk.bedrockassist.commands;

import com.usk.bedrockassist.UskBedrockAssist;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class BedrockMenuCommand implements CommandExecutor {

    private final UskBedrockAssist plugin;

    public BedrockMenuCommand(UskBedrockAssist plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("Apenas jogadores podem usar este comando!");
            return true;
        }

        Player player = (Player) sender;

        // Ensure the player has the menu item
        if (plugin.getConfigManager().isMenuItemEnabled() && plugin.getBedrockMenuItem().isRegistered()) {
            plugin.getBedrockMenuItem().giveMenuItem(player);
        }

        // Open main menu form
        plugin.getFormManager().openForm(player, "main");

        return true;
    }
}