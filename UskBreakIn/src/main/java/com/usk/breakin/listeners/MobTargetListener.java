package com.usk.breakin.listeners;

import com.usk.breakin.domain.Beacon;
import com.usk.breakin.domain.ParticipantRole;
import com.usk.breakin.domain.Raid;
import com.usk.breakin.managers.BeaconManager;
import com.usk.breakin.managers.ProgressiveDefenseManager;
import com.usk.breakin.managers.RaidManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;

public class MobTargetListener implements Listener {

    private final ProgressiveDefenseManager defenseManager;
    private final BeaconManager beaconManager;
    private final RaidManager raidManager;

    public MobTargetListener(ProgressiveDefenseManager defenseManager, BeaconManager beaconManager, RaidManager raidManager) {
        this.defenseManager = defenseManager;
        this.beaconManager = beaconManager;
        this.raidManager = raidManager;
    }

    @EventHandler
    public void onMobTarget(EntityTargetLivingEntityEvent event) {
        if (!defenseManager.isDefenseMob(event.getEntity().getUniqueId())) {
            return;
        }

        if (event.getTarget() == null) return;

        if (!(event.getTarget() instanceof Player)) {
            event.setCancelled(true);
            return;
        }

        Player targetPlayer = (Player) event.getTarget();

        Beacon beacon = beaconManager.getBeaconAt(event.getEntity().getLocation());
        if (beacon == null) {
            event.getEntity().remove();
            defenseManager.removeDefenseMob(event.getEntity().getUniqueId());
            return;
        }

        Raid raid = raidManager.getRaidForBeacon(beacon.getId());
        if (raid == null) {
            event.setCancelled(true);
            return;
        }

        ParticipantRole role = raid.getParticipants().get(targetPlayer.getUniqueId());

        if (role != ParticipantRole.ATTACKER) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onMobDeath(EntityDeathEvent event) {
        if (defenseManager.isDefenseMob(event.getEntity().getUniqueId())) {
            defenseManager.removeDefenseMob(event.getEntity().getUniqueId());
            event.getDrops().clear();
            event.setDroppedExp(0);
        }
    }
}
