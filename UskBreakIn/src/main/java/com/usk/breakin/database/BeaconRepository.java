package com.usk.breakin.database;

import com.usk.breakin.domain.Beacon;
import org.bukkit.Bukkit;
import org.bukkit.Location;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class BeaconRepository {

    private final DatabaseManager db;

    public BeaconRepository(DatabaseManager db) {
        this.db = db;
    }

    public void saveBeacon(Beacon beacon) {
        String sql = "INSERT OR REPLACE INTO beacons (id, owner_uuid, location_world, location_x, location_y, location_z, level, raid_end_time) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = db.getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, beacon.getId().toString());
            pstmt.setString(2, beacon.getOwnerUuid().toString());
            pstmt.setString(3, beacon.getLocation().getWorld().getName());
            pstmt.setInt(4, beacon.getLocation().getBlockX());
            pstmt.setInt(5, beacon.getLocation().getBlockY());
            pstmt.setInt(6, beacon.getLocation().getBlockZ());
            pstmt.setInt(7, beacon.getLevel());
            pstmt.setLong(8, beacon.getRaidEndTime());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        saveMembers(beacon);
        saveUpgrades(beacon);
    }

    private void saveMembers(Beacon beacon) {
        String deleteSql = "DELETE FROM beacon_members WHERE beacon_id = ?";
        String insertSql = "INSERT OR REPLACE INTO beacon_members (beacon_id, player_uuid, role) VALUES (?, ?, ?)";
        try (Connection conn = db.getConnection();
             PreparedStatement delStmt = conn.prepareStatement(deleteSql);
             PreparedStatement insStmt = conn.prepareStatement(insertSql)) {
            delStmt.setString(1, beacon.getId().toString());
            delStmt.executeUpdate();
            for (Map.Entry<UUID, String> entry : beacon.getMembers().entrySet()) {
                insStmt.setString(1, beacon.getId().toString());
                insStmt.setString(2, entry.getKey().toString());
                insStmt.setString(3, entry.getValue());
                insStmt.addBatch();
            }
            insStmt.executeBatch();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void saveUpgrades(Beacon beacon) {
        String deleteSql = "DELETE FROM beacon_upgrades WHERE beacon_id = ?";
        String insertSql = "INSERT OR REPLACE INTO beacon_upgrades (beacon_id, upgrade_type, level) VALUES (?, ?, ?)";
        try (Connection conn = db.getConnection();
             PreparedStatement delStmt = conn.prepareStatement(deleteSql);
             PreparedStatement insStmt = conn.prepareStatement(insertSql)) {
            delStmt.setString(1, beacon.getId().toString());
            delStmt.executeUpdate();
            for (Map.Entry<String, Integer> entry : beacon.getUpgrades().entrySet()) {
                insStmt.setString(1, beacon.getId().toString());
                insStmt.setString(2, entry.getKey());
                insStmt.setInt(3, entry.getValue());
                insStmt.addBatch();
            }
            insStmt.executeBatch();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void deleteBeacon(UUID beaconId) {
        String[] deleteSqls = {
            "DELETE FROM beacon_members WHERE beacon_id = ?",
            "DELETE FROM beacon_upgrades WHERE beacon_id = ?",
            "DELETE FROM beacons WHERE id = ?"
        };
        try (Connection conn = db.getConnection()) {
            for (String sql : deleteSqls) {
                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    pstmt.setString(1, beaconId.toString());
                    pstmt.executeUpdate();
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public List<Beacon> loadAllBeacons() {
        List<Beacon> beacons = new ArrayList<>();
        String sql = "SELECT * FROM beacons";
        try (Connection conn = db.getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                UUID id = UUID.fromString(rs.getString("id"));
                UUID ownerUuid = UUID.fromString(rs.getString("owner_uuid"));
                String worldName = rs.getString("location_world");
                int x = rs.getInt("location_x");
                int y = rs.getInt("location_y");
                int z = rs.getInt("location_z");
                int level = rs.getInt("level");
                long raidEndTime;
                try {
                    raidEndTime = rs.getLong("raid_end_time");
                } catch (SQLException e) {
                    raidEndTime = 0;
                }

                if (Bukkit.getWorld(worldName) != null) {
                    Location loc = new Location(Bukkit.getWorld(worldName), x, y, z);
                    Beacon beacon = new Beacon(id, ownerUuid, loc, level);
                    beacon.setRaidEndTime(raidEndTime);
                    loadMembers(beacon);
                    loadUpgrades(beacon);
                    beacons.add(beacon);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return beacons;
    }

    private void loadMembers(Beacon beacon) {
        String sql = "SELECT player_uuid, role FROM beacon_members WHERE beacon_id = ?";
        try (Connection conn = db.getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, beacon.getId().toString());
            ResultSet rs = pstmt.executeQuery();
            Map<UUID, String> members = new HashMap<>();
            while (rs.next()) {
                members.put(UUID.fromString(rs.getString("player_uuid")), rs.getString("role"));
            }
            beacon.setMembers(members);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void loadUpgrades(Beacon beacon) {
        String sql = "SELECT upgrade_type, level FROM beacon_upgrades WHERE beacon_id = ?";
        try (Connection conn = db.getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, beacon.getId().toString());
            ResultSet rs = pstmt.executeQuery();
            Map<String, Integer> upgrades = new HashMap<>();
            while (rs.next()) {
                upgrades.put(rs.getString("upgrade_type"), rs.getInt("level"));
            }
            beacon.setUpgrades(upgrades);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
