package com.usk.mechanics.listener;

import com.usk.mechanics.UskMechanics;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class DeathListener implements Listener {

    private final UskMechanics plugin;
    private final Economy economy;
    private final Map<UUID, Long> cooldowns;

    public DeathListener(UskMechanics plugin) {
        this.plugin = plugin;
        this.economy = plugin.getEconomy();
        this.cooldowns = new HashMap<>();
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        if (!plugin.getConfig().getBoolean("money-steal.enabled", true)) return;

        Player victim = event.getPlayer();
        if (victim.hasPermission("uskmechanics.bypass")) return;

        Player killer = victim.getKiller();
        if (killer == null) return;
        if (killer.hasPermission("uskmechanics.bypass")) return;

        String worldName = victim.getWorld().getName();
        var enabledWorlds = plugin.getConfig().getStringList("money-steal.enabled-worlds");
        if (!enabledWorlds.contains(worldName)) return;

        double cooldownSeconds = plugin.getConfig().getDouble("money-steal.cooldown", 0);
        if (cooldownSeconds > 0) {
            long now = System.currentTimeMillis();
            long lastUse = cooldowns.getOrDefault(killer.getUniqueId(), 0L);
            long remaining = (lastUse + (long) (cooldownSeconds * 1000)) - now;
            if (remaining > 0) {
                String msg = plugin.getConfig().getString("money-steal.messages.cooldown", "")
                        .replace("%time%", String.valueOf((remaining / 1000) + 1));
                killer.sendMessage(org.bukkit.ChatColor.translateAlternateColorCodes('&', msg));
                return;
            }
            cooldowns.put(killer.getUniqueId(), now);
        }

        double victimBalance = economy.getBalance(victim);
        if (victimBalance <= 0) {
            String msg = plugin.getConfig().getString("money-steal.messages.no-money", "")
                    .replace("%victim%", victim.getName());
            killer.sendMessage(org.bukkit.ChatColor.translateAlternateColorCodes('&', msg));
            return;
        }

        double percentage = plugin.getConfig().getDouble("money-steal.percentage", 10.0);
        double stealAmount = victimBalance * (percentage / 100.0);

        double minSteal = plugin.getConfig().getDouble("money-steal.min-steal", 0);
        double maxSteal = plugin.getConfig().getDouble("money-steal.max-steal", 0);

        if (minSteal > 0 && stealAmount < minSteal) stealAmount = minSteal;
        if (maxSteal > 0 && stealAmount > maxSteal) stealAmount = maxSteal;

        if (stealAmount > victimBalance) stealAmount = victimBalance;

        economy.withdrawPlayer(victim, stealAmount);
        economy.depositPlayer(killer, stealAmount);

        String killerMsg = plugin.getConfig().getString("money-steal.messages.killer", "")
                .replace("%amount%", String.format("%.2f", stealAmount))
                .replace("%victim%", victim.getName());
        killer.sendMessage(org.bukkit.ChatColor.translateAlternateColorCodes('&', killerMsg));

        String victimMsg = plugin.getConfig().getString("money-steal.messages.victim", "")
                .replace("%amount%", String.format("%.2f", stealAmount))
                .replace("%killer%", killer.getName());
        victim.sendMessage(org.bukkit.ChatColor.translateAlternateColorCodes('&', victimMsg));
    }
}
