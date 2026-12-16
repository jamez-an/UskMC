package com.usk.breakin.commands;

import com.usk.breakin.UskBreakInPlugin;
import com.usk.breakin.domain.Beacon;
import com.usk.breakin.domain.Raid;
import com.usk.breakin.domain.RaidType;
import com.usk.breakin.gui.BeaconPurchaseGUI;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class BreakInCommand implements CommandExecutor, TabCompleter {

    private final UskBreakInPlugin plugin;

    public BreakInCommand(UskBreakInPlugin plugin) {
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
            sendHelp(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "beacon":
                handleBeaconCommand(player, args);
                break;
            case "raid":
                handleRaidCommand(player, args);
                break;
            case "stats":
                player.sendMessage("Stats coming soon.");
                break;
            case "reload":
                if (player.hasPermission("breakin.admin")) {
                    plugin.reloadConfig();
                    player.sendMessage(ChatColor.GREEN + "Configuration reloaded.");
                } else {
                    player.sendMessage(ChatColor.RED + "No permission.");
                }
                break;
            default:
                sendHelp(player);
                break;
        }

        return true;
    }

    private void handleBeaconCommand(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "Usage: /breakin beacon <get|locate|boundaries>");
            return;
        }

        switch (args[1].toLowerCase()) {
            case "get":
                new BeaconPurchaseGUI(plugin, player).open();
                break;

            case "locate":
                boolean found = false;
                for (Beacon beacon : plugin.getBeaconManager().getAllBeacons()) {
                    if (beacon.getOwnerUuid().equals(player.getUniqueId())) {
                        org.bukkit.Location loc = beacon.getLocation();
                        player.sendMessage(ChatColor.AQUA + "Your beacon is located at: " + loc.getWorld().getName() + " -> X: " + loc.getBlockX() + ", Y: " + loc.getBlockY() + ", Z: " + loc.getBlockZ());
                        found = true;
                    }
                }
                if (!found) {
                    player.sendMessage(ChatColor.RED + "You do not own any beacons.");
                }
                break;

            case "boundaries":
                Beacon target = plugin.getBeaconManager().getBeaconAt(player.getLocation());
                if (target != null) {
                    plugin.getBeaconManager().showBoundaries(player, target);
                } else {
                    for (Beacon b : plugin.getBeaconManager().getAllBeacons()) {
                        if (b.getOwnerUuid().equals(player.getUniqueId())) {
                            plugin.getBeaconManager().showBoundaries(player, b);
                            return;
                        }
                    }
                    player.sendMessage(ChatColor.RED + "You are not inside any beacon territory and do not own a beacon.");
                }
                break;

            default:
                player.sendMessage(ChatColor.RED + "Usage: /breakin beacon <get|locate|boundaries>");
        }
    }

    private void handleRaidCommand(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "Usage: /breakin raid <steal|grief>");
            return;
        }

        Beacon targetBeacon = plugin.getBeaconManager().getBeaconAt(player.getLocation());
        if (targetBeacon == null) {
            player.sendMessage(ChatColor.RED + "You must be inside a beacon territory to start a raid.");
            return;
        }

        if (targetBeacon.getOwnerUuid().equals(player.getUniqueId())) {
            player.sendMessage(ChatColor.RED + "You cannot raid your own beacon.");
            return;
        }

        if (targetBeacon.isInChill()) {
            long remaining = targetBeacon.getChillRemaining() / 1000;
            player.sendMessage(ChatColor.RED + "This territory is in chill mode. Wait " + (remaining / 60) + "m " + (remaining % 60) + "s.");
            return;
        }

        RaidType type;
        try {
            type = RaidType.valueOf(args[1].toUpperCase());
        } catch (IllegalArgumentException e) {
            player.sendMessage(ChatColor.RED + "Invalid raid type. Use STEAL or GRIEF.");
            return;
        }

        Raid raid = plugin.getRaidManager().startRaid(targetBeacon.getId(), player.getUniqueId(), type);
        if (raid == null) {
            player.sendMessage(ChatColor.RED + "This territory is already being raided!");
            return;
        }

        if (plugin.getClanProvider().hasClan(player.getUniqueId()) &&
            plugin.getClanProvider().hasClan(targetBeacon.getOwnerUuid())) {
            boolean rivalrySet = plugin.getClanProvider().setRivalryOnRaid(player.getUniqueId(), targetBeacon.getOwnerUuid());
            if (rivalrySet) {
                player.sendMessage(ChatColor.YELLOW + "Your clans are now rivals!");
            }
        }

        long duration = plugin.getConfigManager().getMaxRaidDuration();
        player.sendMessage(ChatColor.GOLD + "You have declared a " + type.name() + " raid! Duration: " + (duration / 60) + " minutes.");
    }

    private void sendHelp(Player player) {
        player.sendMessage(ChatColor.GOLD + "=== UskBreakIn Commands ===");
        player.sendMessage(ChatColor.YELLOW + "/breakin beacon get" + ChatColor.WHITE + " - Buy a beacon ($10,000)");
        player.sendMessage(ChatColor.YELLOW + "/breakin beacon locate" + ChatColor.WHITE + " - Locate your beacon");
        player.sendMessage(ChatColor.YELLOW + "/breakin beacon boundaries" + ChatColor.WHITE + " - Show territory boundaries");
        player.sendMessage(ChatColor.YELLOW + "/breakin raid <steal|grief>" + ChatColor.WHITE + " - Start a raid");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        if (args.length == 1) {
            completions.add("beacon");
            completions.add("raid");
            completions.add("stats");
            if (sender.hasPermission("breakin.admin")) completions.add("reload");
        } else if (args.length == 2) {
            if (args[0].equalsIgnoreCase("beacon")) {
                completions.add("get");
                completions.add("locate");
                completions.add("boundaries");
            } else if (args[0].equalsIgnoreCase("raid")) {
                completions.add("steal");
                completions.add("grief");
            }
        }
        return completions;
    }
}
