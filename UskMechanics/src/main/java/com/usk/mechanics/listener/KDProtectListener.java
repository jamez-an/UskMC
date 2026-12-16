package com.usk.mechanics.listener;

import com.usk.mechanics.UskMechanics;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.metadata.FixedMetadataValue;

import java.util.List;

public class KDProtectListener implements Listener {

    private final UskMechanics plugin;
    private final List<String> noKdWorlds;

    public KDProtectListener(UskMechanics plugin) {
        this.plugin = plugin;
        this.noKdWorlds = plugin.getConfig().getStringList("no-kd-worlds");
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDeathLowest(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        if (!noKdWorlds.contains(victim.getWorld().getName())) return;

        victim.setMetadata("usk_nokd", new FixedMetadataValue(plugin, true));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeathMonitor(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        if (victim.hasMetadata("usk_nokd")) {
            victim.removeMetadata("usk_nokd", plugin);
        }
    }
}
