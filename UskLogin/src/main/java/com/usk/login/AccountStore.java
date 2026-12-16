package com.usk.login;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;
import java.util.UUID;

/**
 * Contas em SQLite, no mesmo arquivo e tabela do UskLogin 1.x (plugins/UskLogin/usklogin.db),
 * para quem já usava o plugin antigo não perder as contas.
 * Todos os métodos bloqueiam: chame fora da thread principal.
 */
final class AccountStore {
  record Account(UUID uuid, String name, String password, String lastIp, long lastLogin) {
    boolean registered() {
      return password != null && !password.isEmpty();
    }
  }

  private final String jdbcUrl;
  private Connection connection;

  AccountStore(File dataFolder) {
    this.jdbcUrl = "jdbc:sqlite:" + new File(dataFolder, "usklogin.db").getAbsolutePath();
  }

  synchronized void open() throws SQLException {
    try {
      Class.forName("org.sqlite.JDBC");
    } catch (ClassNotFoundException e) {
      throw new SQLException("Driver do SQLite não encontrado", e);
    }
    connection = DriverManager.getConnection(jdbcUrl);
    try (Statement st = connection.createStatement()) {
      st.execute("PRAGMA journal_mode=WAL");
      st.execute(
          "CREATE TABLE IF NOT EXISTS accounts("
              + "uuid TEXT PRIMARY KEY,"
              + "name TEXT NOT NULL,"
              + "password TEXT,"
              + "premium INTEGER NOT NULL DEFAULT 0,"
              + "last_ip TEXT,"
              + "last_login INTEGER NOT NULL DEFAULT 0)");
      st.execute("CREATE INDEX IF NOT EXISTS accounts_name ON accounts(lower(name))");
    }
  }

  synchronized void close() {
    if (connection == null) return;
    try {
      connection.close();
    } catch (SQLException ignored) {
    }
    connection = null;
  }

  synchronized Optional<Account> find(UUID uuid) throws SQLException {
    try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM accounts WHERE uuid=?")) {
      ps.setString(1, uuid.toString());
      return readOne(ps);
    }
  }

  /** Conta registrada (com senha) cujo nick é igual ignorando maiúsculas. */
  synchronized Optional<Account> findRegisteredByName(String name) throws SQLException {
    try (PreparedStatement ps = connection.prepareStatement(
        "SELECT * FROM accounts WHERE lower(name)=lower(?) AND password IS NOT NULL AND password<>'' "
            + "ORDER BY last_login DESC LIMIT 1")) {
      ps.setString(1, name);
      return readOne(ps);
    }
  }

  /** Cria ou troca a senha. Apaga linhas antigas do mesmo nick com outro UUID (resto do 1.x). */
  synchronized void savePassword(UUID uuid, String name, String passwordHash, String ip, long now)
      throws SQLException {
    boolean auto = connection.getAutoCommit();
    connection.setAutoCommit(false);
    try {
      try (PreparedStatement del = connection.prepareStatement(
          "DELETE FROM accounts WHERE lower(name)=lower(?) AND uuid<>?")) {
        del.setString(1, name);
        del.setString(2, uuid.toString());
        del.executeUpdate();
      }
      try (PreparedStatement ps = connection.prepareStatement(
          "INSERT INTO accounts(uuid,name,password,premium,last_ip,last_login) VALUES(?,?,?,0,?,?) "
              + "ON CONFLICT(uuid) DO UPDATE SET name=excluded.name,password=excluded.password,"
              + "premium=0,last_ip=excluded.last_ip,last_login=excluded.last_login")) {
        ps.setString(1, uuid.toString());
        ps.setString(2, name);
        ps.setString(3, passwordHash);
        ps.setString(4, ip);
        ps.setLong(5, now);
        ps.executeUpdate();
      }
      connection.commit();
    } catch (SQLException e) {
      connection.rollback();
      throw e;
    } finally {
      connection.setAutoCommit(auto);
    }
  }

  synchronized void touch(UUID uuid, String ip, long now) throws SQLException {
    try (PreparedStatement ps = connection.prepareStatement(
        "UPDATE accounts SET last_ip=?, last_login=? WHERE uuid=?")) {
      ps.setString(1, ip);
      ps.setLong(2, now);
      ps.setString(3, uuid.toString());
      ps.executeUpdate();
    }
  }

  /** Esquece a sessão: o próximo acesso pede senha mesmo do mesmo IP. */
  synchronized void clearSession(UUID uuid) throws SQLException {
    try (PreparedStatement ps = connection.prepareStatement(
        "UPDATE accounts SET last_login=0 WHERE uuid=?")) {
      ps.setString(1, uuid.toString());
      ps.executeUpdate();
    }
  }

  synchronized int deleteByName(String name) throws SQLException {
    try (PreparedStatement ps = connection.prepareStatement(
        "DELETE FROM accounts WHERE lower(name)=lower(?)")) {
      ps.setString(1, name);
      return ps.executeUpdate();
    }
  }

  private static Optional<Account> readOne(PreparedStatement ps) throws SQLException {
    try (ResultSet rs = ps.executeQuery()) {
      if (!rs.next()) return Optional.empty();
      return Optional.of(new Account(
          UUID.fromString(rs.getString("uuid")),
          rs.getString("name"),
          rs.getString("password"),
          rs.getString("last_ip"),
          rs.getLong("last_login")));
    }
  }
}
