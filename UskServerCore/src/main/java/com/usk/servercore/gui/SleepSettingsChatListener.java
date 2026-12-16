package com.usk.servercore.gui;

import com.usk.servercore.UskServerCore;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

import java.util.UUID;

public class SleepSettingsChatListener implements Listener {

    private final UskServerCore plugin;
    private final UUID playerUuid;
    private boolean active = true;

    public SleepSettingsChatListener(UskServerCore plugin, Player player) {
        this.plugin = plugin;
        this.playerUuid = player.getUniqueId();
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        if (!active) return;
        if (!event.getPlayer().getUniqueId().equals(playerUuid)) return;

        event.setCancelled(true);
        active = false;
        org.bukkit.entity.Player player = event.getPlayer();

        try {
            int percentage = Integer.parseInt(event.getMessage().trim());
            if (percentage < 1 || percentage > 100) {
                player.sendMessage(ChatColor.RED + "Porcentagem inválida. Use um valor entre 1 e 100.");
            } else {
                plugin.getConfigManager().setSleepPercentage(percentage);
                player.sendMessage(ChatColor.GREEN + "Porcentagem de sono definida para " + ChatColor.YELLOW + percentage + "%");
            }
        } catch (NumberFormatException e) {
            player.sendMessage(ChatColor.RED + "Número inválido. Operação cancelada.");
        }

        plugin.getServer().getScheduler().runTask(plugin, () ->
                org.bukkit.event.HandlerList.unregisterAll(this)
        );
    }
}