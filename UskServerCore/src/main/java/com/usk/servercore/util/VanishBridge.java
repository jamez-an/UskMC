package com.usk.servercore.util;

import com.usk.servercore.UskServerCore;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class VanishBridge implements Listener {

    private final Set<UUID> vanished = new HashSet<>();

    public VanishBridge(UskServerCore plugin) {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    public void vanishSelf(Player player) {
        player.performCommand("vanish");
        vanished.add(player.getUniqueId());
    }

    public void unvanishSelf(Player player) {
        player.performCommand("vanish");
        vanished.remove(player.getUniqueId());
    }

    public void toggleVanish(Player player) {
        if (isVanished(player.getUniqueId())) {
            unvanishSelf(player);
        } else {
            vanishSelf(player);
        }
    }

    public void vanishOther(Player operator, Player target) {
        Bukkit.dispatchCommand(operator, "vanish " + target.getName());
        if (vanished.contains(target.getUniqueId())) {
            vanished.remove(target.getUniqueId());
        } else {
            vanished.add(target.getUniqueId());
        }
    }

    public boolean isVanished(UUID uuid) {
        return vanished.contains(uuid);
    }

    public int getVanishedCount() {
        return vanished.size();
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player joined = event.getPlayer();
        if (vanished.contains(joined.getUniqueId())) {
            event.setJoinMessage(null);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        if (vanished.contains(uuid)) {
            event.setQuitMessage(null);
            vanished.remove(uuid);
        }
    }
}
