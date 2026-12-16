package com.usk.servercore.gui;

import com.usk.servercore.UskServerCore;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class WarnChatListener implements Listener {

    private final UskServerCore plugin;
    private final Player player;
    private final String targetName;

    public WarnChatListener(UskServerCore plugin, Player player, String targetName) {
        this.plugin = plugin;
        this.player = player;
        this.targetName = targetName;
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        if (!event.getPlayer().equals(player)) return;

        event.setCancelled(true);
        String reason = event.getMessage().trim();

        if (reason.equalsIgnoreCase("cancelar")) {
            player.sendMessage(ChatColor.RED + "Warn cancelado.");
        } else {
            String finalReason = reason;
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                Player target = Bukkit.getPlayerExact(targetName);
                if (target != null && target.isOnline()) {
                    target.sendMessage("");
                    target.sendMessage("§c§l⚠ VOCÊ FOI ADVERTIDO ⚠");
                    target.sendMessage("§7Por: §f" + player.getName());
                    target.sendMessage("§7Motivo: §f" + finalReason);
                    target.sendMessage("");

                    target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 2, false, false, true));
                    target.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 60, 0, false, false, true));
                }
                player.sendMessage(ChatColor.GREEN + "Warn enviado para §e" + targetName + "§a com o motivo: §f" + finalReason);
            });
        }

        plugin.getServer().getScheduler().runTask(plugin, () ->
            HandlerList.unregisterAll(this)
        );
    }
}
