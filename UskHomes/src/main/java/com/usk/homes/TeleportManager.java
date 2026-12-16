package com.usk.homes;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.ChatColor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TeleportManager {

    private final UskHomes plugin;
    private final Map<UUID, TeleportTask> activeTeleports;

    public TeleportManager(UskHomes plugin) {
        this.plugin = plugin;
        this.activeTeleports = new HashMap<>();
    }

    public void teleportWithDelay(Player player, Location target, int delaySeconds) {
        UUID uuid = player.getUniqueId();

        if (activeTeleports.containsKey(uuid)) {
            player.sendMessage(ChatColor.RED + "You are already teleporting.");
            return;
        }

        if (delaySeconds <= 0) {
            player.teleport(target);
            player.sendMessage(ChatColor.GREEN + "Teleported!");
            return;
        }

        player.sendMessage(ChatColor.YELLOW + "Teleporting in " + delaySeconds + " seconds... Don't move!");

        TeleportTask task = new TeleportTask(player, target, player.getLocation().clone());
        task.runTaskTimer(plugin, 20L, 20L); // run every second
        
        activeTeleports.put(uuid, task);
    }

    public void cancelTeleport(Player player) {
        UUID uuid = player.getUniqueId();
        TeleportTask task = activeTeleports.remove(uuid);
        if (task != null) {
            task.cancel();
            player.sendMessage(ChatColor.RED + "Teleportation cancelled because you moved.");
        }
    }
    
    public boolean isTeleporting(Player player) {
        return activeTeleports.containsKey(player.getUniqueId());
    }

    private class TeleportTask extends BukkitRunnable {
        private final Player player;
        private final Location target;
        private final Location startLocation;
        private int secondsLeft;

        public TeleportTask(Player player, Location target, Location startLocation) {
            this.player = player;
            this.target = target;
            this.startLocation = startLocation;
            // Configurable cooldown, hardcoded to 5 for now
            this.secondsLeft = plugin.getConfig().getInt("teleport-delay", 5);
        }

        @Override
        public void run() {
            if (!player.isOnline()) {
                activeTeleports.remove(player.getUniqueId());
                cancel();
                return;
            }

            if (startLocation.distanceSquared(player.getLocation()) > 0.5) {
                cancelTeleport(player);
                return;
            }

            secondsLeft--;

            if (secondsLeft <= 0) {
                player.teleport(target);
                player.sendMessage(ChatColor.GREEN + "Teleported!");
                activeTeleports.remove(player.getUniqueId());
                cancel();
            }
        }
    }
}
