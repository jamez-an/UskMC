package com.usk.breakin.config;

import com.usk.breakin.UskBreakInPlugin;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ConfigManager {

    private final UskBreakInPlugin plugin;

    public ConfigManager(UskBreakInPlugin plugin) {
        this.plugin = plugin;
    }

    public FileConfiguration getConfig() {
        return plugin.getConfig();
    }

    public double getBeaconBasePrice() {
        return getConfig().getDouble("beacon.base-price", 10000.0);
    }

    public double getBeaconRepairCost() {
        return getConfig().getDouble("beacon.repair-cost", 5000.0);
    }

    public int getRadiusForLevel(int level) {
        int radius = getConfig().getInt("beacon.levels." + level + ".radius", 0);
        if (radius == 0) {
            if (level == 1) return 3;
            if (level == 2) return 9;
            if (level >= 3) return 15;
        }
        return radius;
    }

    public int getMaxBeaconLevel() {
        int max = 1;
        for (String key : getConfig().getConfigurationSection("beacon.levels").getKeys(false)) {
            int lvl = Integer.parseInt(key);
            if (lvl > max) max = lvl;
        }
        return max;
    }

    public double getUpgradeCost(int level) {
        return getConfig().getDouble("beacon.levels." + level + ".upgrade-cost", 0.0);
    }

    public Map<Material, Integer> getRequiredItemsForLevel(int level) {
        Map<Material, Integer> items = new HashMap<>();
        List<String> raw = getConfig().getStringList("beacon.levels." + level + ".required-items");
        if (raw == null) return items;
        for (String entry : raw) {
            String[] parts = entry.split(":");
            if (parts.length == 2) {
                try {
                    Material mat = Material.valueOf(parts[0]);
                    int count = Integer.parseInt(parts[1]);
                    items.put(mat, count);
                } catch (IllegalArgumentException ignored) {}
            }
        }
        return items;
    }

    public int getMaxRaidDuration() {
        return getConfig().getInt("raid.max-duration", 1800);
    }

    public int getChillDuration() {
        return getConfig().getInt("raid.chill-duration", 600);
    }

    public int getStealMaxBlocksBroken() {
        return getConfig().getInt("raid.steal.max-blocks-broken", 10);
    }

    public int getStealMaxBlocksPlaced() {
        return getConfig().getInt("raid.steal.max-blocks-placed", 20);
    }

    public boolean isFreeBlock(String materialName) {
        return getConfig().getStringList("raid.steal.free-blocks").contains(materialName);
    }

    public int getPhase1Duration() {
        return getConfig().getInt("raid-phases.phase-1-duration", 600);
    }

    public int getPhase2Duration() {
        return getConfig().getInt("raid-phases.phase-2-duration", 600);
    }

    public long getSpawnInterval(int phase) {
        return getConfig().getLong("raid-phases.spawn-intervals.phase-" + phase, phase == 1 ? 200L : phase == 2 ? 120L : 60L);
    }

    public int getMobsPerWave(int phase) {
        return getConfig().getInt("raid-phases.mobs-per-wave.phase-" + phase, phase == 1 ? 2 : phase == 2 ? 3 : 4);
    }

    public long getPotionInterval() {
        return getConfig().getLong("raid-phases.potion-interval", 100L);
    }

    public long getShulkerInterval() {
        return getConfig().getLong("raid-phases.shulker-interval", 80L);
    }

    public double getHealthPerLevel() {
        return getConfig().getDouble("level-scaling.health-per-level", 0.35);
    }

    public double getSpawnCountPerLevel() {
        return getConfig().getDouble("level-scaling.spawn-count-per-level", 0.5);
    }

    public double getSpeedPerLevel() {
        return getConfig().getDouble("level-scaling.speed-per-level", 0.15);
    }

    public double getShulkerSpeedPerLevel() {
        return getConfig().getDouble("level-scaling.shulker-speed-per-level", 0.2);
    }
}
