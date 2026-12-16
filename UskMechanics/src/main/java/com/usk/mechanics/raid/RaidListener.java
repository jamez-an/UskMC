package com.usk.mechanics.raid;

import com.usk.mechanics.UskMechanics;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.List;

public class RaidListener implements Listener {

    private final RaidManager raidManager;

    public RaidListener(RaidManager raidManager) {
        this.raidManager = raidManager;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBossDamage(EntityDamageByEntityEvent event) {
        if (!BossEntity.isBossEntity(event.getEntity())) return;

        BossEntity boss = findBoss(event.getEntity().getUniqueId());
        if (boss != null) {
            boss.trackDamage(event);
        } else {
            org.bukkit.Bukkit.getLogger().warning("[UskMechanics] Boss entity found via PDC but not in activeBosses! UUID=" + event.getEntity().getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onBossDeath(EntityDeathEvent event) {
        if (BossEntity.isBossEntity(event.getEntity())) {
            BossEntity boss = findBoss(event.getEntity().getUniqueId());
            if (boss != null) {
                event.getDrops().clear();
                try {
                    if (boss.getRaidBoss() != null) boss.getRaidBoss().onDeath();
                } catch (Exception e) {
                    org.bukkit.Bukkit.getLogger().warning("Erro no onDeath do boss: " + e.getMessage());
                }
                raidManager.onBossDeath(boss);
            }
            return;
        }
        if (isRaidMinion(event.getEntity())) {
            event.getDrops().clear();
            event.setDroppedExp(0);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onMinionDamageByPlayer(EntityDamageByEntityEvent event) {
        if (isRaidMinion(event.getEntity())) {
            event.getEntity().setMetadata("usk_raid_minion",
                new org.bukkit.metadata.FixedMetadataValue(
                    org.bukkit.Bukkit.getPluginManager().getPlugin("UskMechanics"), true));
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onRaidPVP(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;

        Player damager = null;
        if (event.getDamager() instanceof Player) {
            damager = (Player) event.getDamager();
        } else if (event.getDamager() instanceof org.bukkit.entity.Projectile proj) {
            if (proj.getShooter() instanceof Player shooter) damager = shooter;
        }

        if (damager == null) return;
        if (raidManager.isInRaid(victim) || raidManager.isInRaid(damager)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onBossTarget(EntityTargetEvent event) {
        if (!BossEntity.isBossEntity(event.getEntity())) return;
        if (!(event.getTarget() instanceof Player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        if (!raidManager.isInRaid(event.getPlayer())) return;
        for (BossEntity boss : raidManager.getActiveBosses()) {
            boss.addBossBarViewer(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        for (BossEntity boss : raidManager.getActiveBosses()) {
            boss.getDamageMap().remove(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        if (!raidManager.isInRaid(event.getPlayer())) return;
        if (event.getMessage().startsWith("/raid") || event.getMessage().startsWith("/bossraid")) return;

        String label = event.getMessage().substring(1).split(" ")[0].toLowerCase();
        UskMechanics plugin = (UskMechanics) org.bukkit.Bukkit.getPluginManager().getPlugin("UskMechanics");
        if (plugin == null) return;
        List<String> blocked = plugin.getConfig().getStringList("raid.blocked-commands");
        if (blocked.contains(label)) {
            event.getPlayer().sendMessage("§cComandos bloqueados durante a raid!");
            event.setCancelled(true);
        }
    }

    private BossEntity findBoss(java.util.UUID uuid) {
        for (BossEntity boss : raidManager.getActiveBosses()) {
            if (boss.getUniqueId().equals(uuid)) return boss;
        }
        return null;
    }

    private boolean isRaidMinion(org.bukkit.entity.Entity entity) {
        return WitherColosso.isWitherColossoMinion(entity)
            || PiglinKing.isPiglinKingMinion(entity)
            || Illusionista.isIllusionistaMinion(entity);
    }
}
