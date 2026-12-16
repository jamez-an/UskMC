package com.usk.assist.commands;

import com.usk.assist.UskAssist;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class UskAssistCommand implements CommandExecutor, TabCompleter {

    private final UskAssist plugin;

    public UskAssistCommand(UskAssist plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§6UskAssist v" + plugin.getDescription().getVersion());
            sender.sendMessage("§7Jogadores online: " + plugin.getServer().getOnlinePlayers().size());
            return true;
        }

        if (!player.hasPermission("uskassist.admin")) {
            player.sendMessage(ChatColor.RED + "Sem permissao.");
            return true;
        }

        if (args.length == 0) {
            sendHelp(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "reload":
                plugin.reloadConfig();
                plugin.getMenuConfig().load();
                plugin.getConfigManager().load();
                player.sendMessage(ChatColor.GREEN + "Configuracoes recarregadas!");
                break;

            case "menu":
                com.usk.assist.gui.MenuHolder.openMenu(plugin, player, "main");
                break;

            case "stats":
                player.sendMessage(ChatColor.GOLD + "=== Estatisticas ===");
                player.sendMessage(ChatColor.YELLOW + "Total online: " + ChatColor.WHITE + plugin.getServer().getOnlinePlayers().size());
                player.sendMessage(ChatColor.YELLOW + "Java: " + ChatColor.WHITE + plugin.getPlaceholderUtil().getJavaOnline());
                player.sendMessage(ChatColor.YELLOW + "Bedrock: " + ChatColor.WHITE + plugin.getPlaceholderUtil().getBedrockOnline());
                break;

            case "version":
                player.sendMessage(ChatColor.GOLD + "UskAssist v" + plugin.getDescription().getVersion());
                player.sendMessage(ChatColor.GRAY + "Inventory GUI Menu System for Java Players");
                break;

            default:
                sendHelp(player);
                break;
        }

        return true;
    }

    private void sendHelp(Player player) {
        player.sendMessage(ChatColor.GOLD + "=== UskAssist Admin ===");
        player.sendMessage(ChatColor.YELLOW + "/uskassist reload" + ChatColor.WHITE + " - Recarregar configs");
        player.sendMessage(ChatColor.YELLOW + "/uskassist menu" + ChatColor.WHITE + " - Abrir menu principal");
        player.sendMessage(ChatColor.YELLOW + "/uskassist stats" + ChatColor.WHITE + " - Ver estatisticas");
        player.sendMessage(ChatColor.YELLOW + "/uskassist version" + ChatColor.WHITE + " - Ver versao");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        if (args.length == 1) {
            completions.add("reload");
            completions.add("menu");
            completions.add("stats");
            completions.add("version");
        }
        return completions;
    }
}