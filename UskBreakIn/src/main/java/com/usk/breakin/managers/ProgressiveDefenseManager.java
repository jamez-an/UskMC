package com.usk.breakin.managers;

import com.usk.breakin.UskBreakInPlugin;
import com.usk.breakin.domain.Beacon;
import com.usk.breakin.domain.ParticipantRole;
import com.usk.breakin.domain.Raid;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.ShulkerBullet;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ProgressiveDefenseManager {

    private final UskBreakInPlugin plugin;

    // Per-raid state
    private final Map<UUID, List<UUID>> raidDefenseMobs = new HashMap<>();
    private final Map<UUID, Long> lastSpawnTime = new HashMap<>();
    private final Map<UUID, Long> lastPotionTime = new HashMap<>();
    private final Map<UUID, Long> lastShulkerTime = new HashMap<>();
    private final Map<UUID, Integer> lastPhase = new HashMap<>();
    private final Map<UUID, Long> lastGlowTime = new HashMap<>();
    private final Map<UUID, Boolean> markersSpawned = new HashMap<>();
    private final Map<UUID, List<UUID>> raidGlowMarkers = new HashMap<>();

    private static final long GLOW_INTERVAL = 100L;

    public ProgressiveDefenseManager(UskBreakInPlugin plugin) {
        this.plugin = plugin;
    }

    public int getPhase(long elapsedSeconds) {
        int p1 = plugin.getConfigManager().getPhase1Duration();
        int p2 = plugin.getConfigManager().getPhase2Duration();
        if (elapsedSeconds < p1) return 1;
        if (elapsedSeconds < p1 + p2) return 2;
        return 3;
    }

    public void tick(Raid raid, Beacon beacon) {
        long now = System.currentTimeMillis();
        long elapsedSeconds = (now - raid.getStartTime()) / 1000L;

        int phase = getPhase(elapsedSeconds);
        Integer prevPhase = lastPhase.get(raid.getId());
        if (prevPhase == null || prevPhase != phase) {
            lastPhase.put(raid.getId(), phase);
            broadcastPhaseChange(raid, phase);
        }

        handleGlowEffects(raid, beacon, now);
        handleSpawning(raid, beacon, phase, now);
        if (phase >= 2) {
            handlePotionEffects(raid, now);
        }
        if (phase >= 3) {
            handleShulkerBullets(raid, beacon, now);
        }
    }

    private void broadcastPhaseChange(Raid raid, int phase) {
        String msg = "";
        switch (phase) {
            case 1: msg = "§e⚔ Fase 1: Defesas básicas ativadas!"; break;
            case 2: msg = "§6⚔ Fase 2: Reforços chegando! Efeitos de poção ativados!"; break;
            case 3: msg = "§c⚔ Fase 3: DEFESAS MÁXIMAS! Balas de Shulker e mobs de elite!"; break;
        }
        for (UUID pid : raid.getParticipants().keySet()) {
            Player p = plugin.getServer().getPlayer(pid);
            if (p != null && p.isOnline()) {
                p.sendMessage(msg);
                p.playSound(p.getLocation(), org.bukkit.Sound.ENTITY_ENDER_DRAGON_GROWL, 1f, 1f);
            }
        }
    }

    private void handleSpawning(Raid raid, Beacon beacon, int phase, long now) {
        long lastSpawn = lastSpawnTime.getOrDefault(raid.getId(), 0L);
        int level = beacon.getLevel();
        long interval = getAdjustedSpawnInterval(phase, level);
        if (now - lastSpawn < interval) return;

        lastSpawnTime.put(raid.getId(), now);

        int baseMobs = plugin.getConfigManager().getMobsPerWave(phase);
        int mobCount = (int) Math.ceil(baseMobs * getLevelSpawnMultiplier(level));

        List<Player> attackers = getAttackersInWorld(raid, beacon);
        if (attackers.isEmpty()) return;

        World world = beacon.getLocation().getWorld();
        if (world == null) return;

        double healthMultiplier = getLevelHealthMultiplier(level);

        for (int i = 0; i < mobCount; i++) {
            Player target = attackers.get(i % attackers.size());
            Location spawnLoc = findSpawnLocation(target, beacon);

            EntityType type = pickMobForPhase(phase, level);
            if (type == null) continue;

            LivingEntity entity = (LivingEntity) world.spawnEntity(spawnLoc, type);
            trackMob(raid.getId(), entity.getUniqueId());

            double baseHealth = getBaseHealth(type);
            double hp = baseHealth * healthMultiplier;
            entity.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH).setBaseValue(hp);
            entity.setHealth(hp);

            entity.setCustomName("§cDefensor §7(F" + phase + ")");
            entity.setCustomNameVisible(true);
            entity.getEquipment().clear();
        }
    }

    private Location findSpawnLocation(Player target, Beacon beacon) {
        Location loc = target.getLocation().clone().add(
                (Math.random() - 0.5) * 10,
                1,
                (Math.random() - 0.5) * 10
        );
        if (loc.getBlock().getType().isSolid() || loc.clone().add(0, 1, 0).getBlock().getType().isSolid()) {
            loc = beacon.getLocation().clone().add(
                    (Math.random() - 0.5) * 14,
                    1,
                    (Math.random() - 0.5) * 14
            );
        }
        return loc;
    }

    private void handlePotionEffects(Raid raid, long now) {
        long last = lastPotionTime.getOrDefault(raid.getId(), 0L);
        long interval = plugin.getConfigManager().getPotionInterval();
        if (now - last < interval) return;
        lastPotionTime.put(raid.getId(), now);

        for (UUID pid : raid.getParticipants().keySet()) {
            if (raid.getParticipants().get(pid) != ParticipantRole.ATTACKER) continue;
            Player p = plugin.getServer().getPlayer(pid);
            if (p == null || !p.isOnline()) continue;

            applyRandomEffect(p);
        }
    }

    @SuppressWarnings("deprecation")
    private void applyRandomEffect(Player player) {
        int r = (int) (Math.random() * 5);
        switch (r) {
            case 0: player.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 40, 0)); break;
            case 1: player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 0)); break;
            case 2: player.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 100, 0)); break;
            case 3: player.addPotionEffect(new PotionEffect(PotionEffectType.POISON, 60, 0)); break;
            case 4: player.addPotionEffect(new PotionEffect(PotionEffectType.HUNGER, 120, 1)); break;
        }
    }

    private void handleShulkerBullets(Raid raid, Beacon beacon, long now) {
        long last = lastShulkerTime.getOrDefault(raid.getId(), 0L);
        long baseInterval = plugin.getConfigManager().getShulkerInterval();
        long interval = (long) (baseInterval / getLevelSpeedMultiplier(beacon.getLevel()));
        if (now - last < interval) return;
        lastShulkerTime.put(raid.getId(), now);

        World world = beacon.getLocation().getWorld();
        if (world == null) return;

        for (UUID pid : raid.getParticipants().keySet()) {
            if (raid.getParticipants().get(pid) != ParticipantRole.ATTACKER) continue;
            Player p = plugin.getServer().getPlayer(pid);
            if (p == null || !p.isOnline() || !p.getWorld().equals(world)) continue;

            // Spawn shulker bullet near the player (from above or behind)
            Location origin = p.getLocation().clone().add(
                    (Math.random() - 0.5) * 6,
                    3 + Math.random() * 4,
                    (Math.random() - 0.5) * 6
            );
            ShulkerBullet bullet = (ShulkerBullet) world.spawnEntity(origin, EntityType.SHULKER_BULLET);
            bullet.setTarget(p);
            bullet.setCustomName("§cRaidBullet");
            bullet.setCustomNameVisible(false);
        }
    }

    private void handleGlowEffects(Raid raid, Beacon beacon, long now) {
        long last = lastGlowTime.getOrDefault(raid.getId(), 0L);
        if (now - last < GLOW_INTERVAL) return;
        lastGlowTime.put(raid.getId(), now);

        World world = beacon.getLocation().getWorld();
        if (world == null) return;

        // Glow all participants (attackers + defenders) in territory
        for (UUID pid : raid.getParticipants().keySet()) {
            Player p = plugin.getServer().getPlayer(pid);
            if (p == null || !p.isOnline() || !p.getWorld().equals(world)) continue;
            Beacon at = plugin.getBeaconManager().getBeaconAt(p.getLocation());
            if (at != null && at.getId().equals(beacon.getId())) {
                p.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 120, 0, false, false));
            }
        }

        // Glow all defense mobs (visible through walls to everyone)
        List<UUID> mobs = raidDefenseMobs.get(raid.getId());
        if (mobs != null) {
            for (UUID mobId : mobs) {
                org.bukkit.entity.Entity e = plugin.getServer().getEntity(mobId);
                if (e instanceof LivingEntity) {
                    ((LivingEntity) e).addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 120, 0, false, false));
                }
            }
        }

        // Spawn glow markers on blocks once per raid
        if (Boolean.TRUE.equals(markersSpawned.get(raid.getId()))) return;
        markersSpawned.put(raid.getId(), true);

        spawnBlockGlowMarkers(raid, beacon, world);
    }

    private void spawnBlockGlowMarkers(Raid raid, Beacon beacon, World world) {
        int radius = plugin.getConfigManager().getRadiusForLevel(beacon.getLevel());
        Location center = beacon.getLocation();
        int cx = center.getBlockX();
        int cz = center.getBlockZ();
        int cy = center.getBlockY();

        List<Location> glowBlocks = new ArrayList<>();

        // Add the beacon block itself
        glowBlocks.add(center.clone());

        // Scan for chests / barrels in territory (only loaded chunks)
        for (int x = cx - radius; x <= cx + radius; x++) {
            for (int z = cz - radius; z <= cz + radius; z++) {
                if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;
                for (int y = cy - 5; y <= cy + 5; y++) {
                    Location loc = new Location(world, x, y, z);
                    Material mat = loc.getBlock().getType();
                    if (mat == Material.CHEST || mat == Material.TRAPPED_CHEST || mat == Material.BARREL) {
                        glowBlocks.add(loc);
                    }
                }
            }
        }

        List<UUID> markerIds = new ArrayList<>();
        for (Location loc : glowBlocks) {
            org.bukkit.entity.ArmorStand stand = (org.bukkit.entity.ArmorStand) world.spawnEntity(
                    loc.clone().add(0.5, 0, 0.5), EntityType.ARMOR_STAND
            );
            stand.setInvisible(true);
            stand.setInvulnerable(true);
            stand.setSilent(true);
            stand.setMarker(true);
            stand.setSmall(true);
            stand.setGravity(false);
            stand.setCanPickupItems(false);
            stand.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, Integer.MAX_VALUE, 0, false, false));
            markerIds.add(stand.getUniqueId());
        }

        raidGlowMarkers.put(raid.getId(), markerIds);
    }

    public void spawnDefenseMobs(Raid raid, Beacon beacon, int attackerCount) {
        // Initial spawn when raid starts — spawns phase 1 wave immediately
        long now = System.currentTimeMillis();
        lastSpawnTime.put(raid.getId(), 0L);
        handleSpawning(raid, beacon, 1, now);
    }

    private EntityType pickMobForPhase(int phase, int beaconLevel) {
        double r = Math.random();
        switch (phase) {
            case 1:
                if (beaconLevel <= 1) {
                    if (r < 0.7) return EntityType.ZOMBIE;
                    if (r < 0.9) return EntityType.SKELETON;
                    return EntityType.SPIDER;
                } else if (beaconLevel == 2) {
                    if (r < 0.4) return EntityType.ZOMBIE;
                    if (r < 0.6) return EntityType.SKELETON;
                    if (r < 0.85) return EntityType.PILLAGER;
                    return EntityType.SPIDER;
                } else {
                    if (r < 0.3) return EntityType.ZOMBIE;
                    if (r < 0.5) return EntityType.PILLAGER;
                    if (r < 0.7) return EntityType.VINDICATOR;
                    if (r < 0.85) return EntityType.SKELETON;
                    return EntityType.SPIDER;
                }
            case 2:
                if (beaconLevel <= 2) {
                    if (r < 0.25) return EntityType.VINDICATOR;
                    if (r < 0.45) return EntityType.PILLAGER;
                    if (r < 0.65) return EntityType.ZOMBIE;
                    if (r < 0.85) return EntityType.ENDERMAN;
                    return EntityType.SKELETON;
                } else {
                    if (r < 0.2) return EntityType.EVOKER;
                    if (r < 0.4) return EntityType.VINDICATOR;
                    if (r < 0.55) return EntityType.RAVAGER;
                    if (r < 0.7) return EntityType.ENDERMAN;
                    if (r < 0.85) return EntityType.PILLAGER;
                    return EntityType.ZOMBIE;
                }
            case 3:
                if (beaconLevel <= 2) {
                    if (r < 0.2) return EntityType.EVOKER;
                    if (r < 0.4) return EntityType.VINDICATOR;
                    if (r < 0.55) return EntityType.RAVAGER;
                    if (r < 0.7) return EntityType.ENDERMAN;
                    if (r < 0.85) return EntityType.PILLAGER;
                    return EntityType.WITCH;
                } else {
                    if (r < 0.15) return EntityType.EVOKER;
                    if (r < 0.30) return EntityType.VINDICATOR;
                    if (r < 0.45) return EntityType.RAVAGER;
                    if (r < 0.60) return EntityType.IRON_GOLEM;
                    if (r < 0.70) return EntityType.ENDERMAN;
                    if (r < 0.85) return EntityType.WITCH;
                    return EntityType.VEX;
                }
            default:
                return EntityType.ZOMBIE;
        }
    }

    private double getBaseHealth(EntityType type) {
        switch (type) {
            case ZOMBIE: return 40.0;
            case SKELETON: return 30.0;
            case SPIDER: return 32.0;
            case PILLAGER: return 48.0;
            case VINDICATOR: return 56.0;
            case EVOKER: return 48.0;
            case RAVAGER: return 200.0;
            case IRON_GOLEM: return 200.0;
            case ENDERMAN: return 80.0;
            case WITCH: return 52.0;
            case VEX: return 28.0;
            default: return 40.0;
        }
    }

    private long getAdjustedSpawnInterval(int phase, int beaconLevel) {
        long base = plugin.getConfigManager().getSpawnInterval(phase);
        double speedMult = 1.0 + (beaconLevel - 1) * plugin.getConfigManager().getSpeedPerLevel();
        return (long) (base / speedMult);
    }

    private double getLevelSpawnMultiplier(int beaconLevel) {
        return 1.0 + (beaconLevel - 1) * plugin.getConfigManager().getSpawnCountPerLevel();
    }

    private double getLevelHealthMultiplier(int beaconLevel) {
        return 1.0 + (beaconLevel - 1) * plugin.getConfigManager().getHealthPerLevel();
    }

    private double getLevelSpeedMultiplier(int beaconLevel) {
        return 1.0 + (beaconLevel - 1) * plugin.getConfigManager().getShulkerSpeedPerLevel();
    }

    private List<Player> getAttackersInWorld(Raid raid, Beacon beacon) {
        World world = beacon.getLocation().getWorld();
        List<Player> attackers = new ArrayList<>();
        for (UUID pid : raid.getParticipants().keySet()) {
            if (raid.getParticipants().get(pid) != ParticipantRole.ATTACKER) continue;
            Player p = plugin.getServer().getPlayer(pid);
            if (p != null && p.isOnline() && p.getWorld().equals(world)) {
                attackers.add(p);
            }
        }
        return attackers;
    }

    private void trackMob(UUID raidId, UUID mobId) {
        raidDefenseMobs.computeIfAbsent(raidId, k -> new ArrayList<>()).add(mobId);
    }

    public boolean isDefenseMob(UUID mobId) {
        for (List<UUID> mobs : raidDefenseMobs.values()) {
            if (mobs.contains(mobId)) return true;
        }
        return false;
    }

    public void removeDefenseMob(UUID mobId) {
        for (List<UUID> mobs : raidDefenseMobs.values()) {
            mobs.remove(mobId);
        }
    }

    public void cleanupRaid(UUID raidId) {
        List<UUID> mobs = raidDefenseMobs.remove(raidId);
        if (mobs != null) {
            for (UUID mobId : mobs) {
                org.bukkit.entity.Entity e = plugin.getServer().getEntity(mobId);
                if (e != null) e.remove();
            }
        }
        // Remove glow markers
        List<UUID> markers = raidGlowMarkers.remove(raidId);
        if (markers != null) {
            for (UUID markerId : markers) {
                org.bukkit.entity.Entity e = plugin.getServer().getEntity(markerId);
                if (e != null) e.remove();
            }
        }
        lastSpawnTime.remove(raidId);
        lastPotionTime.remove(raidId);
        lastShulkerTime.remove(raidId);
        lastPhase.remove(raidId);
        lastGlowTime.remove(raidId);
        markersSpawned.remove(raidId);
    }

    public void cleanup() {
        for (UUID raidId : raidDefenseMobs.keySet()) {
            cleanupRaid(raidId);
        }
    }

    public int getActiveMobCount() {
        int count = 0;
        for (List<UUID> mobs : raidDefenseMobs.values()) {
            count += mobs.size();
        }
        return count;
    }
}
