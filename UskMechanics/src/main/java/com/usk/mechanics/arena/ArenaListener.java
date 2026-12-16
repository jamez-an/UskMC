package com.usk.mechanics.arena;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;

public class ArenaListener implements Listener {

    private final ArenaCommand arenaCommand;

    public ArenaListener(ArenaCommand arenaCommand) {
        this.arenaCommand = arenaCommand;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onWandUse(PlayerInteractEvent event) {
        if (!arenaCommand.isWand(event.getItem())) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (event.getAction() == Action.LEFT_CLICK_BLOCK && event.getClickedBlock() != null) {
            arenaCommand.setPos1(player, event.getClickedBlock().getLocation());
        } else if (event.getAction() == Action.RIGHT_CLICK_BLOCK && event.getClickedBlock() != null) {
            arenaCommand.setPos2(player, event.getClickedBlock().getLocation());
        }
    }
}
