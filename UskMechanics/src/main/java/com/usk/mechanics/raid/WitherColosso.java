package com.usk.mechanics.raid;

import com.usk.mechanics.UskMechanics;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.*;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.*;

public class WitherColosso implements RaidBoss {

    private static final String MINION_TAG = "usk_wither_colosso_minion";

    private final UskMechanics plugin;
    private final LivingEntity entity;
    private final Set<UUID> minions;
    private int tickCounter;
    private int phase;

    private static final int SUMMON_INTERVAL_PHASE_1 = 40;
    private static final int SUMMON_INTERVAL_PHASE_2 = 25;
    private static final int SUMMON_INTERVAL_PHASE_3 = 12;
    private static final int LIGHTNING_INTERVAL_PHASE_2 = 100;
    private static final int LIGHTNING_INTERVAL_PHASE_3 = 40;
    private static final int MAX_MINIONS = 20;

    public WitherColosso(LivingEntity entity, UskMechanics plugin) {
        this.plugin = plugin;
        this.entity = entity;
        this.minions = new HashSet<>();
        this.tickCounter = 0;
        this.phase = 1;

        endWitherInvulnerability(entity);

        AttributeInstance scaleAttr = entity.getAttribute(Attribute.GENERIC_SCALE);
        if (scaleAttr != null) {
            scaleAttr.setBaseValue(2.0);
        }

        entity.setCustomName("§4§lWither Colosso");
        entity.setCustomNameVisible(true);
        entity.setRemoveWhenFarAway(false);

        if (entity instanceof Mob mob) {
            mob.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, Integer.MAX_VALUE, 2));
        }
    }

    private void endWitherInvulnerability(LivingEntity entity) {
        if (entity instanceof org.bukkit.entity.Wither wither) {
            wither.setInvulnerableTicks(0);
            org.bukkit.boss.BossBar bar = wither.getBossBar();
            if (bar != null) bar.setVisible(false);
        }
    }

    @Override
    public LivingEntity getEntity() { return entity; }

    @Override
    public void tick() {
        if (!entity.isValid() || entity.isDead()) return;

        entity.setCustomName("§4§lWither Colosso");
        entity.setCustomNameVisible(true);
        AttributeInstance scaleAttr = entity.getAttribute(Attribute.GENERIC_SCALE);
        if (scaleAttr != null && scaleAttr.getBaseValue() < 2.0) scaleAttr.setBaseValue(2.0);

        tickCounter++;
        checkPhase();
        cleanupDeadMinions();

        if (tickCounter % 30 == 0) {
            retargetNearest();
        }

        int summonInterval = getCurrentSummonInterval();
        int lightningInterval = getCurrentLightningInterval();

        if (tickCounter % summonInterval == 0) {
            summonMinion();
        }

        if (phase >= 2 && tickCounter % lightningInterval == 0) {
            strikeLightning();
        }

        if (phase >= 3 && tickCounter % 100 == 0) {
            pulseWitherSkulls();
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
            Bukkit.broadcastMessage("§4§l\u2694 Wither Colosso §centrou na Fase " + phase + "!");
            switch (phase) {
                case 2 -> phaseRageEffect();
                case 3 -> phase3Effect();
            }
        }
    }

    private int getCurrentSummonInterval() {
        return switch (phase) {
            case 2 -> SUMMON_INTERVAL_PHASE_2;
            case 3 -> SUMMON_INTERVAL_PHASE_3;
            default -> SUMMON_INTERVAL_PHASE_1;
        };
    }

    private int getCurrentLightningInterval() {
        return switch (phase) {
            case 3 -> LIGHTNING_INTERVAL_PHASE_3;
            default -> LIGHTNING_INTERVAL_PHASE_2;
        };
    }

    private void retargetNearest() {
        if (!(entity instanceof Mob mob)) return;
        Player nearest = null;
        double nearestDist = Double.MAX_VALUE;
        for (Entity e : entity.getNearbyEntities(40, 20, 40)) {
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
                EntityType.WITHER_SKELETON, EntityType.GHAST, EntityType.BLAZE,
                EntityType.SKELETON, EntityType.ZOMBIFIED_PIGLIN, EntityType.RAVAGER);
            case 2 -> pool = Arrays.asList(
                EntityType.WITHER_SKELETON, EntityType.BLAZE,
                EntityType.SKELETON, EntityType.ZOMBIFIED_PIGLIN);
            default -> pool = Arrays.asList(
                EntityType.WITHER_SKELETON, EntityType.SKELETON, EntityType.BLAZE);
        }

        Random rng = new Random();
        int count = 5 + rng.nextInt(3);
        for (int i = 0; i < count && minions.size() < MAX_MINIONS; i++) {
            EntityType type = pool.get(rng.nextInt(pool.size()));
            Location spawnLoc = loc.clone().add(rng.nextDouble() * 8 - 4, 5, rng.nextDouble() * 8 - 4);

            Entity spawned = world.spawnEntity(spawnLoc, type);
            markMinion(spawned);

            if (spawned instanceof Mob mob) {
                mob.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 1));
                mob.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, Integer.MAX_VALUE, 0));
            }
            if (spawned instanceof Skeleton skeleton) {
                skeleton.getEquipment().setItemInMainHand(new ItemStack(Material.IRON_SWORD));
            }
            if (spawned instanceof WitherSkeleton ws) {
                ws.getEquipment().setItemInMainHand(new ItemStack(Material.STONE_SWORD));
            }
        }
    }

    private void strikeLightning() {
        Location loc = entity.getLocation();
        World world = loc.getWorld();
        if (world == null) return;

        List<Player> nearby = new ArrayList<>();
        for (Entity e : entity.getNearbyEntities(30, 20, 30)) {
            if (e instanceof Player) nearby.add((Player) e);
        }

        if (nearby.isEmpty()) {
            Location strikeLoc = loc.clone().add(new Random().nextDouble() * 10 - 5, 0, new Random().nextDouble() * 10 - 5);
            world.strikeLightning(strikeLoc);
            return;
        }

        int strikes = phase >= 3 ? 3 : 1;
        Random rng = new Random();
        for (int i = 0; i < strikes; i++) {
            Player target = nearby.get(rng.nextInt(nearby.size()));
            Location targetLoc = target.getLocation();
            world.strikeLightning(targetLoc);
        }
    }

    private void pulseWitherSkulls() {
        Location loc = entity.getLocation();
        World world = loc.getWorld();
        if (world == null) return;

        for (int i = 0; i < 3; i++) {
            double angle = (i * 2.0 * Math.PI / 3) + (tickCounter * 0.1);
            double dx = Math.cos(angle);
            double dz = Math.sin(angle);
            Location skullLoc = loc.clone().add(dx * 2, 1, dz * 2);
            WitherSkull skull = world.spawn(skullLoc, WitherSkull.class);
            skull.setDirection(new org.bukkit.util.Vector(dx, -0.2, dz));
        }
    }

    private void phaseRageEffect() {
        if (entity instanceof Mob mob) {
            mob.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, Integer.MAX_VALUE, 1));
            mob.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 1));
        }
        entity.getWorld().spawnParticle(org.bukkit.Particle.LARGE_SMOKE, entity.getLocation(), 40, 2, 2, 2, 0.1);
        entity.getWorld().playSound(entity.getLocation(), org.bukkit.Sound.ENTITY_WITHER_DEATH, 1.0f, 0.5f);
    }

    private void phase3Effect() {
        entity.getWorld().strikeLightningEffect(entity.getLocation());
        if (entity instanceof Mob mob) {
            mob.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, Integer.MAX_VALUE, 0));
            mob.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, Integer.MAX_VALUE, 2));
        }
        entity.getWorld().spawnParticle(org.bukkit.Particle.EXPLOSION, entity.getLocation(), 10, 1, 1, 1);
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

    public static boolean isWitherColossoMinion(Entity entity) {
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
            world.spawnParticle(org.bukkit.Particle.EXPLOSION, entity.getLocation(), 5, 1, 1, 1);
            world.playSound(entity.getLocation(), org.bukkit.Sound.ENTITY_WITHER_DEATH, 2.0f, 0.5f);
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
