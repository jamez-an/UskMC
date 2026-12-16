package com.usk.breakin.managers;

import com.usk.breakin.UskBreakInPlugin;
import com.usk.breakin.domain.Beacon;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class BeaconManager {

    private final Map<UUID, Beacon> beacons = new HashMap<>();
    private final Map<UUID, Integer> activeBoundaries = new HashMap<>();
    private final HologramManager hologramManager;

    public BeaconManager(HologramManager hologramManager) {
        this.hologramManager = hologramManager;
    }

    public void loadBeacon(Beacon beacon) {
        beacons.put(beacon.getId(), beacon);
        hologramManager.createOrUpdateHologram(beacon);
    }

    public Beacon createBeacon(UUID ownerUuid, Location location, int startingLevel) {
        Beacon beacon = new Beacon(UUID.randomUUID(), ownerUuid, location, startingLevel);
        beacons.put(beacon.getId(), beacon);
        UskBreakInPlugin.getInstance().getBeaconRepository().saveBeacon(beacon);
        hologramManager.createOrUpdateHologram(beacon);
        return beacon;
    }

    public Beacon getBeacon(UUID id) {
        return beacons.get(id);
    }

    public Collection<Beacon> getAllBeacons() {
        return beacons.values();
    }

    public Beacon getBeaconAt(Location location) {
        for (Beacon beacon : beacons.values()) {
            if (!beacon.getLocation().getWorld().equals(location.getWorld())) continue;
            
            // Simplified chunk radius check based on level
            int radius = getRadiusForLevel(beacon.getLevel());
            int chunkX = location.getBlockX() >> 4;
            int chunkZ = location.getBlockZ() >> 4;
            
            int beaconChunkX = beacon.getLocation().getBlockX() >> 4;
            int beaconChunkZ = beacon.getLocation().getBlockZ() >> 4;

            if (Math.abs(chunkX - beaconChunkX) <= radius && Math.abs(chunkZ - beaconChunkZ) <= radius) {
                return beacon;
            }
        }
        return null;
    }

    private int getRadiusForLevel(int level) {
        return UskBreakInPlugin.getInstance().getConfigManager().getRadiusForLevel(level);
    }

    public void removeBeacon(UUID id) {
        beacons.remove(id);
        hologramManager.removeHologram(id);
        UskBreakInPlugin.getInstance().getBeaconRepository().deleteBeacon(id);
    }

    public void showBoundaries(Player player, Beacon beacon) {
        UUID playerId = player.getUniqueId();
        if (activeBoundaries.containsKey(playerId)) {
            hideBoundaries(player);
            return;
        }

        int taskId = UskBreakInPlugin.getInstance().getServer().getScheduler().runTaskTimer(
            UskBreakInPlugin.getInstance(),
            () -> {
                if (!player.isOnline()) {
                    Integer tid = activeBoundaries.remove(playerId);
                    if (tid != null) UskBreakInPlugin.getInstance().getServer().getScheduler().cancelTask(tid);
                    return;
                }
                spawnBoundaryParticles(player, beacon);
            },
            0L, 10L
        ).getTaskId();

        activeBoundaries.put(playerId, taskId);

        Location loc = beacon.getLocation();
        int beaconChunkX = loc.getBlockX() >> 4;
        int beaconChunkZ = loc.getBlockZ() >> 4;
        int radius = getRadiusForLevel(beacon.getLevel());
        int chunksWide = radius * 2 + 1;
        int territorySize = chunksWide * 16;
        player.sendMessage("§bFronteiras do território ativadas (§e" + chunksWide + "x" + chunksWide + " chunks, " + territorySize + "x" + territorySize + " blocos§b).");
        player.sendMessage("§7Use §e/breakin beacon boundaries§7 ou clique no beacon para desativar.");
    }

    public void hideBoundaries(Player player) {
        UUID playerId = player.getUniqueId();
        Integer taskId = activeBoundaries.remove(playerId);
        if (taskId != null) {
            UskBreakInPlugin.getInstance().getServer().getScheduler().cancelTask(taskId);
            player.sendMessage("§cFronteiras do território desativadas.");
        }
    }

    public boolean isShowingBoundaries(UUID playerId) {
        return activeBoundaries.containsKey(playerId);
    }

    public Beacon getBoundaryBeacon(UUID playerId) {
        return activeBoundaries.containsKey(playerId) ? null : null;
    }

    private void spawnBoundaryParticles(Player player, Beacon beacon) {
        Location loc = beacon.getLocation();
        World world = loc.getWorld();
        if (world == null || !player.isOnline()) return;

        int beaconChunkX = loc.getBlockX() >> 4;
        int beaconChunkZ = loc.getBlockZ() >> 4;
        int radius = getRadiusForLevel(beacon.getLevel());

        int minX = (beaconChunkX - radius) * 16;
        int maxX = (beaconChunkX + radius + 1) * 16;
        int minZ = (beaconChunkZ - radius) * 16;
        int maxZ = (beaconChunkZ + radius + 1) * 16;

        int groundY = player.getLocation().getBlockY();
        Particle.DustOptions dust = new Particle.DustOptions(Color.fromRGB(0, 220, 255), 2f);

        int step = 2;
        for (int y = groundY; y <= groundY + 2; y += 2) {
            for (int x = minX; x <= maxX; x += step) {
                player.spawnParticle(Particle.DUST, x + 0.5, y + 0.5, minZ + 0.5, 1, 0d, 0d, 0d, 0d, dust, true);
                player.spawnParticle(Particle.DUST, x + 0.5, y + 0.5, maxZ + 0.5, 1, 0d, 0d, 0d, 0d, dust, true);
            }
            for (int z = minZ; z <= maxZ; z += step) {
                player.spawnParticle(Particle.DUST, minX + 0.5, y + 0.5, z + 0.5, 1, 0d, 0d, 0d, 0d, dust, true);
                player.spawnParticle(Particle.DUST, maxX + 0.5, y + 0.5, z + 0.5, 1, 0d, 0d, 0d, 0d, dust, true);
            }
        }

        int[][] corners = {{minX, minZ}, {minX, maxZ}, {maxX, minZ}, {maxX, maxZ}};
        for (int[] c : corners) {
            for (int y = groundY; y <= groundY + 3; y++) {
                player.spawnParticle(Particle.DUST, c[0] + 0.5, y + 0.5, c[1] + 0.5, 1, 0d, 0d, 0d, 0d, dust, true);
            }
        }
    }

    public org.bukkit.inventory.ItemStack getBeaconItem(org.bukkit.plugin.Plugin plugin) {
        org.bukkit.inventory.ItemStack beaconItem = new org.bukkit.inventory.ItemStack(org.bukkit.Material.BEACON);
        org.bukkit.inventory.meta.ItemMeta meta = beaconItem.getItemMeta();
        if (meta != null) {
            meta.setDisplayName("§b§lProtection Beacon");
            java.util.List<String> lore = new java.util.ArrayList<>();
            lore.add("§7Place this block to claim");
            lore.add("§7your territory and protect");
            lore.add("§7your base from griefers.");
            meta.setLore(lore);
            org.bukkit.NamespacedKey key = new org.bukkit.NamespacedKey(plugin, "is_usk_beacon");
            meta.getPersistentDataContainer().set(key, org.bukkit.persistence.PersistentDataType.BYTE, (byte) 1);
            beaconItem.setItemMeta(meta);
        }
        return beaconItem;
    }
}
