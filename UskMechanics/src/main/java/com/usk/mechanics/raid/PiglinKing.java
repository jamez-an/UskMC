package com.usk.mechanics.raid;

import com.usk.mechanics.UskMechanics;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.*;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.*;

public class PiglinKing implements RaidBoss {

    private static final String MINION_TAG = "usk_piglin_king_minion";

    private final UskMechanics plugin;
    private final LivingEntity entity;
    private final Set<UUID> minions;
    private int tickCounter;
    private int phase;

    private static final int SUMMON_INTERVAL_PHASE_1 = 50;
    private static final int SUMMON_INTERVAL_PHASE_2 = 35;
    private static final int SUMMON_INTERVAL_PHASE_3 = 20;
    private static final int BUFF_INTERVAL = 200;
    private static final int MAX_MINIONS = 25;

    public PiglinKing(LivingEntity entity, UskMechanics plugin) {
        this.plugin = plugin;
        this.entity = entity;
        this.minions = new HashSet<>();
        this.tickCounter = 0;
        this.phase = 1;

        AttributeInstance scaleAttr = entity.getAttribute(Attribute.GENERIC_SCALE);
        if (scaleAttr != null) {
            scaleAttr.setBaseValue(1.5);
        }

        entity.setCustomName("§6§lRei Piglin");
        entity.setCustomNameVisible(true);
        entity.setRemoveWhenFarAway(false);

        if (entity instanceof Mob mob) {
            mob.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 0));
            mob.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, Integer.MAX_VALUE, 1));
        }
        if (entity instanceof PiglinBrute brute) {
            brute.setImmuneToZombification(true);
        }
    }

    @Override
    public LivingEntity getEntity() { return entity; }

    @Override
    public void tick() {
        if (!entity.isValid() || entity.isDead()) return;

        entity.setCustomName("§6§lRei Piglin");
        entity.setCustomNameVisible(true);
        AttributeInstance scaleAttr = entity.getAttribute(Attribute.GENERIC_SCALE);
        if (scaleAttr != null && scaleAttr.getBaseValue() < 1.5) scaleAttr.setBaseValue(1.5);

        tickCounter++;
        checkPhase();
        cleanupDeadMinions();

        if (tickCounter % 40 == 0) {
            retargetNearest();
        }

        if (tickCounter % getSummonInterval() == 0) {
            summonMinion();
        }

        if (tickCounter % BUFF_INTERVAL == 0) {
            buffNearbyPiglins();
        }

        if (phase >= 3 && tickCounter % 60 == 0) {
            entity.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 100, 1, true));
        }
    }

    private void checkPhase() {
        AttributeInstance attr = entity.getAttribute(Attribute.GENERIC_MAX_HEALTH);
        if (attr == null) return;
        double maxHp = attr.getBaseValue();
        double hpPercent = entity.getHealth() / maxHp;
        int oldPhase = phase;
        if (hpPercent <= 0.30) phase = 3;
        else if (hpPercent <= 0.65) phase = 2;
        else phase = 1;

        if (oldPhase != phase) {
            Bukkit.broadcastMessage("§6§l\u2694 Rei Piglin §centrou na Fase " + phase + "!");
            switch (phase) {
                case 2 -> phaseRageEffect();
                case 3 -> phase3Effect();
            }
        }
    }

    private int getSummonInterval() {
        return switch (phase) {
            case 2 -> SUMMON_INTERVAL_PHASE_2;
            case 3 -> SUMMON_INTERVAL_PHASE_3;
            default -> SUMMON_INTERVAL_PHASE_1;
        };
    }

    private void retargetNearest() {
        if (!(entity instanceof Mob mob)) return;
        Player nearest = null;
        double nearestDist = Double.MAX_VALUE;
        for (Entity e : entity.getNearbyEntities(30, 15, 30)) {
            if (e instanceof Player p && !p.isDead() && !p.isInvulnerable()) {
                double dist = e.getLocation().distanceSquared(entity.getLocation());
                if (dist < nearestDist) {
                    nearestDist = dist;
                    nearest = p;
                }
            }
        }
        if (nearest != null) {
            mob.setTarget(nearest);
        }
    }

    private void summonMinion() {
        if (minions.size() >= MAX_MINIONS) return;

        Location loc = entity.getLocation();
        World world = loc.getWorld();
        if (world == null) return;

        List<EntityType> pool;
        switch (phase) {
            case 3 -> pool = Arrays.asList(
                EntityType.MAGMA_CUBE, EntityType.PIGLIN, EntityType.PIGLIN_BRUTE,
                EntityType.HOGLIN, EntityType.ZOMBIFIED_PIGLIN);
            case 2 -> pool = Arrays.asList(
                EntityType.MAGMA_CUBE, EntityType.PIGLIN, EntityType.PIGLIN_BRUTE, EntityType.HOGLIN);
            default -> pool = Arrays.asList(
                EntityType.MAGMA_CUBE, EntityType.PIGLIN);
        }

        Random rng = new Random();
        int count = 5 + rng.nextInt(3);
        for (int i = 0; i < count && minions.size() < MAX_MINIONS; i++) {
            EntityType type = pool.get(rng.nextInt(pool.size()));
            Location spawnLoc = loc.clone().add(rng.nextDouble() * 6 - 3, 4, rng.nextDouble() * 6 - 3);

            Entity spawned = world.spawnEntity(spawnLoc, type);
            markMinion(spawned);

            if (spawned instanceof Mob mob) {
                mob.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 0));
                mob.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, Integer.MAX_VALUE, 0));
                mob.setPersistent(true);
                mob.setRemoveWhenFarAway(false);
            }
            if (spawned instanceof PiglinBrute) {
                ((PiglinBrute) spawned).setImmuneToZombification(true);
            }
            if (spawned instanceof Hoglin hoglin) {
                hoglin.setImmuneToZombification(true);
                hoglin.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 1));
            }
            if (spawned instanceof Piglin piglin) {
                piglin.setImmuneToZombification(true);
                piglin.setAdult();
            }
            if (spawned instanceof MagmaCube cube) {
                cube.setSize(1 + rng.nextInt(2));
            }
        }
    }

    private void buffNearbyPiglins() {
        for (Entity e : entity.getNearbyEntities(20, 10, 20)) {
            if (e instanceof Piglin || e instanceof PiglinBrute || e instanceof Hoglin) {
                if (((Mob) e).addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 100, 0, true))) {
                    e.getWorld().spawnParticle(org.bukkit.Particle.ANGRY_VILLAGER, e.getLocation(), 1);
                }
            }
        }
    }

    private void phaseRageEffect() {
        if (entity instanceof Mob mob) {
            mob.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, Integer.MAX_VALUE, 1));
            mob.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 1));
        }
        entity.getWorld().spawnParticle(org.bukkit.Particle.LAVA, entity.getLocation(), 30, 2, 1, 2, 0.1);
        entity.getWorld().playSound(entity.getLocation(), org.bukkit.Sound.ENTITY_PIGLIN_BRUTE_ANGRY, 2.0f, 0.8f);
    }

    private void phase3Effect() {
        if (entity instanceof Mob mob) {
            mob.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, Integer.MAX_VALUE, 0));
            mob.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, Integer.MAX_VALUE, 2));
            mob.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 2));
        }
        entity.getWorld().spawnParticle(org.bukkit.Particle.FLAME, entity.getLocation(), 50, 2, 2, 2, 0.05);
        entity.getWorld().playSound(entity.getLocation(), org.bukkit.Sound.ENTITY_PIGLIN_BRUTE_CONVERTED_TO_ZOMBIFIED, 2.0f, 0.5f);
    }

    private void markMinion(Entity minion) {
        minions.add(minion.getUniqueId());
        minion.getPersistentDataContainer().set(
            new org.bukkit.NamespacedKey("uskmechanics", MINION_TAG),
            PersistentDataType.BOOLEAN, true);
    }

    private void cleanupDeadMinions() {
        minions.removeIf(uuid -> {
            Entity e = Bukkit.getEntity(uuid);
            return e == null || !e.isValid() || e.isDead();
        });
    }

    public static boolean isPiglinKingMinion(Entity entity) {
        return entity.getPersistentDataContainer().has(
            new org.bukkit.NamespacedKey("uskmechanics", MINION_TAG),
            PersistentDataType.BOOLEAN);
    }

    @Override
    public void onDamage(EntityDamageByEntityEvent event) {
    }

    @Override
    public void onDeath() {
        World world = entity.getWorld();
        if (world != null) {
            world.spawnParticle(org.bukkit.Particle.LAVA, entity.getLocation(), 30, 2, 2, 2, 0.1);
            world.spawnParticle(org.bukkit.Particle.FLAME, entity.getLocation(), 20, 1, 1, 1);
            world.playSound(entity.getLocation(), org.bukkit.Sound.ENTITY_PIGLIN_BRUTE_DEATH, 2.0f, 0.5f);
        }
        for (UUID minionUuid : minions) {
            Entity m = Bukkit.getEntity(minionUuid);
            if (m != null && m.isValid()) m.remove();
        }
        minions.clear();
    }

    @Override
    public void cleanup() {
        for (UUID minionUuid : minions) {
            Entity m = Bukkit.getEntity(minionUuid);
            if (m != null && m.isValid()) m.remove();
        }
        minions.clear();
    }

    public Set<UUID> getMinions() { return minions; }
    public int getPhase() { return phase; }
}
