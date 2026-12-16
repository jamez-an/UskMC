package com.usk.breakin.database;

import com.usk.breakin.UskBreakInPlugin;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {

    private Connection connection;

    public void connect() throws SQLException {
        File dataFolder = UskBreakInPlugin.getInstance().getDataFolder();
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }

        String fileName = UskBreakInPlugin.getInstance().getConfig().getString("database.file", "database.db");
        File databaseFile = new File(dataFolder, fileName);
        String url = "jdbc:sqlite:" + databaseFile.getAbsolutePath();
        connection = DriverManager.getConnection(url);

        createTables();
    }

    public void disconnect() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    public Connection getConnection() {
        return connection;
    }

    private void createTables() throws SQLException {
        String[] queries = {
            "CREATE TABLE IF NOT EXISTS beacons (" +
                "id VARCHAR(36) PRIMARY KEY," +
                "owner_uuid VARCHAR(36) NOT NULL," +
                "location_world VARCHAR(255) NOT NULL," +
                "location_x INTEGER NOT NULL," +
                "location_y INTEGER NOT NULL," +
                "location_z INTEGER NOT NULL," +
                "level INTEGER NOT NULL," +
                "raid_end_time BIGINT NOT NULL DEFAULT 0" +
            ");",

            "CREATE TABLE IF NOT EXISTS beacon_members (" +
                "beacon_id VARCHAR(36) NOT NULL," +
                "player_uuid VARCHAR(36) NOT NULL," +
                "role VARCHAR(50) NOT NULL," +
                "PRIMARY KEY(beacon_id, player_uuid)" +
            ");",

            "CREATE TABLE IF NOT EXISTS beacon_upgrades (" +
                "beacon_id VARCHAR(36) NOT NULL," +
                "upgrade_type VARCHAR(50) NOT NULL," +
                "level INTEGER NOT NULL," +
                "PRIMARY KEY(beacon_id, upgrade_type)" +
            ");",

            "CREATE TABLE IF NOT EXISTS raids (" +
                "id VARCHAR(36) PRIMARY KEY," +
                "beacon_id VARCHAR(36) NOT NULL," +
                "state VARCHAR(50) NOT NULL," +
                "type VARCHAR(50) NOT NULL," +
                "start_time BIGINT NOT NULL," +
                "end_time BIGINT" +
            ");",

            "CREATE TABLE IF NOT EXISTS raid_history (" +
                "id VARCHAR(36) PRIMARY KEY," +
                "raid_id VARCHAR(36) NOT NULL," +
                "outcome VARCHAR(50) NOT NULL," +
                "duration BIGINT NOT NULL" +
            ");",

            "CREATE TABLE IF NOT EXISTS raid_stats (" +
                "player_uuid VARCHAR(36) PRIMARY KEY," +
                "raids_started INTEGER DEFAULT 0," +
                "raids_won INTEGER DEFAULT 0," +
                "raids_lost INTEGER DEFAULT 0," +
                "beacons_destroyed INTEGER DEFAULT 0," +
                "items_stolen INTEGER DEFAULT 0," +
                "blocks_destroyed INTEGER DEFAULT 0," +
                "damage_dealt DOUBLE DEFAULT 0," +
                "damage_defended DOUBLE DEFAULT 0" +
            ");"
        };

        try (Statement statement = connection.createStatement()) {
            for (String query : queries) {
                statement.execute(query);
            }
        }

        // Migrations for existing databases
        String[] migrations = {
            "ALTER TABLE beacons ADD COLUMN raid_end_time BIGINT NOT NULL DEFAULT 0"
        };
        for (String migration : migrations) {
            try (Statement stmt = connection.createStatement()) {
                stmt.execute(migration);
            } catch (SQLException ignored) {
                // Column already exists, ignore
            }
        }
    }
}
