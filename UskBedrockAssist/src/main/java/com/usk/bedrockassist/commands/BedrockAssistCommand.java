package com.usk.bedrockassist.commands;

import com.usk.bedrockassist.UskBedrockAssist;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class BedrockAssistCommand implements CommandExecutor, TabCompleter {

    private final UskBedrockAssist plugin;

    public BedrockAssistCommand(UskBedrockAssist plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§6UskBedrockAssist v" + plugin.getDescription().getVersion());
            sender.sendMessage("§7Jogadores Bedrock online: " + countBedrockPlayers());
            return true;
        }

        Player player = (Player) sender;

        if (!player.hasPermission("uskbedrockassist.admin")) {
            player.sendMessage(ChatColor.RED + "Sem permissão.");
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
                player.sendMessage(ChatColor.GREEN + "Configurações recarregadas!");
                break;

            case "item":
                if (plugin.getBedrockMenuItem().isRegistered()) {
                    plugin.getBedrockMenuItem().unregisterMenuItem();
                    player.sendMessage(ChatColor.YELLOW + "Item desativado.");
                } else {
                    plugin.getBedrockMenuItem().registerMenuItem();
                    player.sendMessage(ChatColor.GREEN + "Item ativado!");
                }
                break;

            case "give":
                if (plugin.getFloodgateUtil().shouldUseForms(player)) {
                    plugin.getBedrockMenuItem().giveMenuItem(player);
                    player.sendMessage(ChatColor.GREEN + "Item do menu recebido!");
                } else {
                    player.sendMessage(ChatColor.RED + "Este comando é apenas para jogadores Bedrock.");
                }
                break;

            case "stats":
                player.sendMessage(ChatColor.GOLD + "=== Estatísticas ===");
                player.sendMessage(ChatColor.YELLOW + "Total online: " + ChatColor.WHITE + plugin.getServer().getOnlinePlayers().size());
                player.sendMessage(ChatColor.YELLOW + "Bedrock: " + ChatColor.WHITE + countBedrockPlayers());
                player.sendMessage(ChatColor.YELLOW + "Java: " + ChatColor.WHITE + (plugin.getServer().getOnlinePlayers().size() - countBedrockPlayers()));
                break;

            case "cache":
                if (args.length > 1 && args[1].equalsIgnoreCase("clear")) {
                    plugin.getFormManager().clearCache();
                    player.sendMessage(ChatColor.GREEN + "Cache limpo!");
                } else {
                    player.sendMessage(ChatColor.YELLOW + "Use: /bedrockassist cache clear");
                }
                break;

            default:
                sendHelp(player);
                break;
        }

        return true;
    }

    private int countBedrockPlayers() {
        int count = 0;
        for (Player p : plugin.getServer().getOnlinePlayers()) {
            if (plugin.getFloodgateUtil().isBedrockPlayer(p)) {
                count++;
            }
        }
        return count;
    }

    private void sendHelp(Player player) {
        player.sendMessage(ChatColor.GOLD + "=== UskBedrockAssist Admin ===");
        player.sendMessage(ChatColor.YELLOW + "/bedrockassist reload" + ChatColor.WHITE + " - Recarregar configs");
        player.sendMessage(ChatColor.YELLOW + "/bedrockassist item" + ChatColor.WHITE + " - Ativar/desativar item global");
        player.sendMessage(ChatColor.YELLOW + "/bedrockassist give" + ChatColor.WHITE + " - Receber o item do menu");
        player.sendMessage(ChatColor.YELLOW + "/bedrockassist stats" + ChatColor.WHITE + " - Ver estatísticas");
        player.sendMessage(ChatColor.YELLOW + "/bedrockassist cache clear" + ChatColor.WHITE + " - Limpar cache");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        if (args.length == 1) {
            completions.add("reload");
            completions.add("item");
            completions.add("give");
            completions.add("stats");
            completions.add("cache");
        } else if (args.length == 2 && args[0].equalsIgnoreCase("cache")) {
            completions.add("clear");
        }
        return completions;
    }
}