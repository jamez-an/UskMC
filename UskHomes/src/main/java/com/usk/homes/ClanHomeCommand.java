package com.usk.homes;

import com.usk.clans.ClanPlayer;
import com.usk.clans.api.ClanService;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ClanHomeCommand implements CommandExecutor {

    private final UskHomes plugin;

    public ClanHomeCommand(UskHomes plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Só jogadores podem usar este comando.");
            return true;
        }

        Player player = (Player) sender;

        ClanService cs = Bukkit.getServicesManager().load(ClanService.class);
        if (cs == null) {
            player.sendMessage(ChatColor.RED + "O UskClans não está carregado.");
            return true;
        }

        ClanPlayer cp = cs.getClanPlayer(player);
        if (cp == null || cp.getClanId() == null) {
            player.sendMessage(ChatColor.RED + "Você não está em um clã.");
            return true;
        }

        int num = 1;
        if (args.length > 0) {
            try {
                num = Integer.parseInt(args[0]);
                if (num < 1 || num > 3) {
                    player.sendMessage(ChatColor.RED + "Use: /clanhome <1|2|3> (padrão: 1)");
                    return true;
                }
            } catch (NumberFormatException e) {
                player.sendMessage(ChatColor.RED + "Use: /clanhome <1|2|3> (padrão: 1)");
                return true;
            }
        }

        Location loc = cs.getClanHomeLocation(cp.getClanId(), num);
        if (loc == null) {
            player.sendMessage(ChatColor.RED + "Base do clan #" + num + " não definida.");
            return true;
        }

        plugin.getTeleportManager().teleportWithDelay(player, loc, plugin.getConfig().getInt("teleport-delay", 5));

        return true;
    }
}