package com.usk.bedrockassist.listener;

import com.usk.bedrockassist.UskBedrockAssist;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class PlayerListener implements Listener {

    private final UskBedrockAssist plugin;

    public PlayerListener(UskBedrockAssist plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        if (plugin.getConfigManager().isMenuItemEnabled() &&
            plugin.getFloodgateUtil().shouldUseForms(player) &&
            plugin.getBedrockMenuItem().isRegistered()) {
            plugin.getBedrockMenuItem().giveMenuItem(player);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        var player = event.getPlayer();
        
        // Clean up if needed
        // Remove menu item if configured to prevent drop
        if (plugin.getConfigManager().isMenuItemEnabled() &&
            plugin.getBedrockMenuItem().isRegistered()) {
            plugin.getBedrockMenuItem().removeMenuItem(player);
        }
    }
}