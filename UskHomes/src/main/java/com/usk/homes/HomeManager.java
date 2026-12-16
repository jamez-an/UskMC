package com.usk.homes;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;

public class HomeManager {

    private final UskHomes plugin;
    // Map: Owner UUID -> Map<HomeName (lowercase), Home>
    private final Map<UUID, Map<String, Home>> homes;

    public HomeManager(UskHomes plugin) {
        this.plugin = plugin;
        this.homes = new HashMap<>();
    }

    public void loadAll() {
        Connection conn = plugin.getDatabaseManager().getConnection();
        if (conn == null) {
            plugin.getLogger().warning("Cannot load homes: connection is null.");
            return;
        }

        int count = 0;
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM homes");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String id = rs.getString("id");
                UUID ownerUuid = UUID.fromString(rs.getString("owner_uuid"));
                String name = rs.getString("name");
                String world = rs.getString("world");
                double x = rs.getDouble("x");
                double y = rs.getDouble("y");
                double z = rs.getDouble("z");
                float yaw = rs.getFloat("yaw");
                float pitch = rs.getFloat("pitch");

                Home home = new Home(id, ownerUuid, name, world, x, y, z, yaw, pitch);
                homes.computeIfAbsent(ownerUuid, k -> new HashMap<>()).put(name.toLowerCase(), home);
                count++;
            }
            plugin.getLogger().info("Loaded " + count + " homes from database.");
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to load homes!");
            e.printStackTrace();
        }
    }

    public Home getHome(UUID ownerUuid, String name) {
        Map<String, Home> playerHomes = homes.get(ownerUuid);
        if (playerHomes == null) return null;
        return playerHomes.get(name.toLowerCase());
    }

    public Map<String, Home> getPlayerHomes(UUID ownerUuid) {
        return homes.getOrDefault(ownerUuid, Collections.emptyMap());
    }

    public int getMaxHomes(Player player) {
        if (!plugin.getConfig().getBoolean("home-limits.enabled", true)) {
            return plugin.getConfig().getInt("homes.max-per-player", 7);
        }
        int max = plugin.getConfig().getInt("home-limits.default", 5);
        for (int i = 100; i > max; i--) {
            if (player.hasPermission("uskhomes.limit." + i)) {
                return i;
            }
        }
        return max;
    }

    public Home setHome(UUID ownerUuid, String name, Location loc) {
        String id = ownerUuid.toString() + "_" + name.toLowerCase();
        Home home = new Home(id, ownerUuid, name, loc.getWorld().getName(), loc.getX(), loc.getY(), loc.getZ(), loc.getYaw(), loc.getPitch());

        homes.computeIfAbsent(ownerUuid, k -> new HashMap<>()).put(name.toLowerCase(), home);

        Connection conn = plugin.getDatabaseManager().getConnection();
        try (PreparedStatement ps = conn.prepareStatement("INSERT OR REPLACE INTO homes (id, owner_uuid, name, world, x, y, z, yaw, pitch) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            ps.setString(1, home.getId());
            ps.setString(2, home.getOwnerUuid().toString());
            ps.setString(3, home.getName());
            ps.setString(4, home.getWorldName());
            ps.setDouble(5, home.getX());
            ps.setDouble(6, home.getY());
            ps.setDouble(7, home.getZ());
            ps.setFloat(8, home.getYaw());
            ps.setFloat(9, home.getPitch());
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return home;
    }

    public void renameHome(UUID ownerUuid, String oldName, String newName) {
        Home oldHome = getHome(ownerUuid, oldName);
        if (oldHome == null) return;
        org.bukkit.World world = Bukkit.getWorld(oldHome.getWorldName());
        if (world == null) return;
        Location loc = new Location(world, oldHome.getX(), oldHome.getY(), oldHome.getZ(), oldHome.getYaw(), oldHome.getPitch());
        setHome(ownerUuid, newName, loc);
        deleteHome(ownerUuid, oldName);
    }

    public void deleteHome(UUID ownerUuid, String name) {
        Map<String, Home> playerHomes = homes.get(ownerUuid);
        if (playerHomes != null) {
            Home home = playerHomes.remove(name.toLowerCase());
            if (home != null) {
                Connection conn = plugin.getDatabaseManager().getConnection();
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM homes WHERE id=?")) {
                    ps.setString(1, home.getId());
                    ps.executeUpdate();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        }
    }
}
