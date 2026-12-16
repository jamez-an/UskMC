package com.usk.mechanics.raid;

import com.usk.mechanics.UskMechanics;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.*;

public class Illusionista implements RaidBoss {

    private static final String MINION_TAG = "usk_illusionista_minion";

    private final UskMechanics plugin;
    private final LivingEntity entity;
    private final Set<UUID> minions;
    private final Random rng;
    private int tickCounter;
    private int phase;
    private int cloneTimer;

    private static final int SUMMON_INTERVAL_PHASE_1 = 50;
    private static final int SUMMON_INTERVAL_PHASE_2 = 35;
    private static final int SUMMON_INTERVAL_PHASE_3 = 20;
    private static final int BLINDNESS_INTERVAL = 120;
    private static final int ARROW_INTERVAL = 40;
    private static final int MAX_MINIONS = 20;

    public Illusionista(LivingEntity entity, UskMechanics plugin) {
        this.plugin = plugin;
        this.entity = entity;
        this.minions = new HashSet<>();
        this.rng = new Random();
        this.tickCounter = 0;
        this.phase = 1;
        this.cloneTimer = 0;

        AttributeInstance scaleAttr = entity.getAttribute(Attribute.GENERIC_SCALE);
        if (scaleAttr != null) {
            scaleAttr.setBaseValue(1.2);
        }

        entity.setCustomName("§5§lO Ilusionista");
        entity.setCustomNameVisible(true);
        entity.setRemoveWhenFarAway(false);

        if (entity instanceof Mob mob) {
            mob.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 0));
        }

        ItemStack bow = entity.getEquipment().getItemInMainHand();
        if (bow != null && bow.getType() == org.bukkit.Material.BOW) {
            bow.addUnsafeEnchantment(Enchantment.POWER, 5);
            entity.getEquipment().setItemInMainHand(bow);
        }
    }

    @Override
    public LivingEntity getEntity() { return entity; }

    @Override
    public void tick() {
        if (!entity.isValid() || entity.isDead()) return;

        entity.setCustomName("§5§lO Ilusionista");
        entity.setCustomNameVisible(true);

        tickCounter++;
        checkPhase();
        cleanupDeadMinions();

        if (tickCounter % 30 == 0) {
            retargetNearest();
        }

        if (tickCounter % getSummonInterval() == 0) {
            summonMinion();
        }

        if (tickCounter % ARROW_INTERVAL == 0) {
            shootArrow();
        }

        if (phase >= 2 && tickCounter % BLINDNESS_INTERVAL == 0) {
            castBlindness();
        }

        if (phase >= 3) {
            cloneTimer++;
            if (cloneTimer >= 100) {
                cloneTimer = 0;
                createClone();
            }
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
            Bukkit.broadcastMessage("§5§l\u2694 O Ilusionista §centrou na Fase " + phase + "!");
            switch (phase) {
                case 2 -> phase2Effect();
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
                EntityType.VEX, EntityType.PILLAGER, EntityType.VINDICATOR,
                EntityType.EVOKER, EntityType.RAVAGER, EntityType.IRON_GOLEM);
            case 2 -> pool = Arrays.asList(
                EntityType.VEX, EntityType.PILLAGER, EntityType.VINDICATOR, EntityType.EVOKER);
            default -> pool = Arrays.asList(
                EntityType.VEX, EntityType.PILLAGER);
        }

        int count = 5 + rng.nextInt(3);
        for (int i = 0; i < count && minions.size() < MAX_MINIONS; i++) {
            EntityType type = pool.get(rng.nextInt(pool.size()));
            Location spawnLoc = loc.clone().add(rng.nextDouble() * 8 - 4, 4, rng.nextDouble() * 8 - 4);

            Entity spawned = world.spawnEntity(spawnLoc, type);
            markMinion(spawned);

            if (spawned instanceof Mob mob) {
                mob.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 0));
                mob.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, Integer.MAX_VALUE, 0));
                mob.setPersistent(true);
                mob.setRemoveWhenFarAway(false);

                List<Player> nearby = new ArrayList<>();
                for (Entity e : entity.getNearbyEntities(40, 20, 40)) {
                    if (e instanceof Player p && !p.isDead()) nearby.add(p);
                }
                if (!nearby.isEmpty()) {
                    mob.setTarget(nearby.get(rng.nextInt(nearby.size())));
                }
            }
            if (spawned instanceof Vex vex) {
                if (rng.nextBoolean()) vex.setCharging(true);
            }
            if (spawned instanceof Ravager ravager) {
                ravager.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 1));
            }
            if (spawned instanceof IronGolem golem) {
                golem.setPlayerCreated(false);
            }
        }
    }

    private void shootArrow() {
        List<Player> targets = new ArrayList<>();
        for (Entity e : entity.getNearbyEntities(30, 15, 30)) {
            if (e instanceof Player p && !p.isDead()) targets.add(p);
        }
        if (targets.isEmpty()) return;

        Player target = targets.get(rng.nextInt(targets.size()));
        Location eye = entity.getEyeLocation();
        Location tLoc = target.getEyeLocation();
        org.bukkit.util.Vector dir = tLoc.toVector().subtract(eye.toVector()).normalize();

        Arrow arrow = entity.getWorld().spawnArrow(eye, dir, 1.5f, 3.0f);
        arrow.setDamage(4.0);
        arrow.setShooter(entity);
        arrow.setCritical(phase >= 3);

        if (phase >= 2) {
            arrow.addCustomEffect(new PotionEffect(PotionEffectType.WEAKNESS, 100, 0), true);
        }
    }

    private void castBlindness() {
        for (Entity e : entity.getNearbyEntities(20, 10, 20)) {
            if (e instanceof Player p) {
                p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 60, 0));
                p.sendMessage("§5§lO Ilusionista §ccegou você com sua magia!");
            }
        }
        entity.getWorld().spawnParticle(org.bukkit.Particle.ENTITY_EFFECT, entity.getLocation(), 30, 2, 2, 2, 1);
        entity.getWorld().playSound(entity.getLocation(), org.bukkit.Sound.ENTITY_ILLUSIONER_CAST_SPELL, 1.5f, 0.8f);
    }

    private void createClone() {
        Location loc = entity.getLocation();
        World world = loc.getWorld();
        if (world == null) return;

        for (int i = 0; i < 3; i++) {
            Location cloneLoc = loc.clone().add(rng.nextDouble() * 6 - 3, 0, rng.nextDouble() * 6 - 3);
            world.spawnParticle(org.bukkit.Particle.ENTITY_EFFECT, cloneLoc, 20, 0.5, 1, 0.5, 0.5);
        }
        entity.teleport(loc.clone().add(rng.nextDouble() * 4 - 2, 0, rng.nextDouble() * 4 - 2));
        entity.getWorld().playSound(entity.getLocation(), org.bukkit.Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 1.5f, 0.8f);
    }

    private void phase2Effect() {
        if (entity instanceof Mob mob) {
            mob.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 1));
        }
        entity.getWorld().spawnParticle(org.bukkit.Particle.WITCH, entity.getLocation(), 30, 2, 2, 2, 1);
        entity.getWorld().playSound(entity.getLocation(), org.bukkit.Sound.ENTITY_ILLUSIONER_PREPARE_BLINDNESS, 2.0f, 0.7f);
    }

    private void phase3Effect() {
        if (entity instanceof Mob mob) {
            mob.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 2));
            mob.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, Integer.MAX_VALUE, 0));
        }
        entity.getWorld().spawnParticle(org.bukkit.Particle.ENCHANTED_HIT, entity.getLocation(), 50, 2, 2, 2, 1);
        entity.getWorld().playSound(entity.getLocation(), org.bukkit.Sound.ENTITY_ILLUSIONER_PREPARE_MIRROR, 2.0f, 0.5f);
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

    public static boolean isIllusionistaMinion(Entity entity) {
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
            world.spawnParticle(org.bukkit.Particle.ENTITY_EFFECT, entity.getLocation(), 50, 3, 3, 3, 2);
            world.spawnParticle(org.bukkit.Particle.FLASH, entity.getLocation(), 1);
            world.playSound(entity.getLocation(), org.bukkit.Sound.ENTITY_ILLUSIONER_DEATH, 2.0f, 0.5f);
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
