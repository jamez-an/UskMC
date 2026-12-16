package com.usk.duels;

import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.plugin.java.JavaPlugin;

public final class UskDuels extends JavaPlugin {
  private Msg msg;
  private ArenaManager arenas;
  private KitManager kits;
  private StatsStore stats;
  private MatchManager matches;
  private final Set<UUID> internalTeleports = new HashSet<>();

  @Override
  public void onEnable() {
    saveDefaultConfig();
    msg = new Msg(this);
    msg.reload();
    stats = new StatsStore(this);
    try {
      stats.open();
    } catch (SQLException ex) {
      getLogger().severe("Não consegui abrir stats.db; o plugin vai ficar desligado: " + ex);
      getServer().getPluginManager().disablePlugin(this);
      return;
    }
    arenas = new ArenaManager(this);
    arenas.load();
    kits = new KitManager(this);
    kits.load();
    matches = new MatchManager(this, msg, arenas, kits, stats);

    var pm = getServer().getPluginManager();
    pm.registerEvents(arenas, this);
    pm.registerEvents(new MatchListener(this, matches, arenas, msg), this);
    pm.registerEvents(new ProtectionListener(this, matches, arenas), this);
    pm.registerEvents(new KitMenu.Listen(this), this);

    DuelCommand duel = new DuelCommand(this);
    getCommand("duel").setExecutor(duel);
    getCommand("duel").setTabCompleter(duel);
    AdminCommand admin = new AdminCommand(this);
    getCommand("duels").setExecutor(admin);
    getCommand("duels").setTabCompleter(admin);

    matches.restoreOnlineOnEnable();
    arenas.regenDirtyOnStartup();
    getServer().getScheduler().runTaskTimer(this, matches::tick, 20L, 20L);

    if (pm.getPlugin("PlaceholderAPI") != null) {
      new DuelsExpansion(this).register();
      getLogger().info("Placeholders %uskduels_...% registrados.");
    }
    getLogger().info("UskDuels ligado: " + arenas.all().size() + " arena(s), " + kits.all().size() + " kit(s).");
  }

  @Override
  public void onDisable() {
    if (matches != null) matches.shutdown();
    if (arenas != null) arenas.save();
    if (stats != null) stats.close();
  }

  /** Teleporte feito pelo próprio plugin (os listeners deixam passar). */
  boolean teleport(Player p, Location to) {
    if (to == null || to.getWorld() == null) return false;
    internalTeleports.add(p.getUniqueId());
    try {
      return p.teleport(to, PlayerTeleportEvent.TeleportCause.PLUGIN);
    } finally {
      internalTeleports.remove(p.getUniqueId());
    }
  }

  boolean isInternalTeleport(UUID id) {
    return internalTeleports.contains(id);
  }

  Msg msg() {
    return msg;
  }

  ArenaManager arenas() {
    return arenas;
  }

  KitManager kits() {
    return kits;
  }

  StatsStore stats() {
    return stats;
  }

  MatchManager matches() {
    return matches;
  }
}
