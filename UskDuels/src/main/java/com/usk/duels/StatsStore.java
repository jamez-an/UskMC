package com.usk.duels;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/** Estatísticas em SQLite (stats.db). Tudo fica em memória; a gravação é numa thread só dela. */
final class StatsStore {
  static final class Stats {
    String name;
    int wins;
    int losses;
    int draws;
    int rating;
    int streak;
    int best;
    boolean accepting = true;
  }

  private final UskDuels plugin;
  private final Map<UUID, Stats> cache = new ConcurrentHashMap<>();
  private final ExecutorService io = Executors.newSingleThreadExecutor(r -> {
    Thread t = new Thread(r, "UskDuels-stats");
    t.setDaemon(true);
    return t;
  });
  private Connection conn;

  StatsStore(UskDuels plugin) {
    this.plugin = plugin;
  }

  void open() throws SQLException {
    File f = new File(plugin.getDataFolder(), "stats.db");
    try {
      Class.forName("org.sqlite.JDBC");
    } catch (ClassNotFoundException ex) {
      throw new SQLException("driver do SQLite não encontrado", ex);
    }
    conn = DriverManager.getConnection("jdbc:sqlite:" + f.getAbsolutePath());
    try (Statement st = conn.createStatement()) {
      st.executeUpdate("PRAGMA journal_mode=WAL");
      st.executeUpdate("CREATE TABLE IF NOT EXISTS players (uuid TEXT PRIMARY KEY, name TEXT, wins INTEGER, "
          + "losses INTEGER, draws INTEGER, rating INTEGER, streak INTEGER, best INTEGER, accepting INTEGER)");
    }
    try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery("SELECT * FROM players")) {
      while (rs.next()) {
        Stats s = new Stats();
        s.name = rs.getString("name");
        s.wins = rs.getInt("wins");
        s.losses = rs.getInt("losses");
        s.draws = rs.getInt("draws");
        s.rating = rs.getInt("rating");
        s.streak = rs.getInt("streak");
        s.best = rs.getInt("best");
        s.accepting = rs.getInt("accepting") != 0;
        cache.put(UUID.fromString(rs.getString("uuid")), s);
      }
    }
  }

  Stats get(UUID id, String name) {
    Stats s = cache.computeIfAbsent(id, k -> {
      Stats n = new Stats();
      n.rating = plugin.getConfig().getInt("settings.default-rating", 1000);
      return n;
    });
    if (name != null) s.name = name;
    return s;
  }

  Stats peek(UUID id) {
    return cache.get(id);
  }

  UUID findByName(String name) {
    for (Map.Entry<UUID, Stats> e : cache.entrySet()) {
      if (name.equalsIgnoreCase(e.getValue().name)) return e.getKey();
    }
    return null;
  }

  void save(UUID id) {
    Stats s = cache.get(id);
    if (s == null || conn == null) return;
    final String name = s.name;
    final int[] v = {s.wins, s.losses, s.draws, s.rating, s.streak, s.best, s.accepting ? 1 : 0};
    io.execute(() -> {
      try (PreparedStatement ps = conn.prepareStatement(
          "INSERT INTO players (uuid,name,wins,losses,draws,rating,streak,best,accepting) VALUES (?,?,?,?,?,?,?,?,?) "
              + "ON CONFLICT(uuid) DO UPDATE SET name=excluded.name, wins=excluded.wins, losses=excluded.losses, "
              + "draws=excluded.draws, rating=excluded.rating, streak=excluded.streak, best=excluded.best, "
              + "accepting=excluded.accepting")) {
        ps.setString(1, id.toString());
        ps.setString(2, name);
        for (int i = 0; i < v.length; i++) ps.setInt(i + 3, v[i]);
        ps.executeUpdate();
      } catch (SQLException ex) {
        plugin.getLogger().severe("Falha ao salvar estatísticas: " + ex);
      }
    });
  }

  void reset(UUID id) {
    Stats s = cache.get(id);
    if (s == null) return;
    s.wins = s.losses = s.draws = s.streak = s.best = 0;
    s.rating = plugin.getConfig().getInt("settings.default-rating", 1000);
    save(id);
  }

  List<Map.Entry<UUID, Stats>> top(int n) {
    List<Map.Entry<UUID, Stats>> all = new ArrayList<>(cache.entrySet());
    all.removeIf(e -> e.getValue().wins + e.getValue().losses + e.getValue().draws == 0);
    all.sort(Comparator.comparingInt((Map.Entry<UUID, Stats> e) -> e.getValue().rating).reversed());
    return all.subList(0, Math.min(n, all.size()));
  }

  void close() {
    io.shutdown();
    try {
      io.awaitTermination(10, TimeUnit.SECONDS);
    } catch (InterruptedException ignored) {
      Thread.currentThread().interrupt();
    }
    if (conn != null) {
      try {
        conn.close();
      } catch (SQLException ignored) {
        // desligando
      }
    }
  }
}
