package com.usk.clans;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {

    private final UskClans plugin;
    private Connection connection;

    public DatabaseManager(UskClans plugin) {
        this.plugin = plugin;
    }

    public void connect() {
        File dataFolder = plugin.getDataFolder();
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }

        try {
            Class.forName("org.sqlite.JDBC");
            if (!plugin.getDataFolder().exists()) {
                plugin.getDataFolder().mkdirs();
            }
            File databaseFile = new File(plugin.getDataFolder(), "clans.db");
            connection = DriverManager.getConnection("jdbc:sqlite:" + databaseFile.getAbsolutePath());
            try (Statement st = connection.createStatement()) {
                st.execute("PRAGMA journal_mode=DELETE");
                st.execute("PRAGMA busy_timeout=5000");
                st.execute("PRAGMA foreign_keys = ON");
            }
            plugin.getLogger().info("Connected to SQLite database.");
            initTables();
        } catch (SQLException | ClassNotFoundException e) {
            plugin.getLogger().severe("Failed to connect to SQLite database!");
            e.printStackTrace();
        }
    }

    private void initTables() {
        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE IF NOT EXISTS clans (" +
                    "id TEXT PRIMARY KEY," +
                    "name TEXT NOT NULL," +
                    "tag TEXT NOT NULL," +
                    "description TEXT DEFAULT ''," +
                    "friendly_fire BOOLEAN NOT NULL DEFAULT 0," +
                    "bank_balance DOUBLE NOT NULL DEFAULT 0," +
                    "level INTEGER NOT NULL DEFAULT 1," +
                    "exp INTEGER NOT NULL DEFAULT 0," +
                    "power INTEGER NOT NULL DEFAULT 0," +
                    "creation_date BIGINT NOT NULL," +
                    "color TEXT DEFAULT 'PURPLE'," +
                    "has_base BOOLEAN NOT NULL DEFAULT 0," +
                    "base_world TEXT DEFAULT ''," +
                    "base_x DOUBLE DEFAULT 0," +
                    "base_y DOUBLE DEFAULT 0," +
                    "base_z DOUBLE DEFAULT 0," +
                    "base_yaw REAL DEFAULT 0," +
                    "base_pitch REAL DEFAULT 0," +
                    "custom_roles TEXT DEFAULT ''" +
                    ")");

            statement.execute("CREATE TABLE IF NOT EXISTS clan_players (" +
                    "uuid TEXT PRIMARY KEY," +
                    "clan_id TEXT," +
                    "role TEXT," +
                    "custom_role_name TEXT DEFAULT ''," +
                    "kills INTEGER NOT NULL DEFAULT 0," +
                    "deaths INTEGER NOT NULL DEFAULT 0," +
                    "contributed_exp INTEGER NOT NULL DEFAULT 0," +
                    "join_date BIGINT," +
                    "FOREIGN KEY (clan_id) REFERENCES clans(id) ON DELETE SET NULL" +
                    ")");

            statement.execute("CREATE TABLE IF NOT EXISTS alliances (" +
                    "clan_id_1 TEXT," +
                    "clan_id_2 TEXT," +
                    "PRIMARY KEY (clan_id_1, clan_id_2)" +
                    ")");

            statement.execute("CREATE TABLE IF NOT EXISTS rivalries (" +
                    "clan_id_1 TEXT," +
                    "clan_id_2 TEXT," +
                    "PRIMARY KEY (clan_id_1, clan_id_2)" +
                    ")");

            statement.execute("CREATE TABLE IF NOT EXISTS clan_vault (" +
                    "clan_id TEXT," +
                    "slot INTEGER," +
                    "item TEXT," +
                    "PRIMARY KEY (clan_id, slot)" +
                    ")");

            statement.execute("CREATE TABLE IF NOT EXISTS clan_homes (" +
                    "clan_id TEXT NOT NULL," +
                    "slot INTEGER NOT NULL," +
                    "world TEXT," +
                    "x DOUBLE," +
                    "y DOUBLE," +
                    "z DOUBLE," +
                    "yaw REAL," +
                    "pitch REAL," +
                    "PRIMARY KEY (clan_id, slot)" +
                    ")");

            statement.execute("CREATE TABLE IF NOT EXISTS wars (" +
                    "id TEXT PRIMARY KEY," +
                    "clan_id_1 TEXT," +
                    "clan_id_2 TEXT," +
                    "state TEXT," +
                    "score1 INTEGER DEFAULT 0," +
                    "score2 INTEGER DEFAULT 0," +
                    "start_time BIGINT," +
                    "end_time BIGINT," +
                    "winner_id TEXT" +
                    ")");

            statement.execute("CREATE TABLE IF NOT EXISTS clan_events (" +
                    "id TEXT PRIMARY KEY," +
                    "clan_id TEXT," +
                    "type TEXT NOT NULL," +
                    "name TEXT NOT NULL," +
                    "description TEXT DEFAULT ''," +
                    "state TEXT NOT NULL," +
                    "max_participants INTEGER DEFAULT 50," +
                    "reward_exp INTEGER DEFAULT 100," +
                    "reward_money DOUBLE DEFAULT 0," +
                    "created_at BIGINT," +
                    "start_time BIGINT," +
                    "end_time BIGINT" +
                    ")");

            statement.execute("CREATE TABLE IF NOT EXISTS clan_event_participants (" +
                    "event_id TEXT," +
                    "uuid TEXT," +
                    "score INTEGER DEFAULT 0," +
                    "PRIMARY KEY (event_id, uuid)" +
                    ")");

            new com.usk.clans.update.ClanUpdateDAO(this).initTables();

            try (Statement migrate = connection.createStatement()) {
                migrate.execute("ALTER TABLE clans ADD COLUMN color TEXT DEFAULT 'PURPLE'");
            } catch (SQLException ignored) {}

            plugin.getLogger().info("Database tables initialized.");
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to initialize database tables!");
            e.printStackTrace();
        }
    }

    public synchronized void disconnect() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                plugin.getLogger().info("Disconnected from SQLite database.");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public synchronized Connection getConnection() {
        return connection;
    }
}