package com.usk.homes;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class TeleportListener implements Listener {

    private final UskHomes plugin;

    public TeleportListener(UskHomes plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        if (event.getTo() == null
                || (event.getFrom().getBlockX() == event.getTo().getBlockX()
                && event.getFrom().getBlockY() == event.getTo().getBlockY()
                && event.getFrom().getBlockZ() == event.getTo().getBlockZ())) {
            return; // só mexeu a câmera
        }
        if (!plugin.getConfig().getBoolean("teleporte.cancelar-ao-mexer", true)) return;
        if (plugin.getTeleportManager().isTeleporting(event.getPlayer())) {
            plugin.getTeleportManager().cancelTeleport(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!plugin.getConfig().getBoolean("teleporte.cancelar-ao-levar-dano", true)) return;
        if (plugin.getTeleportManager().isTeleporting(player)) {
            plugin.getTeleportManager().cancelTeleport(player, "você levou dano");
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.getTeleportManager().esquecer(event.getPlayer());
        plugin.getTpaManager().jogadorSaiu(event.getPlayer());
        plugin.getRtpManager().jogadorSaiu(event.getPlayer());
    }
}
