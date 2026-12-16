package com.usk.mechanics.raid;

import com.usk.mechanics.UskMechanics;
import org.bukkit.attribute.Attribute;
import org.bukkit.boss.BossBar;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.persistence.PersistentDataType;

import java.util.*;

public class BossEntity {

    private static final String BOSS_TAG = "usk_raid_boss";
    private static final String BOSS_TYPE_KEY = "usk_raid_boss_type";

    private final UUID uuid;
    private final BossType type;
    private final LivingEntity entity;
    private final RaidBoss raidBoss;
    private final BossBar bossBar;
    private final Map<UUID, Double> damageMap;
    private boolean active;

    public BossEntity(LivingEntity entity, BossType type, UskMechanics plugin) {
        this.uuid = entity.getUniqueId();
        this.type = type;
        this.entity = entity;
        this.raidBoss = type.createInstance(entity, plugin);
        this.damageMap = new HashMap<>();
        this.active = true;

        if (raidBoss == null) {
            double health = type.getBaseHealth();
            org.bukkit.attribute.AttributeInstance attr = entity.getAttribute(Attribute.GENERIC_MAX_HEALTH);
            if (attr != null) attr.setBaseValue(health);
            entity.setHealth(health);
            entity.setCustomName(type.getDisplayName());
            entity.setCustomNameVisible(true);
        }

        entity.getPersistentDataContainer().set(
            new org.bukkit.NamespacedKey("uskmechanics", BOSS_TAG),
            PersistentDataType.BOOLEAN, true);
        entity.getPersistentDataContainer().set(
            new org.bukkit.NamespacedKey("uskmechanics", BOSS_TYPE_KEY),
            PersistentDataType.STRING, type.name());
        entity.setRemoveWhenFarAway(false);

        bossBar = org.bukkit.Bukkit.createBossBar(
            type.getDisplayName(),
            BarColor.RED,
            BarStyle.SOLID);
        bossBar.setProgress(1.0);
        bossBar.setVisible(true);
    }

    public UUID getUniqueId() { return uuid; }
    public BossType getType() { return type; }
    public LivingEntity getEntity() { return entity; }
    public RaidBoss getRaidBoss() { return raidBoss; }
    public BossBar getBossBar() { return bossBar; }
    public Map<UUID, Double> getDamageMap() { return damageMap; }
    public boolean isActive() { return active && !entity.isDead(); }
    public void setActive(boolean active) { this.active = active; }

    public void tick() {
        if (raidBoss != null) raidBoss.tick();
    }

    public void trackDamage(EntityDamageByEntityEvent event) {
        Player damager = null;
        if (event.getDamager() instanceof Player p) {
            damager = p;
        } else if (event.getDamager() instanceof Projectile proj && proj.getShooter() instanceof Player p) {
            damager = p;
        }
        if (damager == null) return;
        double finalDamage = event.getFinalDamage();
        damageMap.merge(damager.getUniqueId(), finalDamage, Double::sum);
        org.bukkit.Bukkit.getLogger().info("[UskMechanics] trackDamage: " + damager.getName() + " dealt " + finalDamage + " to " + type.name() + " (total: " + getTotalDamageDealt() + ")");
        if (raidBoss != null) raidBoss.onDamage(event);
    }

    public void updateBossBar() {
        org.bukkit.attribute.AttributeInstance attr = entity.getAttribute(Attribute.GENERIC_MAX_HEALTH);
        if (attr == null) return;
        double max = attr.getBaseValue();
        if (max <= 0) return;
        bossBar.setProgress(Math.max(0, Math.min(1, entity.getHealth() / max)));
    }

    public void addBossBarViewer(Player player) { bossBar.addPlayer(player); }
    public void removeAllBossBarViewers() { bossBar.removeAll(); }

    public double getTotalDamageDealt() {
        return damageMap.values().stream().mapToDouble(Double::doubleValue).sum();
    }

    public List<Map.Entry<UUID, Double>> getDamageRanking() {
        List<Map.Entry<UUID, Double>> sorted = new ArrayList<>(damageMap.entrySet());
        sorted.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        return sorted;
    }

    public void destroy() {
        active = false;
        bossBar.removeAll();
        if (raidBoss != null) raidBoss.cleanup();
        entity.getPersistentDataContainer().remove(
            new org.bukkit.NamespacedKey("uskmechanics", BOSS_TAG));
        if (!entity.isDead()) entity.remove();
    }

    public static boolean isBossEntity(org.bukkit.entity.Entity entity) {
        return entity.getPersistentDataContainer().has(
            new org.bukkit.NamespacedKey("uskmechanics", BOSS_TAG),
            PersistentDataType.BOOLEAN);
    }

    public static String getBossTypeName(org.bukkit.entity.Entity entity) {
        return entity.getPersistentDataContainer().get(
            new org.bukkit.NamespacedKey("uskmechanics", BOSS_TYPE_KEY),
            PersistentDataType.STRING);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BossEntity)) return false;
        return uuid.equals(((BossEntity) o).uuid);
    }

    @Override
    public int hashCode() { return uuid.hashCode(); }
}
