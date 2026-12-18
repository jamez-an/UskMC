package com.usk.homes;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class DatabaseManager {

    /** Operação de banco; roda na thread própria do banco, nunca na principal. */
    @FunctionalInterface
    public interface Operacao {
        void rodar(Connection conn) throws SQLException;
    }

    private final UskHomes plugin;
    private Connection connection;
    // Uma thread só: as gravações saem em ordem e o SQLite não recebe escrita concorrente.
    private final ExecutorService fila = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "UskHomes-DB");
        t.setDaemon(true);
        return t;
    });

    public DatabaseManager(UskHomes plugin) {
        this.plugin = plugin;
    }

    public void connect() {
        try {
            Class.forName("org.sqlite.JDBC");
            if (!plugin.getDataFolder().exists()) {
                plugin.getDataFolder().mkdirs();
            }
            File file = new File(plugin.getDataFolder(), "homes.db");
            connection = DriverManager.getConnection("jdbc:sqlite:" + file.getAbsolutePath());
            try (Statement st = connection.createStatement()) {
                st.execute("PRAGMA journal_mode=DELETE");
                st.execute("PRAGMA busy_timeout=5000");
            }
            plugin.getLogger().info("Conectado ao banco SQLite.");
            initTables();
        } catch (SQLException | ClassNotFoundException e) {
            plugin.getLogger().severe("Falha ao conectar no banco SQLite!");
            e.printStackTrace();
        }
    }

    private void initTables() {
        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE IF NOT EXISTS homes ("
                    + "id TEXT PRIMARY KEY,"
                    + "owner_uuid TEXT NOT NULL,"
                    + "name TEXT NOT NULL,"
                    + "world TEXT NOT NULL,"
                    + "x DOUBLE NOT NULL,"
                    + "y DOUBLE NOT NULL,"
                    + "z DOUBLE NOT NULL,"
                    + "yaw FLOAT NOT NULL,"
                    + "pitch FLOAT NOT NULL"
                    + ")");
            statement.execute("CREATE INDEX IF NOT EXISTS idx_homes_owner ON homes (owner_uuid)");
            // quem desligou o recebimento de pedidos de /tpa
            statement.execute("CREATE TABLE IF NOT EXISTS tpa_off (uuid TEXT PRIMARY KEY)");
            plugin.getLogger().info("Tabelas do banco prontas.");
        } catch (SQLException e) {
            plugin.getLogger().severe("Falha ao criar as tabelas do banco!");
            e.printStackTrace();
        }
    }

    /** Agenda uma operação de gravação fora da thread principal. */
    public void executar(Operacao op) {
        if (fila.isShutdown()) return;
        fila.execute(() -> {
            try {
                Connection c = getConnection();
                if (c == null || c.isClosed()) return;
                op.rodar(c);
            } catch (SQLException e) {
                plugin.getLogger().severe("Erro no banco: " + e.getMessage());
            }
        });
    }

    public synchronized void disconnect() {
        // deixa as gravações pendentes terminarem antes de fechar
        fila.shutdown();
        try {
            if (!fila.awaitTermination(10, TimeUnit.SECONDS)) {
                plugin.getLogger().warning("Gravações do banco demoraram demais para terminar.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                plugin.getLogger().info("Desconectado do banco SQLite.");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public synchronized Connection getConnection() {
        return connection;
    }
}
