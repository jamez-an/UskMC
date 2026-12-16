package com.usk.breakin.managers;

import com.usk.breakin.UskBreakInPlugin;
import com.usk.breakin.domain.Beacon;
import com.usk.breakin.domain.Raid;
import com.usk.breakin.domain.RaidState;
import com.usk.breakin.domain.RaidType;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public class RaidManager {

    private final UskBreakInPlugin plugin;
    private final Map<UUID, Raid> activeRaids = new HashMap<>();
    private final Map<UUID, BossBar> raidBossBars = new HashMap<>();
    private BukkitRunnable raidTicker;

    public RaidManager(UskBreakInPlugin plugin) { this.plugin = plugin; startTicker(); }

    private void startTicker() {
        raidTicker = new BukkitRunnable() {
            @Override
            public void run() {
                long now = System.currentTimeMillis();
                Iterator<Map.Entry<UUID, Raid>> it = activeRaids.entrySet().iterator();
                while (it.hasNext()) {
                    Map.Entry<UUID, Raid> entry = it.next();
                    Raid raid = entry.getValue();
                    Beacon beacon = plugin.getBeaconManager().getBeacon(raid.getBeaconId());
                    long durationMs = plugin.getConfigManager().getMaxRaidDuration() * 1000L;
                    long elapsed = now - raid.getStartTime();
                    long remaining = durationMs - elapsed;

                    if (remaining <= 0) {
                        endRaidAndStartChill(raid, beacon);
                        it.remove();
                        plugin.getProgressiveDefenseManager().cleanupRaid(raid.getId());
                        continue;
                    }

                    String barTitle = "§cRaid: " + (remaining / 1000) + "s";
                    BarColor color = remaining > 60000 ? BarColor.RED : BarColor.YELLOW;
                    updateBossBar(raid, barTitle, color, (double) remaining / durationMs);

                    // Phase-based defense tick
                    if (beacon != null && raid.getState() == RaidState.ACTIVE) {
                        plugin.getProgressiveDefenseManager().tick(raid, beacon);
                    }

                    if (beacon != null && beacon.isExposed() && raid.getState() == RaidState.ACTIVE) {
                        endRaidAndStartChill(raid, beacon);
                        it.remove();
                        plugin.getProgressiveDefenseManager().cleanupRaid(raid.getId());
                    }
                }
            }
        };
        raidTicker.runTaskTimer(plugin, 20L, 20L);
    }

    private void updateBossBar(Raid raid, String title, BarColor color, double progress) {
        BossBar bar = raidBossBars.get(raid.getId());
        if (bar == null) {
            bar = Bukkit.createBossBar(new NamespacedKey(plugin, "raid_" + raid.getId()), title, color, BarStyle.SOLID);
            raidBossBars.put(raid.getId(), bar);
        }
        bar.setTitle(title);
        bar.setColor(color);
        bar.setProgress(Math.max(0, Math.min(1, progress)));
        for (UUID pid : raid.getParticipants().keySet()) {
            Player p = Bukkit.getPlayer(pid);
            if (p != null && p.isOnline() && !bar.getPlayers().contains(p)) {
                bar.addPlayer(p);
            }
        }
    }

    private void broadcastToRaid(Raid raid, String message) {
        for (UUID pid : raid.getParticipants().keySet()) {
            Player p = Bukkit.getPlayer(pid);
            if (p != null && p.isOnline()) p.sendMessage(message);
        }
    }

    private void endRaidAndStartChill(Raid raid, Beacon beacon) {
        raid.setState(RaidState.ENDED);
        raid.setEndTime(System.currentTimeMillis());
        BossBar bar = raidBossBars.remove(raid.getId());
        if (bar != null) bar.removeAll();

        if (beacon != null) {
            beacon.setRaidEndTime(System.currentTimeMillis());
            beacon.save();
        }

        // Teleport attackers out of territory
        int radius = plugin.getConfigManager().getRadiusForLevel(beacon != null ? beacon.getLevel() : 1);
        Location beaconLoc = beacon != null ? beacon.getLocation() : null;

        for (UUID pid : raid.getParticipants().keySet()) {
            Player p = Bukkit.getPlayer(pid);
            if (p != null && p.isOnline()) {
                if (beaconLoc != null) {
                    int minX = ((beaconLoc.getBlockX() >> 4) - radius) * 16;
                    int maxX = ((beaconLoc.getBlockX() >> 4) + radius + 1) * 16;
                    int minZ = ((beaconLoc.getBlockZ() >> 4) - radius) * 16;
                    int maxZ = ((beaconLoc.getBlockZ() >> 4) + radius + 1) * 16;
                    int x = p.getLocation().getBlockX();
                    int z = p.getLocation().getBlockZ();
                    if (x >= minX && x <= maxX && z >= minZ && z <= maxZ) {
                        Location safe = findSafeLocation(p.getWorld(), beaconLoc, radius + 1);
                        p.teleport(safe);
                    }
                }
                p.sendMessage("§eA raid terminou! O território entrou em modo chill por 10 minutos.");
            }
        }
    }

    private Location findSafeLocation(World world, Location center, int chunksOut) {
        int bx = center.getBlockX() + (chunksOut * 16);
        int bz = center.getBlockZ() + (chunksOut * 16);
        int y = world.getHighestBlockYAt(bx, bz);
        return new Location(world, bx + 0.5, y + 1, bz + 0.5);
    }

    public Raid startRaid(UUID beaconId, UUID attackerUuid, RaidType type) {
        if (getRaidForBeacon(beaconId) != null) return null;
        Beacon beacon = plugin.getBeaconManager().getBeacon(beaconId);
        if (beacon == null) return null;
        if (!beacon.isProtected()) {
            if (beacon.isInChill()) return null;
            // If exposed, allow anyone to break in directly (no raid needed)
        }

        long startTime = System.currentTimeMillis();
        Raid raid = new Raid(UUID.randomUUID(), beaconId, RaidState.ACTIVE, type, startTime);
        raid.addParticipant(attackerUuid, com.usk.breakin.domain.ParticipantRole.ATTACKER);
        activeRaids.put(raid.getId(), raid);

        for (UUID memberId : beacon.getMembers().keySet()) {
            raid.addParticipant(memberId, com.usk.breakin.domain.ParticipantRole.DEFENDER);
        }
        raid.addParticipant(beacon.getOwnerUuid(), com.usk.breakin.domain.ParticipantRole.DEFENDER);
        broadcastToRaid(raid, "§c[WARNING] A " + type.name() + " raid has been declared against your beacon!");

        // Initial defense spawn
        int attackerCount = countAttackers(raid);
        plugin.getProgressiveDefenseManager().spawnDefenseMobs(raid, beacon, attackerCount);

        return raid;
    }

    private int countAttackers(Raid raid) {
        return (int) raid.getParticipants().values().stream()
                .filter(r -> r == com.usk.breakin.domain.ParticipantRole.ATTACKER)
                .count();
    }

    public void addParticipant(UUID raidId, UUID playerUuid, com.usk.breakin.domain.ParticipantRole role) {
        Raid raid = getRaid(raidId);
        if (raid != null) raid.addParticipant(playerUuid, role);
    }

    public Raid getRaid(UUID id) { return activeRaids.get(id); }

    public Raid getRaidForBeacon(UUID beaconId) {
        return activeRaids.values().stream()
                .filter(r -> r.getBeaconId().equals(beaconId))
                .findFirst().orElse(null);
    }

    public Collection<Raid> getActiveRaids() { return activeRaids.values(); }

    public void endRaid(UUID id) {
        Raid raid = getRaid(id);
        if (raid != null) {
            raid.setState(RaidState.ENDED);
            raid.setEndTime(System.currentTimeMillis());
            BossBar bar = raidBossBars.remove(id);
            if (bar != null) bar.removeAll();
            activeRaids.remove(id);
        }
    }

    public void cleanup() {
        if (raidTicker != null) raidTicker.cancel();
        for (BossBar bar : raidBossBars.values()) bar.removeAll();
        raidBossBars.clear();
        plugin.getProgressiveDefenseManager().cleanup();
    }
}
