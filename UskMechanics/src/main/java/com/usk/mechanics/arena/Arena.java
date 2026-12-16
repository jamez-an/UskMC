package com.usk.mechanics.arena;

import org.bukkit.Location;
import org.bukkit.World;

import java.util.ArrayList;
import java.util.List;

public class Arena {

    private final String name;
    private final String worldName;
    private final int x1, y1, z1;
    private final int x2, y2, z2;
    private boolean protectionEnabled;
    private final List<Location> spawnPoints;

    public Arena(String name, String worldName, int x1, int y1, int z1, int x2, int y2, int z2) {
        this.name = name;
        this.worldName = worldName;
        this.x1 = Math.min(x1, x2);
        this.y1 = Math.min(y1, y2);
        this.z1 = Math.min(z1, z2);
        this.x2 = Math.max(x1, x2);
        this.y2 = Math.max(y1, y2);
        this.z2 = Math.max(z1, z2);
        this.protectionEnabled = true;
        this.spawnPoints = new ArrayList<>();
    }

    public String getName() { return name; }
    public String getWorldName() { return worldName; }
    public int getX1() { return x1; }
    public int getY1() { return y1; }
    public int getZ1() { return z1; }
    public int getX2() { return x2; }
    public int getY2() { return y2; }
    public int getZ2() { return z2; }

    public boolean isProtectionEnabled() { return protectionEnabled; }
    public void setProtectionEnabled(boolean enabled) { this.protectionEnabled = enabled; }

    public boolean contains(Location loc) {
        if (loc == null || loc.getWorld() == null) return false;
        if (!loc.getWorld().getName().equals(worldName)) return false;
        int x = loc.getBlockX();
        int y = loc.getBlockY();
        int z = loc.getBlockZ();
        return x >= x1 && x <= x2 && y >= y1 && y <= y2 && z >= z1 && z <= z2;
    }

    public Location getCenter(World world) {
        return new Location(world, (x1 + x2) / 2.0, (y1 + y2) / 2.0, (z1 + z2) / 2.0);
    }

    public Location getSpawnCenter(World world) {
        return new Location(world, (x1 + x2) / 2.0, y1 + 2, (z1 + z2) / 2.0);
    }

    public List<Location> getSpawnPoints() { return spawnPoints; }

    public void addSpawnPoint(Location loc) {
        spawnPoints.add(loc.clone());
    }

    public boolean removeSpawnPoint(int index) {
        if (index < 0 || index >= spawnPoints.size()) return false;
        spawnPoints.remove(index);
        return true;
    }

    public void clearSpawnPoints() { spawnPoints.clear(); }

    public String toConfigString() {
        return worldName + ";" + x1 + ";" + y1 + ";" + z1 + ";" + x2 + ";" + y2 + ";" + z2;
    }

    public static Arena fromConfig(String name, String data) {
        String[] parts = data.split(";");
        if (parts.length != 7) return null;
        try {
            return new Arena(name, parts[0],
                Integer.parseInt(parts[1]), Integer.parseInt(parts[2]), Integer.parseInt(parts[3]),
                Integer.parseInt(parts[4]), Integer.parseInt(parts[5]), Integer.parseInt(parts[6]));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
