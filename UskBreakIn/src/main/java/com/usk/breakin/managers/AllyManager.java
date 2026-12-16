package com.usk.breakin.managers;

import com.usk.breakin.UskBreakInPlugin;
import com.usk.breakin.domain.Beacon;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class AllyManager implements Listener {
    private final UskBreakInPlugin plugin;
    private final Map<UUID, UUID> pendingAllyPrompts = new HashMap<>();

    public AllyManager(UskBreakInPlugin plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    public void startAllyPrompt(Player player, Beacon beacon) {
        pendingAllyPrompts.put(player.getUniqueId(), beacon.getId());
        player.sendMessage(ChatColor.AQUA + "Please type the name of the player you wish to add/remove as an ally in chat.");
        player.sendMessage(ChatColor.GRAY + "Type 'cancel' to cancel.");
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        if (pendingAllyPrompts.containsKey(player.getUniqueId())) {
            event.setCancelled(true);
            String message = event.getMessage().trim();
            UUID beaconId = pendingAllyPrompts.remove(player.getUniqueId());

            if (message.equalsIgnoreCase("cancel")) {
                player.sendMessage(ChatColor.RED + "Ally management cancelled.");
                return;
            }

            Beacon beacon = plugin.getBeaconManager().getBeacon(beaconId);
            if (beacon == null) {
                player.sendMessage(ChatColor.RED + "Beacon no longer exists.");
                return;
            }

            // Must execute Bukkit API calls on main thread
            Bukkit.getScheduler().runTask(plugin, () -> {
                Player target = Bukkit.getPlayer(message);
                if (target == null) {
                    // We could also check offline players, but for simplicity we require them to be online to add
                    player.sendMessage(ChatColor.RED + "Player '" + message + "' not found or not online.");
                    return;
                }

                if (target.getUniqueId().equals(player.getUniqueId())) {
                    player.sendMessage(ChatColor.RED + "You cannot ally yourself.");
                    return;
                }

                if (beacon.getMembers().containsKey(target.getUniqueId())) {
                    beacon.getMembers().remove(target.getUniqueId());
                    player.sendMessage(ChatColor.GREEN + "Removed " + target.getName() + " from allies.");
                    target.sendMessage(ChatColor.RED + "You are no longer an ally of " + player.getName() + "'s beacon.");
                } else {
                    beacon.getMembers().put(target.getUniqueId(), "ALLY");
                    player.sendMessage(ChatColor.GREEN + "Added " + target.getName() + " as an ally!");
                    target.sendMessage(ChatColor.GREEN + "You are now an ally of " + player.getName() + "'s beacon.");
                }
                
                plugin.getBeaconRepository().saveBeacon(beacon);
            });
        }
    }
}
