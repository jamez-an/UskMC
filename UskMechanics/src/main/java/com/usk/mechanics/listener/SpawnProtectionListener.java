package com.usk.mechanics.listener;

import com.usk.mechanics.UskMechanics;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import java.util.List;

public class SpawnProtectionListener implements Listener {

    private final UskMechanics plugin;

    public SpawnProtectionListener(UskMechanics plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        if (!"Spawn".equalsIgnoreCase(player.getWorld().getName())) return;

        String label = event.getMessage().substring(1).split(" ")[0].toLowerCase();
        if (label.equals("kit") || label.equals("kits")) {
            event.getPlayer().sendMessage("§cComandos de kit não podem ser usados no Spawn!");
            event.setCancelled(true);
        }
    }
}
