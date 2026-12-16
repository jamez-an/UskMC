package com.usk.homes;

import com.usk.clans.Clan;
import com.usk.clans.ClanPlayer;
import com.usk.clans.Role;
import com.usk.clans.api.ClanService;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class SetClanHomeCommand implements CommandExecutor {

    private final UskHomes plugin;

    public SetClanHomeCommand(UskHomes plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Only players can use this command.");
            return true;
        }

        Player player = (Player) sender;

        ClanService cs = Bukkit.getServicesManager().load(ClanService.class);
        if (cs == null) {
            player.sendMessage(ChatColor.RED + "UskClans is not loaded.");
            return true;
        }

        ClanPlayer cp = cs.getClanPlayer(player);
        if (cp == null || cp.getClanId() == null) {
            player.sendMessage(ChatColor.RED + "You are not in a clan.");
            return true;
        }

        if (!cp.getRole().isAtLeast(Role.CO_LEADER)) {
            player.sendMessage(ChatColor.RED + "Only Co-Leaders and Owners can set the clan home.");
            return true;
        }

        int num = 1;
        if (args.length > 0) {
            try {
                num = Integer.parseInt(args[0]);
                if (num < 1 || num > 3) {
                    player.sendMessage(ChatColor.RED + "Use: /setclanhome <1|2|3> (default: 1)");
                    return true;
                }
            } catch (NumberFormatException e) {
                player.sendMessage(ChatColor.RED + "Use: /setclanhome <1|2|3> (default: 1)");
                return true;
            }
        }

        double cost = plugin.getConfig().getDouble("clanhome-cost", 2000.0);
        if (plugin.getVaultManager().getEconomy() != null && cost > 0) {
            Clan clan = cs.getClan(cp.getClanId());
            if (clan != null && clan.getBankBalance() >= cost) {
                cs.withdraw(cp.getClanId(), cost);
                player.sendMessage(ChatColor.YELLOW + "Pago $" + cost + " do banco do clan.");
            } else {
                player.sendMessage(ChatColor.RED + "Banco do clan sem fundos. Custo: $" + cost);
                return true;
            }
        }

        cs.setClanHome(cp.getClanId(), num, player.getLocation());
        player.sendMessage(ChatColor.GREEN + "Base do clan #" + num + " definida com sucesso!");

        return true;
    }
}