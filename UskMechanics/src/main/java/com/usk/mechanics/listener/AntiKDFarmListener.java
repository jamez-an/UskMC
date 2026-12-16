package com.usk.mechanics.listener;

import com.usk.mechanics.UskMechanics;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.metadata.FixedMetadataValue;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class AntiKDFarmListener implements Listener {

    private final UskMechanics plugin;
    private final Map<UUID, Map<UUID, Integer>> streaks = new HashMap<>();

    private static final int LIMIT = 10;

    public AntiKDFarmListener(UskMechanics plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();
        if (killer == null) return;

        Map<UUID, Integer> victimMap = streaks.computeIfAbsent(victim.getUniqueId(), k -> new HashMap<>());

        // Reset streak for any other killer who had a streak on this victim
        victimMap.entrySet().removeIf(e -> !e.getKey().equals(killer.getUniqueId()));

        int count = victimMap.merge(killer.getUniqueId(), 1, Integer::sum);

        if (count > LIMIT) {
            victim.setMetadata("usk_nokd", new FixedMetadataValue(plugin, true));
        }
    }
}
