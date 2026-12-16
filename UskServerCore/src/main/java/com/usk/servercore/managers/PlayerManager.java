package com.usk.servercore.managers;

import com.usk.servercore.UskServerCore;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.UUID;

public class PlayerManager implements Listener {

    private final UskServerCore plugin;

    public PlayerManager(UskServerCore plugin) {
        this.plugin = plugin;
    }

    public String getPlayerName(UUID uuid) {
        Player player = plugin.getServer().getPlayer(uuid);
        if (player != null) return player.getName();
        return uuid.toString().substring(0, 8);
    }

    public UUID getUUID(String name) {
        Player player = plugin.getServer().getPlayer(name);
        if (player != null) return player.getUniqueId();
        org.bukkit.OfflinePlayer offline = plugin.getServer().getOfflinePlayer(name);
        if (offline.hasPlayedBefore()) return offline.getUniqueId();
        return null;
    }
}
