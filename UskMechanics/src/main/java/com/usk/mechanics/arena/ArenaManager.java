package com.usk.mechanics.arena;

import com.usk.mechanics.UskMechanics;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.*;

public class ArenaManager {

    private final UskMechanics plugin;
    private final Map<String, Arena> arenas;
    private final Map<String, ArenaSnapshot> snapshots;

    public ArenaManager(UskMechanics plugin) {
        this.plugin = plugin;
        this.arenas = new HashMap<>();
        this.snapshots = new HashMap<>();
        loadArenas();
    }

    public void loadArenas() {
        arenas.clear();
        if (!plugin.getConfig().contains("arenas")) return;
        for (String key : plugin.getConfig().getConfigurationSection("arenas").getKeys(false)) {
            String data = plugin.getConfig().getString("arenas." + key);
            Arena arena = Arena.fromConfig(key, data);
            if (arena != null) {
                arena.setProtectionEnabled(plugin.getConfig().getBoolean("arena-protection." + key, true));
                loadSpawnPoints(arena, key);
                arenas.put(key.toLowerCase(), arena);
            }
        }
        plugin.getLogger().info("Loaded " + arenas.size() + " arenas.");
    }

    private void loadSpawnPoints(Arena arena, String configKey) {
        List<String> raw = plugin.getConfig().getStringList("arena-spawns." + configKey);
        for (String s : raw) {
            String[] parts = s.split(";");
            if (parts.length < 4) continue;
            try {
                World w = Bukkit.getWorld(parts[0]);
                if (w == null) continue;
                double x = Double.parseDouble(parts[1]);
                double y = Double.parseDouble(parts[2]);
                double z = Double.parseDouble(parts[3]);
                float yaw = parts.length > 4 ? Float.parseFloat(parts[4]) : 0;
                float pitch = parts.length > 5 ? Float.parseFloat(parts[5]) : 0;
                arena.addSpawnPoint(new Location(w, x, y, z, yaw, pitch));
            } catch (NumberFormatException ignored) {}
        }
    }

    public void saveSpawnPoints(Arena arena) {
        String key = "arena-spawns." + arena.getName();
        plugin.getConfig().set(key, null);
        List<String> raw = new ArrayList<>();
        for (Location loc : arena.getSpawnPoints()) {
            raw.add(loc.getWorld().getName() + ";" + loc.getX() + ";" + loc.getY() + ";" + loc.getZ()
                + ";" + loc.getYaw() + ";" + loc.getPitch());
        }
        plugin.getConfig().set(key, raw);
        plugin.saveConfig();
    }

    public void saveArenas() {
        for (Arena arena : arenas.values()) {
            plugin.getConfig().set("arenas." + arena.getName(), arena.toConfigString());
            plugin.getConfig().set("arena-protection." + arena.getName(), arena.isProtectionEnabled());
        }
        plugin.saveConfig();
    }

    public boolean createArena(String name, String world, int x1, int y1, int z1, int x2, int y2, int z2) {
        if (arenas.containsKey(name.toLowerCase())) return false;
        Arena arena = new Arena(name, world, x1, y1, z1, x2, y2, z2);
        arenas.put(name.toLowerCase(), arena);
        plugin.getConfig().set("arenas." + name, arena.toConfigString());
        plugin.getConfig().set("arena-protection." + name, true);
        plugin.saveConfig();
        return true;
    }

    public boolean deleteArena(String name) {
        Arena removed = arenas.remove(name.toLowerCase());
        if (removed == null) return false;
        plugin.getConfig().set("arenas." + name, null);
        plugin.getConfig().set("arena-protection." + name, null);
        plugin.getConfig().set("arena-spawns." + name, null);
        plugin.saveConfig();
        return true;
    }

    public Arena getArena(String name) {
        return arenas.get(name.toLowerCase());
    }

    public Collection<Arena> getArenas() {
        return arenas.values();
    }

    public Arena getArenaAt(Location loc) {
        for (Arena arena : arenas.values()) {
            if (arena.contains(loc)) return arena;
        }
        return null;
    }

    public boolean isProtected(Location loc) {
        Arena arena = getArenaAt(loc);
        return arena != null && arena.isProtectionEnabled();
    }

    public boolean toggleProtection(String name) {
        Arena arena = getArena(name);
        if (arena == null) return false;
        arena.setProtectionEnabled(!arena.isProtectionEnabled());
        plugin.getConfig().set("arena-protection." + name, arena.isProtectionEnabled());
        plugin.saveConfig();
        return arena.isProtectionEnabled();
    }

    public void captureSnapshot(String arenaName) {
        Arena arena = getArena(arenaName);
        if (arena == null) return;
        ArenaSnapshot snapshot = new ArenaSnapshot(arena);
        snapshot.capture();
        snapshots.put(arenaName.toLowerCase(), snapshot);
        plugin.getLogger().info("Snapshot captured for arena " + arenaName + " (" + snapshot.getBlockCount() + " blocks)");
    }

    public void restoreArena(String arenaName, Runnable onComplete) {
        ArenaSnapshot snapshot = snapshots.get(arenaName.toLowerCase());
        if (snapshot == null) {
            plugin.getLogger().warning("restoreArena: snapshot para '" + arenaName + "' não encontrado!");
            if (onComplete != null) onComplete.run();
            return;
        }
        int blocksPerTick = plugin.getConfig().getInt("raid.regen-blocks-per-tick", 500);
        plugin.getLogger().info("restoreArena: iniciando restauração de '" + arenaName + "'");
        snapshot.restore(plugin, blocksPerTick, onComplete);
    }

    public boolean hasSnapshot(String arenaName) {
        return snapshots.containsKey(arenaName.toLowerCase());
    }
}

