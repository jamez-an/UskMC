package com.usk.homes;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;

public class TeleportListener implements Listener {

    private final UskHomes plugin;

    public TeleportListener(UskHomes plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        if (event.getFrom().getBlockX() == event.getTo().getBlockX() &&
            event.getFrom().getBlockY() == event.getTo().getBlockY() &&
            event.getFrom().getBlockZ() == event.getTo().getBlockZ()) {
            return; // Only look rotation, no block movement
        }

        if (plugin.getTeleportManager().isTeleporting(event.getPlayer())) {
            plugin.getTeleportManager().cancelTeleport(event.getPlayer());
        }
    }
}
