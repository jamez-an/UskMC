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
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Só jogadores podem usar este comando.");
            return true;
        }

        String name = (args.length > 0) ? String.join(" ", args) : "home";
        if (!HomeManager.nomeValido(name)) {
            player.sendMessage(ChatColor.RED + "Nome inválido. Use até 24 letras, números, espaço, _ ou -.");
            return true;
        }

        if (plugin.getConfig().getStringList("homes.mundos-bloqueados").stream()
                .anyMatch(m -> m.equalsIgnoreCase(player.getWorld().getName()))) {
            player.sendMessage(ChatColor.RED + "Você não pode definir uma home neste mundo.");
            return true;
        }

        boolean existe = plugin.getHomeManager().getHome(player.getUniqueId(), name) != null;
        int homeCount = plugin.getHomeManager().getPlayerHomes(player.getUniqueId()).size();
        int maxHomes = plugin.getHomeManager().getMaxHomes(player);
        // trocar o lugar de uma home que já existe não conta como home nova
        if (!existe && homeCount >= maxHomes) {
            player.sendMessage(ChatColor.RED + "Você atingiu o limite de homes (" + maxHomes + "). Apague uma com /delhome.");
            return true;
        }

        if (!existe && homeCount >= 3) {
            double cost = plugin.getConfig().getDouble("sethome-cost", 500.0);
            var eco = plugin.getVaultManager().getEconomy();
            if (eco != null && cost > 0) {
                if (!eco.has(player, cost)) {
                    player.sendMessage(ChatColor.RED + "Você precisa de $" + cost + " para definir mais uma home.");
                    return true;
                }
                if (!eco.withdrawPlayer(player, cost).transactionSuccess()) {
                    player.sendMessage(ChatColor.RED + "Não consegui cobrar o valor da home. Tente de novo.");
                    return true;
                }
                player.sendMessage(ChatColor.YELLOW + "Foram cobrados $" + cost + ".");
            }
        }

        plugin.getHomeManager().setHome(player.getUniqueId(), name, player.getLocation());
        player.sendMessage(ChatColor.GREEN + (existe ? "Home '" + name + "' movida para cá!" : "Home '" + name + "' definida!"));

        return true;
    }
}
