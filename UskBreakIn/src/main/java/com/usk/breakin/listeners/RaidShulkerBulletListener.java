package com.usk.breakin.listeners;

import com.usk.breakin.domain.ParticipantRole;
import com.usk.breakin.domain.Raid;
import com.usk.breakin.managers.BeaconManager;
import com.usk.breakin.managers.RaidManager;
import org.bukkit.entity.Player;
import org.bukkit.entity.ShulkerBullet;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class RaidShulkerBulletListener implements Listener {

    private final RaidManager raidManager;
    private final BeaconManager beaconManager;

    public RaidShulkerBulletListener(RaidManager raidManager, BeaconManager beaconManager) {
        this.raidManager = raidManager;
        this.beaconManager = beaconManager;
    }

    @EventHandler
    public void onShulkerBulletHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof ShulkerBullet)) return;
        if (!(event.getEntity() instanceof Player)) return;

        ShulkerBullet bullet = (ShulkerBullet) event.getDamager();
        String customName = bullet.getCustomName();
        if (customName == null || !customName.equals("§cRaidBullet")) return;

        Player victim = (Player) event.getEntity();
        var beacon = beaconManager.getBeaconAt(victim.getLocation());
        if (beacon == null) return;

        Raid raid = raidManager.getRaidForBeacon(beacon.getId());
        if (raid == null) return;

        ParticipantRole role = raid.getParticipants().get(victim.getUniqueId());
        if (role != ParticipantRole.ATTACKER) return;

        applyRandomShulkerEffect(victim);
    }

    private void applyRandomShulkerEffect(Player player) {
        int r = (int) (Math.random() * 7);
        switch (r) {
            case 0:
                player.addPotionEffect(new PotionEffect(PotionEffectType.LEVITATION, 60, 0));
                player.sendMessage("§c§lShulker: §7Você foi levitado!");
                break;
            case 1:
                player.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 80, 1));
                player.sendMessage("§c§lShulker: §7Você foi enfraquecido!");
                break;
            case 2:
                player.addPotionEffect(new PotionEffect(PotionEffectType.POISON, 100, 1));
                player.sendMessage("§c§lShulker: §7Veneno!");
                break;
            case 3:
                player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 120, 2));
                player.sendMessage("§c§lShulker: §7Lentidão total!");
                break;
            case 4:
                player.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 80, 0));
                player.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, 120, 0));
                player.sendMessage("§c§lShulker: §7Cegueira e náusea!");
                break;
            case 5:
                player.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 200, 2));
                player.sendMessage("§c§lShulker: §7Fraqueza extrema!");
                break;
            case 6:
                player.addPotionEffect(new PotionEffect(PotionEffectType.HUNGER, 200, 3));
                player.addPotionEffect(new PotionEffect(PotionEffectType.MINING_FATIGUE, 100, 1));
                player.sendMessage("§c§lShulker: §7Fome e mineração lenta!");
                break;
        }
    }
}
