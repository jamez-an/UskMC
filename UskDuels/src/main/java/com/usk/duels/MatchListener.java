package com.usk.duels;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Hanging;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.Tameable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.AreaEffectCloudApplyEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPlaceEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerPickupArrowEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.vehicle.VehicleMoveEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.persistence.PersistentDataType;

/** Regras para quem está duelando ou espectando, e para quem chega perto de uma arena em uso. */
final class MatchListener implements Listener {
  private static final Set<String> PEARL_CAUSES = Set.of("ENDER_PEARL", "CHORUS_FRUIT", "CONSUMABLE_EFFECT");
  private static final Set<InventoryType> SELF_INVENTORIES =
      Set.of(InventoryType.CRAFTING, InventoryType.PLAYER, InventoryType.CREATIVE);

  private final UskDuels plugin;
  private final MatchManager mm;
  private final ArenaManager arenas;
  private final Msg msg;
  private final Map<UUID, Long> lastNotice = new HashMap<>();

  MatchListener(UskDuels plugin, MatchManager mm, ArenaManager arenas, Msg msg) {
    this.plugin = plugin;
    this.mm = mm;
    this.arenas = arenas;
    this.msg = msg;
  }

  private void notice(Player p, String key) {
    long now = System.currentTimeMillis();
    Long last = lastNotice.get(p.getUniqueId());
    if (last != null && now - last < 1500) return;
    lastNotice.put(p.getUniqueId(), now);
    msg.send(p, key);
  }

  private boolean bypass(Player p) {
    return p.hasPermission("uskduels.bypass") && !mm.isInvolved(p.getUniqueId());
  }

  // ---------------------------------------------------------------- dano

  static Player attackerOf(Entity damager) {
    if (damager instanceof Player p) return p;
    if (damager instanceof Projectile pr && pr.getShooter() instanceof Player p) return p;
    if (damager instanceof TNTPrimed t && t.getSource() instanceof Player p) return p;
    if (damager instanceof AreaEffectCloud c && c.getSource() instanceof Player p) return p;
    if (damager instanceof Tameable t && t.isTamed() && t.getOwner() != null) return Bukkit.getPlayer(t.getOwner().getUniqueId());
    return null;
  }

  private static boolean holdsTotem(Player p) {
    return p.getInventory().getItemInMainHand().getType() == Material.TOTEM_OF_UNDYING
        || p.getInventory().getItemInOffHand().getType() == Material.TOTEM_OF_UNDYING;
  }

  /**
   * Prioridade HIGHEST e sem ignoreCancelled: entre os dois oponentes o dano é liberado mesmo se
   * outro plugin (clã, proteção de região) cancelou; qualquer outro dano envolvendo o duelo é
   * bloqueado. O golpe que mataria é cancelado e vira derrota, então ninguém morre de verdade:
   * nada cai no chão e outros plugins de morte (roubo de dinheiro, K/D) não são acionados.
   */
  @EventHandler(priority = EventPriority.HIGHEST)
  public void onDamage(EntityDamageEvent e) {
    Entity victim = e.getEntity();
    Player attacker = e instanceof EntityDamageByEntityEvent ed ? attackerOf(ed.getDamager()) : null;
    if (victim instanceof Player pv) {
      UUID v = pv.getUniqueId();
      if (mm.spectatingOf(v) != null) {
        e.setCancelled(true);
        return;
      }
      Match m = mm.matchOf(v);
      if (m != null) {
        if (m.stage != Match.Stage.FIGHTING) {
          e.setCancelled(true);
          return;
        }
        if (attacker != null && !attacker.equals(pv)) {
          if (m.has(attacker.getUniqueId())) {
            e.setCancelled(false);
          } else {
            e.setCancelled(true);
            return;
          }
        }
        if (e.isCancelled()) return;
        if (e.getFinalDamage() >= pv.getHealth() && !holdsTotem(pv)) {
          e.setCancelled(true);
          mm.end(m, m.opponent(v), null);
        }
        return;
      }
      if (attacker != null && mm.isInvolved(attacker.getUniqueId())) e.setCancelled(true);
      return;
    }
    if (attacker == null) return;
    if (mm.spectatingOf(attacker.getUniqueId()) != null) {
      e.setCancelled(true);
      return;
    }
    Match m = mm.matchOf(attacker.getUniqueId());
    if (m != null && (m.stage != Match.Stage.FIGHTING || !m.arena.region.contains(victim.getLocation())
        || victim instanceof Hanging || victim instanceof ArmorStand)) {
      e.setCancelled(true);
    }
  }

  @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
  public void onCombatTag(EntityDamageByEntityEvent e) {
    if (!(e.getEntity() instanceof Player victim)) return;
    Player attacker = attackerOf(e.getDamager());
    if (attacker == null || attacker.equals(victim)) return;
    if (mm.isInvolved(victim.getUniqueId()) || mm.isInvolved(attacker.getUniqueId())) return;
    mm.tagCombat(attacker, victim);
  }

  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onSplash(PotionSplashEvent e) {
    Player shooter = e.getPotion().getShooter() instanceof Player p ? p : null;
    for (LivingEntity le : e.getAffectedEntities()) {
      if (!allowedEffect(shooter, le)) e.setIntensity(le, 0);
    }
  }

  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onCloud(AreaEffectCloudApplyEvent e) {
    Player shooter = e.getEntity().getSource() instanceof Player p ? p : null;
    e.getAffectedEntities().removeIf(le -> !allowedEffect(shooter, le));
  }

  /** Poção de quem está no duelo só pega no próprio duelo; de quem está fora não pega em quem duela. */
  private boolean allowedEffect(Player shooter, LivingEntity target) {
    Match ms = shooter == null ? null : mm.matchOf(shooter.getUniqueId());
    if (target instanceof Player pt) {
      if (mm.spectatingOf(pt.getUniqueId()) != null) return false;
      Match mt = mm.matchOf(pt.getUniqueId());
      if (ms != null) return mt == ms && ms.stage == Match.Stage.FIGHTING;
      return mt == null;
    }
    return ms == null || ms.arena.region.contains(target.getLocation());
  }

  @EventHandler(priority = EventPriority.HIGHEST)
  public void onDeath(PlayerDeathEvent e) {
    Player p = e.getEntity();
    if (!mm.isInvolved(p.getUniqueId())) return;
    e.getDrops().clear();
    e.setDroppedExp(0);
    e.setKeepInventory(true);
    e.setKeepLevel(true);
    e.deathMessage(null);
    mm.handleDeath(p);
    Bukkit.getScheduler().runTaskLater(plugin, () -> {
      if (p.isOnline() && p.isDead()) p.spigot().respawn();
    }, 2L);
  }

  @EventHandler(priority = EventPriority.HIGHEST)
  public void onRespawn(PlayerRespawnEvent e) {
    Player p = e.getPlayer();
    if (!mm.takePendingRespawn(p.getUniqueId())) return;
    Location back = mm.restoreLocation(p.getUniqueId());
    if (back != null) e.setRespawnLocation(back);
    Bukkit.getScheduler().runTask(plugin, () -> {
      if (p.isOnline()) mm.restoreNow(p);
    });
  }

  // ---------------------------------------------------------------- entrar e sair

  @EventHandler(priority = EventPriority.MONITOR)
  public void onQuit(PlayerQuitEvent e) {
    mm.handleQuit(e.getPlayer());
    lastNotice.remove(e.getPlayer().getUniqueId());
  }

  @EventHandler(priority = EventPriority.NORMAL)
  public void onJoin(PlayerJoinEvent e) {
    mm.handleJoin(e.getPlayer());
  }

  // ---------------------------------------------------------------- comandos

  @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
  public void onCommand(PlayerCommandPreprocessEvent e) {
    Player p = e.getPlayer();
    if (!mm.isInvolved(p.getUniqueId()) || p.hasPermission("uskduels.bypass")) return;
    String raw = e.getMessage().length() > 1 ? e.getMessage().substring(1) : "";
    String label = raw.split(" ", 2)[0].toLowerCase(Locale.ROOT);
    int colon = label.indexOf(':');
    if (colon >= 0) label = label.substring(colon + 1);
    List<String> allowed = plugin.getConfig().getStringList("settings.allowed-commands");
    if (!allowed.contains(label)) {
      e.setCancelled(true);
      msg.send(p, "command-blocked");
    }
  }

  // ---------------------------------------------------------------- movimento e teleporte

  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onMove(PlayerMoveEvent e) {
    Location from = e.getFrom();
    Location to = e.getTo();
    if (from.getX() == to.getX() && from.getY() == to.getY() && from.getZ() == to.getZ()) return;
    Player p = e.getPlayer();
    UUID u = p.getUniqueId();
    Match m = mm.matchOf(u);
    if (m != null) {
      if (m.stage == Match.Stage.COUNTDOWN) {
        Location stay = from.clone();
        stay.setYaw(to.getYaw());
        stay.setPitch(to.getPitch());
        e.setTo(stay);
      } else if (!m.arena.region.contains(to)) {
        e.setTo(m.arena.region.contains(from) ? keepLook(from, to) : (u.equals(m.a) ? m.arena.spawn1 : m.arena.spawn2));
      }
      return;
    }
    Match s = mm.spectatingOf(u);
    if (s != null) {
      int margin = plugin.getConfig().getInt("settings.spectator-margin", 8);
      if (!s.arena.region.contains(to, margin)) {
        e.setTo(s.arena.region.contains(from, margin) ? keepLook(from, to) : s.arena.spawn1.clone().add(0, 3, 0));
      }
      return;
    }
    if (p.hasPermission("uskduels.bypass")) return;
    Arena a = arenas.at(to);
    if (a != null && a.locked() && arenas.at(from) != a) {
      e.setTo(keepLook(from, to));
      notice(p, "arena-locked");
    }
  }

  private static Location keepLook(Location from, Location to) {
    Location l = from.clone();
    l.setYaw(to.getYaw());
    l.setPitch(to.getPitch());
    return l;
  }

  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onVehicleMove(VehicleMoveEvent e) {
    Arena toArena = arenas.at(e.getTo());
    for (Entity passenger : e.getVehicle().getPassengers()) {
      if (!(passenger instanceof Player p)) continue;
      Match m = mm.matchOf(p.getUniqueId());
      if (m != null) {
        if (!m.arena.region.contains(e.getTo())) {
          e.getVehicle().eject();
          plugin.teleport(p, p.getUniqueId().equals(m.a) ? m.arena.spawn1 : m.arena.spawn2);
        }
      } else if (toArena != null && toArena.locked() && arenas.at(e.getFrom()) != toArena
          && !p.hasPermission("uskduels.bypass")) {
        e.getVehicle().eject();
        plugin.teleport(p, e.getFrom());
      }
    }
  }

  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onTeleport(PlayerTeleportEvent e) {
    Player p = e.getPlayer();
    if (plugin.isInternalTeleport(p.getUniqueId())) return;
    String cause = e.getCause().name();
    Match m = mm.matchOf(p.getUniqueId());
    if (m != null) {
      boolean inside = m.arena.region.contains(e.getTo());
      boolean natural = PEARL_CAUSES.contains(cause) || cause.equals("UNKNOWN");
      if (!inside || !natural || m.stage != Match.Stage.FIGHTING) e.setCancelled(true);
      return;
    }
    Match s = mm.spectatingOf(p.getUniqueId());
    if (s != null) {
      int margin = plugin.getConfig().getInt("settings.spectator-margin", 8);
      if (cause.equals("SPECTATE") || !s.arena.region.contains(e.getTo(), margin)) e.setCancelled(true);
      return;
    }
    if (p.hasPermission("uskduels.bypass")) return;
    Arena a = arenas.at(e.getTo());
    if (a != null && a.locked()) {
      e.setCancelled(true);
      notice(p, "arena-locked");
    }
  }

  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onPortal(PlayerPortalEvent e) {
    if (mm.isInvolved(e.getPlayer().getUniqueId())) e.setCancelled(true);
  }

  // ---------------------------------------------------------------- itens e projéteis

  @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
  public void onDrop(PlayerDropItemEvent e) {
    if (mm.matchOf(e.getPlayer().getUniqueId()) != null) {
      e.setCancelled(true);
      notice(e.getPlayer(), "no-drop");
    }
  }

  @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
  public void onLaunch(ProjectileLaunchEvent e) {
    if (!(e.getEntity().getShooter() instanceof Player p)) return;
    if (mm.spectatingOf(p.getUniqueId()) != null) {
      e.setCancelled(true);
      return;
    }
    Match m = mm.matchOf(p.getUniqueId());
    if (m == null) return;
    if (m.stage != Match.Stage.FIGHTING) {
      e.setCancelled(true);
      return;
    }
    e.getEntity().getPersistentDataContainer().set(mm.matchKey, PersistentDataType.INTEGER, m.id);
  }

  /** Pérola de uma partida que já acabou não teleporta mais ninguém. */
  @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
  public void onProjectileHit(ProjectileHitEvent e) {
    if (!(e.getEntity() instanceof EnderPearl pearl)) return;
    Integer id = pearl.getPersistentDataContainer().get(mm.matchKey, PersistentDataType.INTEGER);
    if (id != null && !mm.isActiveMatch(id)) {
      e.setCancelled(true);
      pearl.remove();
    }
  }

  /** Flecha ou tridente de uma partida só volta para quem está nela. */
  @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
  public void onPickupArrow(PlayerPickupArrowEvent e) {
    Integer id = e.getArrow().getPersistentDataContainer().get(mm.matchKey, PersistentDataType.INTEGER);
    if (id == null) return;
    Match m = mm.matchOf(e.getPlayer().getUniqueId());
    if (m == null || m.id != id) {
      e.setCancelled(true);
      e.getArrow().remove();
      return;
    }
    // Com o próprio inventário cada um só recolhe as próprias flechas: ninguém fica com item do outro.
    if (m.kit == null && !(e.getArrow().getShooter() instanceof Player shooter && shooter.equals(e.getPlayer()))) {
      e.setCancelled(true);
    }
  }

  // ---------------------------------------------------------------- inventários

  @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
  public void onOpen(InventoryOpenEvent e) {
    if (!(e.getPlayer() instanceof Player p)) return;
    if (e.getInventory().getHolder() instanceof KitMenu) return;
    if (mm.isInvolved(p.getUniqueId())) {
      if (!SELF_INVENTORIES.contains(e.getInventory().getType()) && !p.hasPermission("uskduels.bypass")) {
        e.setCancelled(true);
      }
      return;
    }
    mm.purge(e.getInventory());
  }

  /** Rede de segurança: item de kit fora de partida some ao ser clicado. */
  @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
  public void onClick(InventoryClickEvent e) {
    if (!(e.getWhoClicked() instanceof Player p) || mm.matchOf(p.getUniqueId()) != null) return;
    if (mm.isKitItem(e.getCurrentItem())) {
      e.setCancelled(true);
      e.setCurrentItem(null);
    }
    if (mm.isKitItem(e.getCursor())) {
      e.setCancelled(true);
      p.setItemOnCursor(null);
    }
  }

  // ---------------------------------------------------------------- blocos de quem está duelando

  private boolean canBuild(Player p, Block b) {
    Match m = mm.matchOf(p.getUniqueId());
    return m != null && m.stage == Match.Stage.FIGHTING && m.build() && m.arena.region.contains(b);
  }

  @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
  public void onBreak(BlockBreakEvent e) {
    Player p = e.getPlayer();
    if (!mm.isInvolved(p.getUniqueId())) return;
    if (!canBuild(p, e.getBlock()) || e.getBlock().getState() instanceof InventoryHolder) {
      e.setCancelled(true);
      notice(p, "no-build");
      return;
    }
    e.setDropItems(false);
    e.setExpToDrop(0);
  }

  @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
  public void onPlace(BlockPlaceEvent e) {
    Player p = e.getPlayer();
    if (!mm.isInvolved(p.getUniqueId())) return;
    if (!canBuild(p, e.getBlockPlaced()) || e.getBlockPlaced().getState() instanceof Container) {
      e.setCancelled(true);
      notice(p, "no-build");
    }
  }

  @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
  public void onBucketEmpty(PlayerBucketEmptyEvent e) {
    if (mm.isInvolved(e.getPlayer().getUniqueId()) && !canBuild(e.getPlayer(), e.getBlock())) {
      e.setCancelled(true);
      notice(e.getPlayer(), "no-build");
    }
  }

  @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
  public void onBucketFill(PlayerBucketFillEvent e) {
    if (mm.isInvolved(e.getPlayer().getUniqueId()) && !canBuild(e.getPlayer(), e.getBlock())) {
      e.setCancelled(true);
      notice(e.getPlayer(), "no-build");
    }
  }

  @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
  public void onIgnite(BlockIgniteEvent e) {
    Player p = e.getPlayer();
    if (p != null && mm.isInvolved(p.getUniqueId()) && !canBuild(p, e.getBlock())) e.setCancelled(true);
  }

  @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
  public void onEntityPlace(EntityPlaceEvent e) {
    Player p = e.getPlayer();
    if (p != null && mm.isInvolved(p.getUniqueId()) && !canBuild(p, e.getBlock())) e.setCancelled(true);
  }

  @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
  public void onHangingPlace(HangingPlaceEvent e) {
    Player p = e.getPlayer();
    if (p != null && mm.isInvolved(p.getUniqueId())) e.setCancelled(true);
  }

  /** Na contagem e no fim da partida ninguém usa item nem mexe em nada. */
  @EventHandler(priority = EventPriority.LOW)
  public void onInteract(PlayerInteractEvent e) {
    Match m = mm.matchOf(e.getPlayer().getUniqueId());
    if (m != null && m.stage != Match.Stage.FIGHTING) e.setCancelled(true);
  }
}
