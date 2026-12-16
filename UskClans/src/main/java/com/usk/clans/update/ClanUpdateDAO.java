package com.usk.clans.update;

import com.usk.clans.DatabaseManager;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ClanUpdateDAO {

    private final DatabaseManager db;

    public ClanUpdateDAO(DatabaseManager db) {
        this.db = db;
    }

    public void initTables() {
        try (Statement st = db.getConnection().createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS clan_updates (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "clan_id TEXT NOT NULL," +
                    "type TEXT NOT NULL," +
                    "player_uuid TEXT," +
                    "player_name TEXT DEFAULT ''," +
                    "description TEXT NOT NULL," +
                    "timestamp BIGINT NOT NULL," +
                    "extra_data TEXT DEFAULT '{}'" +
                    ")");
            st.execute("CREATE INDEX IF NOT EXISTS idx_clan_updates_clan ON clan_updates(clan_id)");
            st.execute("CREATE INDEX IF NOT EXISTS idx_clan_updates_time ON clan_updates(timestamp)");

            st.execute("CREATE TABLE IF NOT EXISTS player_update_read (" +
                    "uuid TEXT PRIMARY KEY," +
                    "last_read_time BIGINT NOT NULL" +
                    ")");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public long insert(ClanUpdate update) {
        String sql = "INSERT INTO clan_updates (clan_id, type, player_uuid, player_name, description, timestamp, extra_data) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, update.getClanId());
            ps.setString(2, update.getType().name());
            ps.setString(3, update.getPlayerUuid() != null ? update.getPlayerUuid().toString() : null);
            ps.setString(4, update.getPlayerName());
            ps.setString(5, update.getDescription());
            ps.setLong(6, update.getTimestamp());
            ps.setString(7, update.getExtraData());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getLong(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return -1;
    }

    public List<ClanUpdate> getUpdatesSince(String clanId, long sinceTime, int limit) {
        List<ClanUpdate> result = new ArrayList<>();
        String sql = "SELECT * FROM clan_updates WHERE clan_id = ? AND timestamp > ? ORDER BY timestamp DESC LIMIT ?";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, clanId);
            ps.setLong(2, sinceTime);
            ps.setInt(3, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ClanUpdate u = mapRow(rs);
                    if (u != null) result.add(u);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return result;
    }

    public List<ClanUpdate> getRecentUpdates(String clanId, int limit) {
        List<ClanUpdate> result = new ArrayList<>();
        String sql = "SELECT * FROM clan_updates WHERE clan_id = ? ORDER BY timestamp DESC LIMIT ?";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, clanId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ClanUpdate u = mapRow(rs);
                    if (u != null) result.add(u);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return result;
    }

    public List<ClanUpdate> getUpdatesByCategory(String clanId, List<String> categories, int limit) {
        List<ClanUpdate> result = new ArrayList<>();
        if (categories.isEmpty()) return result;
        StringBuilder placeholders = new StringBuilder();
        for (int i = 0; i < categories.size(); i++) {
            if (i > 0) placeholders.append(",");
            placeholders.append("?");
        }
        String sql = "SELECT * FROM clan_updates WHERE clan_id = ? AND type IN (" + placeholders +
                ") ORDER BY timestamp DESC LIMIT ?";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, clanId);
            int idx = 2;
            for (String cat : categories) {
                ps.setString(idx++, cat);
            }
            ps.setInt(idx, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ClanUpdate u = mapRow(rs);
                    if (u != null) result.add(u);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return result;
    }

    public long getLastReadTime(UUID playerUuid) {
        String sql = "SELECT last_read_time FROM player_update_read WHERE uuid = ?";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, playerUuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getLong("last_read_time");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public void setLastReadTime(UUID playerUuid, long time) {
        String sql = "INSERT OR REPLACE INTO player_update_read (uuid, last_read_time) VALUES (?, ?)";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setString(1, playerUuid.toString());
            ps.setLong(2, time);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public int deleteOldUpdates(long beforeTime) {
        String sql = "DELETE FROM clan_updates WHERE timestamp < ?";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setLong(1, beforeTime);
            return ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    private ClanUpdate mapRow(ResultSet rs) throws SQLException {
        String uuidStr = rs.getString("player_uuid");
        UUID playerUuid = null;
        if (uuidStr != null) {
            try {
                playerUuid = UUID.fromString(uuidStr);
            } catch (IllegalArgumentException ignored) {}
        }
        try {
            return new ClanUpdate(
                    rs.getLong("id"),
                    rs.getString("clan_id"),
                    UpdateType.valueOf(rs.getString("type")),
                    playerUuid,
                    rs.getString("player_name"),
                    rs.getString("description"),
                    rs.getLong("timestamp"),
                    rs.getString("extra_data")
            );
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
