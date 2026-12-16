package com.usk.duels;

import java.io.File;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.scheduler.BukkitRunnable;

/** Pedidos, fila, partidas, espectadores e a devolução do estado dos jogadores. */
final class MatchManager {
  record Request(UUID sender, UUID target, String kitKey, long created) {}

  private final UskDuels plugin;
  private final Msg msg;
  private final ArenaManager arenas;
  private final KitManager kits;
  private final StatsStore stats;
  private final File stateDir;

  private final Map<UUID, Match> inMatch = new HashMap<>();
  private final Map<UUID, Match> spectating = new HashMap<>();
  private final Map<UUID, PlayerState> states = new HashMap<>();
  /** alvo -> (quem pediu -> pedido) */
  private final Map<UUID, Map<UUID, Request>> requests = new HashMap<>();
  private final Map<UUID, Long> cooldowns = new HashMap<>();
  private final Map<UUID, Long> combat = new HashMap<>();
  /** chave do kit -> fila em ordem de chegada */
  private final Map<String, LinkedHashSet<UUID>> queues = new LinkedHashMap<>();
  private final Set<UUID> pendingRespawn = new HashSet<>();

  final NamespacedKey matchKey;
  final NamespacedKey kitKey;
  private int nextId = 1;

  MatchManager(UskDuels plugin, Msg msg, ArenaManager arenas, KitManager kits, StatsStore stats) {
    this.plugin = plugin;
    this.msg = msg;
    this.arenas = arenas;
    this.kits = kits;
    this.stats = stats;
    this.stateDir = new File(plugin.getDataFolder(), "restore");
    this.matchKey = new NamespacedKey(plugin, "match");
    this.kitKey = new NamespacedKey(plugin, "kit");
  }

  // ---------------------------------------------------------------- consulta

  Match matchOf(UUID u) {
    return inMatch.get(u);
  }

  Match spectatingOf(UUID u) {
    return spectating.get(u);
  }

  boolean isInvolved(UUID u) {
    return inMatch.containsKey(u) || spectating.containsKey(u);
  }

  boolean isActiveMatch(int id) {
    for (Match m : inMatch.values()) if (m.id == id && m.stage != Match.Stage.ENDING) return true;
    return false;
  }

  boolean hasPendingRestore(UUID u) {
    return states.containsKey(u) || stateFile(u).exists();
  }

  boolean isKitItem(ItemStack it) {
    return it != null && it.hasItemMeta() && it.getItemMeta().getPersistentDataContainer().has(kitKey, PersistentDataType.BYTE);
  }

  // ---------------------------------------------------------------- combate fora do duelo

  void tagCombat(Player a, Player b) {
    long now = System.currentTimeMillis();
    combat.put(a.getUniqueId(), now);
    combat.put(b.getUniqueId(), now);
  }

  private boolean inCombat(UUID u) {
    Long t = combat.get(u);
    return t != null && System.currentTimeMillis() - t < plugin.getConfig().getInt("settings.combat-tag-seconds", 15) * 1000L;
  }

  // ---------------------------------------------------------------- validação

  /** Chave da mensagem de erro, ou null se o jogador pode entrar num duelo agora. */
  String validate(Player p) {
    UUID id = p.getUniqueId();
    if (p.isDead() || p.getHealth() <= 0) return "dead";
    if (inMatch.containsKey(id) || hasPendingRestore(id)) return "busy-match";
    if (spectating.containsKey(id)) return "busy-spectating";
    if (plugin.getConfig().getStringList("settings.blacklisted-worlds").contains(p.getWorld().getName())) {
      return "blacklisted-world";
    }
    GameMode gm = p.getGameMode();
    if (gm != GameMode.SURVIVAL && gm != GameMode.ADVENTURE) return "bad-gamemode";
    if (inCombat(id)) return "in-combat";
    Material feet = p.getLocation().getBlock().getType();
    if (p.getFallDistance() > 3f || p.isGliding() || p.isInsideVehicle() || p.isSleeping() || p.getFireTicks() > 0
        || feet == Material.LAVA || feet == Material.FIRE || feet == Material.SOUL_FIRE) {
      return "not-safe";
    }
    if (arenas.at(p.getLocation()) != null) return "in-arena";
    return null;
  }

  private boolean check(Player p, CommandTarget to, boolean self) {
    String err = validate(p);
    if (err == null) return true;
    msg.send(to.sender, err, Msg.p("name", self ? "Você" : p.getName()));
    return false;
  }

  private record CommandTarget(Player sender) {}

  // ---------------------------------------------------------------- pedidos

  void sendRequest(Player s, Player t, KitManager.Kit kit) {
    if (s.equals(t)) {
      msg.send(s, "self-duel");
      return;
    }
    if (kit == null && !plugin.getConfig().getBoolean("settings.own-inventory-enabled", true)) {
      msg.send(s, "own-disabled");
      return;
    }
    CommandTarget to = new CommandTarget(s);
    if (!check(s, to, true) || !check(t, to, false)) return;
    if (!stats.get(t.getUniqueId(), t.getName()).accepting && !s.hasPermission("uskduels.bypass")) {
      msg.send(s, "not-accepting", Msg.p("name", t.getName()));
      return;
    }
    long now = System.currentTimeMillis();
    long cd = plugin.getConfig().getInt("settings.request-cooldown-seconds", 5) * 1000L;
    Long last = cooldowns.get(s.getUniqueId());
    if (last != null && now - last < cd && !s.hasPermission("uskduels.bypass")) {
      msg.send(s, "cooldown", Msg.p("seconds", (cd - (now - last) + 999) / 1000));
      return;
    }
    Map<UUID, Request> forT = requests.computeIfAbsent(t.getUniqueId(), k -> new LinkedHashMap<>());
    Request old = forT.get(s.getUniqueId());
    if (old != null && !expired(old)) {
      msg.send(s, "already-sent", Msg.p("name", t.getName()));
      return;
    }
    if (!arenas.anyUsable()) {
      msg.send(s, "no-arena");
      return;
    }
    forT.put(s.getUniqueId(), new Request(s.getUniqueId(), t.getUniqueId(), kit == null ? null : kit.name.toLowerCase(Locale.ROOT), now));
    cooldowns.put(s.getUniqueId(), now);
    String kitName = kitLabel(kit);
    int secs = plugin.getConfig().getInt("settings.request-expire-seconds", 30);
    msg.send(s, "request-sent", Msg.p("name", t.getName()), Msg.p("kit", kitName), Msg.p("seconds", secs));
    msg.send(t, "request-received", Msg.p("name", s.getName()), Msg.p("kit", kitName));
    Component accept = Component.text("[ACEITAR]", NamedTextColor.GREEN, TextDecoration.BOLD)
        .clickEvent(ClickEvent.runCommand("/duel accept " + s.getName()))
        .hoverEvent(HoverEvent.showText(Component.text("Aceitar o duelo de " + s.getName())));
    Component deny = Component.text("[RECUSAR]", NamedTextColor.RED, TextDecoration.BOLD)
        .clickEvent(ClickEvent.runCommand("/duel deny " + s.getName()))
        .hoverEvent(HoverEvent.showText(Component.text("Recusar")));
    t.sendMessage(accept.append(Component.space()).append(deny).append(Component.space())
        .append(msg.get("request-buttons", Msg.p("name", s.getName()))));
  }

  private boolean expired(Request r) {
    return System.currentTimeMillis() - r.created() > plugin.getConfig().getInt("settings.request-expire-seconds", 30) * 1000L;
  }

  private String kitLabel(KitManager.Kit kit) {
    return kit == null ? "Próprio inventário" : kit.name;
  }

  void accept(Player t, String senderName) {
    Request r = takeRequest(t, senderName);
    if (r == null) return;
    Player s = Bukkit.getPlayer(r.sender());
    if (s == null) {
      msg.send(t, "player-not-found", Msg.p("name", senderName == null ? "?" : senderName));
      return;
    }
    KitManager.Kit kit = null;
    if (r.kitKey() != null) {
      kit = kits.get(r.kitKey());
      if (kit == null) {
        msg.send(t, "kit-not-found", Msg.p("kit", r.kitKey()));
        return;
      }
    }
    start(s, t, kit, false);
  }

  void deny(Player t, String senderName) {
    Request r = takeRequest(t, senderName);
    if (r == null) return;
    Player s = Bukkit.getPlayer(r.sender());
    String name = s != null ? s.getName() : (senderName == null ? "?" : senderName);
    msg.send(t, "request-denied-target", Msg.p("name", name));
    if (s != null) msg.send(s, "request-denied-sender", Msg.p("name", t.getName()));
  }

  private Request takeRequest(Player t, String senderName) {
    Map<UUID, Request> forT = requests.get(t.getUniqueId());
    if (forT != null) forT.values().removeIf(this::expired);
    Request r = null;
    if (forT != null && !forT.isEmpty()) {
      if (senderName == null) {
        for (Request x : forT.values()) r = x; // o mais recente
      } else {
        for (Request x : forT.values()) {
          Player s = Bukkit.getPlayer(x.sender());
          if (s != null && s.getName().equalsIgnoreCase(senderName)) r = x;
        }
      }
    }
    if (r == null) {
      msg.send(t, "no-request", Msg.p("name_suffix", senderName == null ? "" : " de " + senderName));
      return null;
    }
    forT.remove(r.sender());
    return r;
  }

  private void clearRequests(UUID u) {
    requests.remove(u);
    for (Map<UUID, Request> m : requests.values()) m.remove(u);
  }

  // ---------------------------------------------------------------- fila

  void joinQueue(Player p, KitManager.Kit kit) {
    String key = kit.name.toLowerCase(Locale.ROOT);
    LinkedHashSet<UUID> q = queues.get(key);
    if (q != null && q.contains(p.getUniqueId())) {
      msg.send(p, "queue-already", Msg.p("kit", kit.name));
      return;
    }
    if (!check(p, new CommandTarget(p), true)) return;
    if (!arenas.anyUsable()) {
      msg.send(p, "no-arena");
      return;
    }
    leaveQueues(p.getUniqueId());
    queues.computeIfAbsent(key, k -> new LinkedHashSet<>()).add(p.getUniqueId());
    msg.send(p, "queue-joined", Msg.p("kit", kit.name));
    tickQueue();
  }

  boolean leaveQueues(UUID u) {
    boolean any = false;
    for (LinkedHashSet<UUID> q : queues.values()) any |= q.remove(u);
    return any;
  }

  void tickQueue() {
    for (Iterator<Map.Entry<String, LinkedHashSet<UUID>>> it = queues.entrySet().iterator(); it.hasNext(); ) {
      Map.Entry<String, LinkedHashSet<UUID>> e = it.next();
      KitManager.Kit kit = kits.get(e.getKey());
      LinkedHashSet<UUID> q = e.getValue();
      if (kit == null) {
        it.remove();
        continue;
      }
      q.removeIf(u -> {
        Player p = Bukkit.getPlayer(u);
        if (p == null) return true;
        String err = validate(p);
        if (err != null) {
          msg.send(p, err, Msg.p("name", "Você"));
          msg.send(p, "queue-left");
          return true;
        }
        return false;
      });
      while (q.size() >= 2 && arenas.pickReady() != null) {
        Iterator<UUID> qi = q.iterator();
        UUID ua = qi.next();
        qi.remove();
        UUID ub = qi.next();
        qi.remove();
        Player a = Bukkit.getPlayer(ua);
        Player b = Bukkit.getPlayer(ub);
        if (a == null || b == null) {
          if (a != null) q.add(ua);
          if (b != null) q.add(ub);
          continue;
        }
        if (!start(a, b, kit, true)) {
          if (validate(a) == null) q.add(ua);
          if (validate(b) == null) q.add(ub);
          break;
        }
      }
    }
  }

  // ---------------------------------------------------------------- partida

  boolean start(Player a, Player b, KitManager.Kit kit, boolean queued) {
    if (!check(a, new CommandTarget(a), true) || !check(b, new CommandTarget(b), true)) {
      String errA = validate(a);
      String errB = validate(b);
      if (errA != null) msg.send(b, errA, Msg.p("name", a.getName()));
      if (errB != null) msg.send(a, errB, Msg.p("name", b.getName()));
      return false;
    }
    Arena arena = arenas.pickReady();
    if (arena == null) {
      msg.send(a, "no-arena");
      msg.send(b, "no-arena");
      return false;
    }
    arena.state = Arena.State.IN_USE;
    arena.dirty = true;
    arenas.save();
    arenas.addTickets(arena);
    if (arena.snapshot.tileStates == null) arena.snapshot.captureTileStates();

    a.closeInventory();
    b.closeInventory();
    PlayerState sa = PlayerState.capture(a, kit != null);
    PlayerState sb = PlayerState.capture(b, kit != null);
    try {
      sa.write(stateFile(a.getUniqueId()));
      sb.write(stateFile(b.getUniqueId()));
    } catch (IOException ex) {
      plugin.getLogger().severe("Não consegui gravar o estado dos jogadores; duelo cancelado: " + ex);
      stateFile(a.getUniqueId()).delete();
      stateFile(b.getUniqueId()).delete();
      arena.state = Arena.State.IDLE;
      arena.dirty = false;
      arenas.save();
      arenas.removeTickets(arena);
      msg.send(a, "start-failed");
      msg.send(b, "start-failed");
      return false;
    }
    states.put(a.getUniqueId(), sa);
    states.put(b.getUniqueId(), sb);

    Match m = new Match(nextId++, arena, kit, a.getUniqueId(), a.getName(), ip(a), b.getUniqueId(), b.getName(), ip(b), queued);
    inMatch.put(a.getUniqueId(), m);
    inMatch.put(b.getUniqueId(), m);
    leaveQueues(a.getUniqueId());
    leaveQueues(b.getUniqueId());
    clearRequests(a.getUniqueId());
    clearRequests(b.getUniqueId());
    World w = arena.region.bukkitWorld();
    for (Entity e : w.getNearbyEntities(arena.region.box().expand(1.0))) {
      if (!(e instanceof Player)) m.keepEntities.add(e.getUniqueId());
    }

    try {
      prepare(a, kit);
      prepare(b, kit);
      if (!plugin.teleport(a, arena.spawn1) || !plugin.teleport(b, arena.spawn2)) {
        throw new IllegalStateException("teleporte para a arena recusado");
      }
    } catch (Exception ex) {
      plugin.getLogger().severe("Falha ao começar o duelo, devolvendo os jogadores: " + ex);
      m.stage = Match.Stage.ENDING;
      restoreParticipant(a.getUniqueId());
      restoreParticipant(b.getUniqueId());
      arenas.regenerate(arena, m.keepEntities, this::tickQueue);
      msg.send(a, "start-failed");
      msg.send(b, "start-failed");
      return false;
    }
    countdown(m);
    return true;
  }

  private static String ip(Player p) {
    InetSocketAddress addr = p.getAddress();
    return addr == null || addr.getAddress() == null ? "?" : addr.getAddress().getHostAddress();
  }

  private void prepare(Player p, KitManager.Kit kit) {
    p.setGameMode(GameMode.SURVIVAL);
    p.setAllowFlight(false);
    p.setFlying(false);
    p.setFallDistance(0f);
    p.setFireTicks(0);
    p.setFreezeTicks(0);
    for (PotionEffect pe : p.getActivePotionEffects()) p.removePotionEffect(pe.getType());
    AttributeInstance max = p.getAttribute(Attribute.MAX_HEALTH);
    p.setHealth(max == null ? 20.0 : max.getValue());
    p.setAbsorptionAmount(0);
    p.setFoodLevel(20);
    p.setSaturation(5f);
    p.setExhaustion(0f);
    p.setItemOnCursor(null);
    if (kit != null) {
      ItemStack[] items = kit.copyContents();
      for (ItemStack it : items) tagKitItem(it);
      Inventory inv = p.getInventory();
      inv.setContents(Arrays.copyOf(items, inv.getSize()));
      p.setLevel(0);
      p.setExp(0f);
      p.addPotionEffects(kit.effects);
    }
  }

  private void tagKitItem(ItemStack it) {
    if (it == null || it.getType().isAir()) return;
    ItemMeta meta = it.getItemMeta();
    if (meta == null) return;
    meta.getPersistentDataContainer().set(kitKey, PersistentDataType.BYTE, (byte) 1);
    it.setItemMeta(meta);
  }

  private void countdown(Match m) {
    int secs = plugin.getConfig().getInt("settings.countdown-seconds", 5);
    if (secs <= 0) {
      beginFight(m);
      return;
    }
    m.tasks.add(new BukkitRunnable() {
      int left = secs;

      @Override
      public void run() {
        if (m.stage != Match.Stage.COUNTDOWN) {
          cancel();
          return;
        }
        if (left <= 0) {
          cancel();
          beginFight(m);
          return;
        }
        for (UUID u : List.of(m.a, m.b)) {
          Player p = Bukkit.getPlayer(u);
          if (p == null) continue;
          msg.send(p, "countdown", Msg.p("seconds", left));
          p.showTitle(Title.title(msg.get("countdown-title", Msg.p("seconds", left)), Component.empty(),
              Title.Times.times(Duration.ZERO, Duration.ofMillis(900), Duration.ofMillis(100))));
        }
        left--;
      }
    }.runTaskTimer(plugin, 0L, 20L));
  }

  private void beginFight(Match m) {
    if (m.stage != Match.Stage.COUNTDOWN) return;
    m.stage = Match.Stage.FIGHTING;
    for (UUID u : List.of(m.a, m.b)) {
      Player p = Bukkit.getPlayer(u);
      if (p == null) continue;
      UUID opp = m.opponent(u);
      p.showTitle(Title.title(msg.get("fight-title"), Component.empty(),
          Title.Times.times(Duration.ZERO, Duration.ofMillis(1000), Duration.ofMillis(300))));
      msg.send(p, "match-start", Msg.p("opponent", m.name(opp)),
          Msg.p("opponent_rating", stats.get(opp, null).rating), Msg.p("kit", kitLabel(m.kit)),
          Msg.p("arena", m.arena.name));
    }
    int max = plugin.getConfig().getInt("settings.max-duration-seconds", 600);
    if (max > 0) {
      m.tasks.add(Bukkit.getScheduler().runTaskLater(plugin, () -> end(m, null, "tempo esgotado"), max * 20L));
    }
  }

  /** Encerra a partida. {@code winner} null = empate. Pode ser chamado mais de uma vez com segurança. */
  void end(Match m, UUID winner, String drawReason) {
    if (m.stage == Match.Stage.ENDING) return;
    m.stage = Match.Stage.ENDING;
    m.tasks.forEach(t -> t.cancel());
    m.tasks.clear();
    removePearls(m);

    UUID loser = winner == null ? null : m.opponent(winner);
    if (winner != null) applyResult(m, winner, loser);
    else applyDraw(m, drawReason == null ? "empate" : drawReason);

    // O perdedor sai na hora (está com pouca vida e não leva mais dano, mas não precisa esperar).
    if (loser != null) restoreParticipant(loser);
    long delay = winner != null ? Math.max(0, plugin.getConfig().getInt("settings.end-delay-seconds", 3)) * 20L : 1L;
    Bukkit.getScheduler().runTaskLater(plugin, () -> finish(m), Math.max(1L, delay));
  }

  private void finish(Match m) {
    for (UUID u : List.of(m.a, m.b)) {
      if (inMatch.get(u) == m) restoreParticipant(u);
    }
    for (UUID s : new ArrayList<>(m.spectators)) stopSpectating(s, false);
    arenas.regenerate(m.arena, m.keepEntities, this::tickQueue);
  }

  private void applyResult(Match m, UUID winner, UUID loser) {
    Player pw = Bukkit.getPlayer(winner);
    Player pl = Bukkit.getPlayer(loser);
    String wName = m.name(winner);
    String lName = m.name(loser);
    boolean sameIp = plugin.getConfig().getBoolean("settings.same-ip-no-stats", true) && m.ipA.equals(m.ipB);
    if (sameIp) {
      msg.send(pw, "win-norating", Msg.p("opponent", lName));
      msg.send(pl, "lose-norating", Msg.p("opponent", wName));
    } else {
      StatsStore.Stats sw = stats.get(winner, wName);
      StatsStore.Stats sl = stats.get(loser, lName);
      int k = plugin.getConfig().getInt("settings.k-factor", 32);
      double expected = 1.0 / (1.0 + Math.pow(10, (sl.rating - sw.rating) / 400.0));
      int delta = Math.max(1, (int) Math.round(k * (1.0 - expected)));
      sw.rating += delta;
      sl.rating = Math.max(0, sl.rating - delta);
      sw.wins++;
      sw.streak++;
      sw.best = Math.max(sw.best, sw.streak);
      sl.losses++;
      sl.streak = 0;
      stats.save(winner);
      stats.save(loser);
      msg.send(pw, "win", Msg.p("opponent", lName), Msg.p("rating", sw.rating), Msg.p("delta", delta));
      msg.send(pl, "lose", Msg.p("opponent", wName), Msg.p("rating", sl.rating), Msg.p("delta", delta));
    }
    for (UUID s : m.spectators) {
      msg.send(Bukkit.getPlayer(s), "spectator-result", Msg.p("winner", wName), Msg.p("loser", lName));
    }
  }

  private void applyDraw(Match m, String reason) {
    boolean sameIp = plugin.getConfig().getBoolean("settings.same-ip-no-stats", true) && m.ipA.equals(m.ipB);
    for (UUID u : List.of(m.a, m.b)) {
      msg.send(Bukkit.getPlayer(u), "draw", Msg.p("reason", reason));
      if (!sameIp) {
        StatsStore.Stats s = stats.get(u, m.name(u));
        s.draws++;
        s.streak = 0;
        stats.save(u);
      }
    }
    for (UUID s : m.spectators) msg.send(Bukkit.getPlayer(s), "spectator-draw");
  }

  /** Pérola lançada na partida não pode cair depois e puxar alguém de volta para a arena. */
  private void removePearls(Match m) {
    World w = m.arena.region.bukkitWorld();
    if (w == null) return;
    for (EnderPearl ep : w.getEntitiesByClass(EnderPearl.class)) {
      Integer id = ep.getPersistentDataContainer().get(matchKey, PersistentDataType.INTEGER);
      if (id != null && id == m.id) ep.remove();
    }
  }

  void forfeit(Player p) {
    Match m = inMatch.get(p.getUniqueId());
    if (m == null || m.stage == Match.Stage.ENDING) return;
    UUID opp = m.opponent(p.getUniqueId());
    msg.send(Bukkit.getPlayer(opp), "forfeit", Msg.p("name", p.getName()));
    for (UUID s : m.spectators) msg.send(Bukkit.getPlayer(s), "forfeit", Msg.p("name", p.getName()));
    end(m, opp, null);
  }

  // ---------------------------------------------------------------- espectador

  void spectate(Player p, Player target) {
    Match m = inMatch.get(target.getUniqueId());
    if (m == null || m.stage == Match.Stage.ENDING) {
      msg.send(p, "not-in-match", Msg.p("name", target.getName()));
      return;
    }
    if (!check(p, new CommandTarget(p), true)) return;
    leaveQueues(p.getUniqueId());
    p.closeInventory();
    PlayerState st = PlayerState.capture(p, false);
    try {
      st.write(stateFile(p.getUniqueId()));
    } catch (IOException ex) {
      plugin.getLogger().severe("Não consegui gravar o estado do espectador: " + ex);
      msg.send(p, "start-failed");
      return;
    }
    states.put(p.getUniqueId(), st);
    spectating.put(p.getUniqueId(), m);
    m.spectators.add(p.getUniqueId());
    p.setGameMode(GameMode.SPECTATOR);
    Location view = m.arena.spawn1.clone().add(0, 3, 0);
    if (!plugin.teleport(p, view)) {
      stopSpectating(p.getUniqueId(), false);
      msg.send(p, "start-failed");
      return;
    }
    msg.send(p, "spectate-start", Msg.p("name", target.getName()));
  }

  void stopSpectating(UUID u, boolean notify) {
    Match m = spectating.remove(u);
    if (m != null) m.spectators.remove(u);
    Player p = Bukkit.getPlayer(u);
    if (p == null) return; // o arquivo fica e a volta acontece quando ele entrar
    restoreNow(p);
    if (notify) msg.send(p, "spectate-stop");
  }

  // ---------------------------------------------------------------- devolução de estado

  private File stateFile(UUID u) {
    return new File(stateDir, u + ".yml");
  }

  private PlayerState loadState(UUID u) {
    PlayerState st = states.get(u);
    if (st != null) return st;
    File f = stateFile(u);
    if (!f.exists()) return null;
    try {
      return PlayerState.read(f);
    } catch (IOException ex) {
      plugin.getLogger().severe("Arquivo de restauração de " + u + " ilegível (mantido em restore/): " + ex);
      return null;
    }
  }

  /**
   * Morte de verdade de quem duela ou espectia (ex.: /kill, plugin que zera a vida). O drop já foi
   * cancelado; a devolução do estado acontece no respawn.
   */
  void handleDeath(Player p) {
    UUID u = p.getUniqueId();
    pendingRespawn.add(u);
    Match s = spectating.remove(u);
    if (s != null) s.spectators.remove(u);
    Match m = inMatch.remove(u);
    if (m != null && m.stage != Match.Stage.ENDING) end(m, m.opponent(u), null);
  }

  void restoreParticipant(UUID u) {
    inMatch.remove(u);
    if (pendingRespawn.contains(u)) return; // morto: volta no respawn
    Player p = Bukkit.getPlayer(u);
    if (p == null) return; // o arquivo fica e a volta acontece quando ele entrar
    if (p.isDead()) {
      pendingRespawn.add(u);
      return;
    }
    restoreNow(p);
  }

  /** Aplica o estado salvo, grava o playerdata e só então apaga o arquivo de restauração. */
  void restoreNow(Player p) {
    UUID u = p.getUniqueId();
    PlayerState st = loadState(u);
    if (st == null) return;
    boolean teleported;
    try {
      teleported = st.apply(p, plugin);
    } catch (Exception ex) {
      plugin.getLogger().severe("Falha ao devolver o estado de " + p.getName() + " (arquivo mantido): " + ex);
      return;
    }
    if (!st.hasInventory) purgeKitItems(p);
    p.saveData();
    states.remove(u);
    if (teleported) {
      stateFile(u).delete();
    } else {
      // Sem o teleporte (ex.: saindo do servidor) o arquivo fica e tudo é aplicado de novo na volta.
      plugin.getLogger().warning("Teleporte de volta de " + p.getName() + " recusado; a restauração repete quando ele entrar.");
    }
  }

  /** Remove qualquer item de kit fora de partida (rede de segurança contra vazamento). */
  void purgeKitItems(Player p) {
    if (inMatch.containsKey(p.getUniqueId())) return;
    purge(p.getInventory());
    purge(p.getEnderChest());
    if (isKitItem(p.getItemOnCursor())) p.setItemOnCursor(null);
  }

  void purge(Inventory inv) {
    ItemStack[] c = inv.getContents();
    boolean changed = false;
    for (int i = 0; i < c.length; i++) {
      if (isKitItem(c[i])) {
        c[i] = null;
        changed = true;
      }
    }
    if (changed) inv.setContents(c);
  }

  boolean takePendingRespawn(UUID u) {
    return pendingRespawn.remove(u);
  }

  Location restoreLocation(UUID u) {
    PlayerState st = loadState(u);
    return st == null ? null : st.location();
  }

  // ---------------------------------------------------------------- entrada e saída do servidor

  void handleQuit(Player p) {
    UUID u = p.getUniqueId();
    leaveQueues(u);
    clearRequests(u);
    Match m = inMatch.get(u);
    if (m != null) {
      if (m.stage != Match.Stage.ENDING) {
        UUID opp = m.opponent(u);
        msg.send(Bukkit.getPlayer(opp), "opponent-left", Msg.p("name", p.getName()));
        for (UUID s : m.spectators) msg.send(Bukkit.getPlayer(s), "opponent-left", Msg.p("name", p.getName()));
        end(m, opp, null); // devolve o estado de quem saiu agora, ainda dentro do evento de saída
      } else {
        restoreParticipant(u);
      }
    }
    if (spectating.containsKey(u)) stopSpectating(u, false);
    pendingRespawn.remove(u);
  }

  void handleJoin(Player p) {
    UUID u = p.getUniqueId();
    if (stateFile(u).exists() && !isInvolved(u)) {
      Bukkit.getScheduler().runTask(plugin, () -> {
        if (!p.isOnline()) return;
        if (p.isDead()) pendingRespawn.add(u);
        else restoreNow(p);
      });
    } else if (!isInvolved(u)) {
      purgeKitItems(p);
      Arena a = arenas.at(p.getLocation());
      if (a != null && a.locked() && !p.hasPermission("uskduels.bypass")) {
        plugin.teleport(p, p.getWorld().getSpawnLocation());
      }
    }
  }

  // ---------------------------------------------------------------- relógio

  void tick() {
    for (Iterator<Map.Entry<UUID, Map<UUID, Request>>> it = requests.entrySet().iterator(); it.hasNext(); ) {
      Map.Entry<UUID, Map<UUID, Request>> e = it.next();
      for (Iterator<Request> ri = e.getValue().values().iterator(); ri.hasNext(); ) {
        Request r = ri.next();
        if (!expired(r)) continue;
        ri.remove();
        Player s = Bukkit.getPlayer(r.sender());
        Player t = Bukkit.getPlayer(r.target());
        if (s != null && t != null) {
          msg.send(s, "request-expired-sender", Msg.p("name", t.getName()));
          msg.send(t, "request-expired-target", Msg.p("name", s.getName()));
        }
      }
      if (e.getValue().isEmpty()) it.remove();
    }
    long limit = System.currentTimeMillis() - plugin.getConfig().getInt("settings.combat-tag-seconds", 15) * 1000L;
    combat.values().removeIf(t -> t < limit);
    tickQueue();
  }

  /** Desligando: devolve todo mundo na hora. As arenas ficam marcadas e regeneram no próximo início. */
  void shutdown() {
    Set<Match> all = new HashSet<>(inMatch.values());
    for (Match m : all) {
      m.stage = Match.Stage.ENDING;
      m.tasks.forEach(t -> t.cancel());
      for (UUID u : List.of(m.a, m.b)) {
        inMatch.remove(u);
        Player p = Bukkit.getPlayer(u);
        if (p != null && !p.isDead()) restoreNow(p);
      }
      for (UUID s : new ArrayList<>(m.spectators)) {
        spectating.remove(s);
        Player p = Bukkit.getPlayer(s);
        if (p != null) restoreNow(p);
      }
    }
    for (UUID s : new ArrayList<>(spectating.keySet())) {
      Player p = Bukkit.getPlayer(s);
      if (p != null) restoreNow(p);
    }
    spectating.clear();
    requests.clear();
    queues.clear();
  }

  /** Quando o plugin liga com gente online (reload): devolve quem tinha arquivo pendente. */
  void restoreOnlineOnEnable() {
    for (Player p : Bukkit.getOnlinePlayers()) {
      if (stateFile(p.getUniqueId()).exists()) {
        if (p.isDead()) pendingRespawn.add(p.getUniqueId());
        else restoreNow(p);
      }
    }
  }

  void stopByAdmin(Player target) {
    Match m = inMatch.get(target.getUniqueId());
    if (m != null) end(m, null, "parado por um admin");
  }

  Set<String> queueKits() {
    return queues.keySet();
  }
}
