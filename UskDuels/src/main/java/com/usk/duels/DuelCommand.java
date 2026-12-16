package com.usk.duels;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

/** /duel: desafiar, responder, fila, espectar, estatísticas. */
final class DuelCommand implements TabExecutor {
  private static final List<String> SUBS = List.of("accept", "deny", "queue", "leave", "spectate", "stats", "top", "toggle", "help");
  private final UskDuels plugin;

  DuelCommand(UskDuels plugin) {
    this.plugin = plugin;
  }

  @Override
  public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
    Msg msg = plugin.msg();
    if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
      msg.send(sender, "help");
      return true;
    }
    String sub = args[0].toLowerCase(Locale.ROOT);
    if (sub.equals("top")) {
      top(sender);
      return true;
    }
    if (sub.equals("stats") && !(sender instanceof Player) && args.length < 2) {
      msg.send(sender, "players-only");
      return true;
    }
    if (sub.equals("stats")) {
      stats(sender, args.length >= 2 ? args[1] : sender.getName());
      return true;
    }
    if (!(sender instanceof Player p)) {
      msg.send(sender, "players-only");
      return true;
    }
    MatchManager mm = plugin.matches();
    switch (sub) {
      case "accept", "aceitar" -> mm.accept(p, args.length >= 2 ? args[1] : null);
      case "deny", "recusar" -> mm.deny(p, args.length >= 2 ? args[1] : null);
      case "toggle" -> {
        StatsStore.Stats s = plugin.stats().get(p.getUniqueId(), p.getName());
        s.accepting = !s.accepting;
        plugin.stats().save(p.getUniqueId());
        msg.send(p, s.accepting ? "toggle-on" : "toggle-off");
      }
      case "queue", "fila" -> {
        if (args.length < 2) {
          msg.send(p, "help");
          return true;
        }
        KitManager.Kit kit = plugin.kits().get(args[1]);
        if (kit == null) msg.send(p, "kit-not-found", Msg.p("kit", args[1]));
        else mm.joinQueue(p, kit);
      }
      case "leave", "sair" -> {
        if (mm.matchOf(p.getUniqueId()) != null) mm.forfeit(p);
        else if (mm.spectatingOf(p.getUniqueId()) != null) mm.stopSpectating(p.getUniqueId(), true);
        else if (mm.leaveQueues(p.getUniqueId())) msg.send(p, "queue-left");
        else msg.send(p, "not-in-queue");
      }
      case "spectate", "spec", "assistir" -> {
        if (args.length < 2) {
          msg.send(p, "help");
          return true;
        }
        Player t = Bukkit.getPlayerExact(args[1]);
        if (t == null) msg.send(p, "player-not-found", Msg.p("name", args[1]));
        else mm.spectate(p, t);
      }
      default -> challenge(p, args);
    }
    return true;
  }

  private void challenge(Player p, String[] args) {
    Msg msg = plugin.msg();
    Player t = Bukkit.getPlayerExact(args[0]);
    if (t == null) {
      msg.send(p, "player-not-found", Msg.p("name", args[0]));
      return;
    }
    if (args.length >= 2) {
      if (args[1].equalsIgnoreCase("own") || args[1].equalsIgnoreCase("proprio")) {
        plugin.matches().sendRequest(p, t, null);
        return;
      }
      KitManager.Kit kit = plugin.kits().get(args[1]);
      if (kit == null) msg.send(p, "kit-not-found", Msg.p("kit", args[1]));
      else plugin.matches().sendRequest(p, t, kit);
      return;
    }
    if (p.equals(t)) {
      msg.send(p, "self-duel");
      return;
    }
    KitMenu.open(plugin, p, t);
  }

  private void stats(CommandSender to, String name) {
    Player online = Bukkit.getPlayerExact(name);
    UUID id = online != null ? online.getUniqueId() : plugin.stats().findByName(name);
    StatsStore.Stats s = id == null ? null : plugin.stats().peek(id);
    if (s == null) {
      plugin.msg().send(to, "player-not-found", Msg.p("name", name));
      return;
    }
    plugin.msg().send(to, "stats", Msg.p("name", s.name == null ? name : s.name), Msg.p("wins", s.wins),
        Msg.p("losses", s.losses), Msg.p("draws", s.draws), Msg.p("rating", s.rating), Msg.p("streak", s.streak),
        Msg.p("best", s.best));
  }

  private void top(CommandSender to) {
    List<Map.Entry<UUID, StatsStore.Stats>> top = plugin.stats().top(10);
    if (top.isEmpty()) {
      plugin.msg().send(to, "top-empty");
      return;
    }
    plugin.msg().send(to, "top-header");
    int pos = 1;
    for (Map.Entry<UUID, StatsStore.Stats> e : top) {
      StatsStore.Stats s = e.getValue();
      plugin.msg().send(to, "top-line", Msg.p("pos", pos++), Msg.p("name", s.name == null ? "?" : s.name),
          Msg.p("rating", s.rating), Msg.p("wins", s.wins), Msg.p("losses", s.losses));
    }
  }

  @Override
  public List<String> onTabComplete(CommandSender sender, Command cmd, String label, String[] args) {
    List<String> out = new ArrayList<>();
    String cur = args[args.length - 1].toLowerCase(Locale.ROOT);
    if (args.length == 1) {
      out.addAll(SUBS);
      for (Player p : Bukkit.getOnlinePlayers()) if (!p.equals(sender)) out.add(p.getName());
    } else if (args.length == 2) {
      String sub = args[0].toLowerCase(Locale.ROOT);
      if (sub.equals("queue")) {
        for (KitManager.Kit k : plugin.kits().all()) out.add(k.name);
      } else if (List.of("accept", "deny", "spectate", "stats").contains(sub)) {
        for (Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
      } else if (!SUBS.contains(sub)) {
        for (KitManager.Kit k : plugin.kits().all()) out.add(k.name);
        if (plugin.getConfig().getBoolean("settings.own-inventory-enabled", true)) out.add("own");
      }
    }
    out.removeIf(s -> !s.toLowerCase(Locale.ROOT).startsWith(cur));
    return out;
  }
}
