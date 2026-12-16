package com.usk.assist.util;

import com.usk.assist.UskAssist;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

public class PayChatListener implements Listener {

    private final UskAssist plugin;
    private final Player player;
    private String targetName;
    private boolean waitingForTarget = true;

    public PayChatListener(UskAssist plugin, Player player) {
        this.plugin = plugin;
        this.player = player;

        player.sendMessage("§eDigite o nome do jogador que deseja pagar:");
        player.sendMessage("§7Digite §ccancelar§7 para cancelar.");
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        if (!event.getPlayer().equals(player)) return;

        event.setCancelled(true);
        String msg = event.getMessage().trim();

        if (msg.equalsIgnoreCase("cancelar")) {
            player.sendMessage(ChatColor.RED + "Pagamento cancelado.");
            cleanup();
            return;
        }

        if (waitingForTarget) {
            targetName = msg;
            waitingForTarget = false;
            player.sendMessage("§eDigite o valor que deseja pagar:");
            player.sendMessage("§7Digite §ccancelar§7 para cancelar.");
        } else {
            try {
                double amount = Double.parseDouble(msg);
                if (amount <= 0) {
                    player.sendMessage(ChatColor.RED + "Valor inválido. Digite um número positivo.");
                    player.sendMessage("§eDigite o valor que deseja pagar:");
                    return;
                }
                String finalTarget = targetName;
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    player.performCommand("pay " + finalTarget + " " + amount);
                });
                player.sendMessage(ChatColor.GREEN + "Pagamento enviado para §e" + targetName + ChatColor.GREEN + ".");
                cleanup();
            } catch (NumberFormatException e) {
                player.sendMessage(ChatColor.RED + "Valor inválido. Digite um número válido.");
                player.sendMessage("§eDigite o valor que deseja pagar:");
            }
        }
    }

    private void cleanup() {
        plugin.getServer().getScheduler().runTask(plugin, () ->
            HandlerList.unregisterAll(this)
        );
    }
}
