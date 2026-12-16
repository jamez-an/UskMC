package com.usk.mechanics.raid;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class RaidDeathListener implements Listener {

    private final RaidManager raidManager;
    private final Set<UUID> diedInRaid;

    public RaidDeathListener(RaidManager raidManager) {
        this.raidManager = raidManager;
        this.diedInRaid = new HashSet<>();
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getPlayer();
        if (!raidManager.isInRaid(player)) return;

        diedInRaid.add(player.getUniqueId());
        raidManager.leaveRaid(player);

        Location spawnLoc = getSpawnLocation();
        if (spawnLoc != null) {
            player.setBedSpawnLocation(spawnLoc, true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        if (!diedInRaid.contains(event.getPlayer().getUniqueId())) return;

        diedInRaid.remove(event.getPlayer().getUniqueId());
        Location spawnLoc = getSpawnLocation();
        if (spawnLoc != null) {
            event.setRespawnLocation(spawnLoc);
            event.getPlayer().sendMessage("§cVocê morreu na raid e foi enviado ao spawn!");
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        String label = event.getMessage().substring(1).split(" ")[0].toLowerCase();
        if (!label.equals("back")) return;
        if (!diedInRaid.contains(event.getPlayer().getUniqueId())) return;

        event.getPlayer().sendMessage("§cVocê não pode usar /back após morrer na raid!");
        event.setCancelled(true);
    }

    private Location getSpawnLocation() {
        World spawnWorld = Bukkit.getWorld("Spawn");
        return spawnWorld != null ? spawnWorld.getSpawnLocation() : Bukkit.getWorlds().get(0).getSpawnLocation();
    }
}
