package com.usk.duels;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

/** /duels: arenas, kits e manutenção. */
final class AdminCommand implements TabExecutor {
  private final UskDuels plugin;

  AdminCommand(UskDuels plugin) {
    this.plugin = plugin;
  }

  private static void ok(CommandSender s, String text) {
    s.sendMessage(Component.text(text, NamedTextColor.GREEN));
  }

  private static void err(CommandSender s, String text) {
    s.sendMessage(Component.text(text, NamedTextColor.RED));
  }

  private static void help(CommandSender s) {
    s.sendMessage(Component.text(String.join("\n",
        "UskDuels - admin",
        "/duels wand  - varinha (esquerdo canto 1, direito canto 2)",
        "/duels arena create <nome>  - cria com a seleção e salva o snapshot",
        "/duels arena setspawn <nome> <1|2>  - spawn de cada lado (onde você está)",
        "/duels arena snapshot <nome>  - salva de novo depois de editar a arena",
        "/duels arena regen <nome>  - volta a arena ao snapshot agora",
        "/duels arena enable|disable|delete|info|tp <nome>",
        "/duels arena list",
        "/duels kit save <nome>  - salva seu inventário e efeitos como kit (item na mão = ícone)",
        "/duels kit build <nome> <true|false>  - se o kit pode quebrar e colocar blocos",
        "/duels kit delete <nome> | /duels kit list",
        "/duels stop <jogador>  - encerra o duelo dele em empate",
        "/duels resetstats <jogador> | /duels reload"), NamedTextColor.YELLOW));
  }

  @Override
  public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
    if (args.length == 0) {
      help(sender);
      return true;
    }
    switch (args[0].toLowerCase(Locale.ROOT)) {
      case "wand" -> {
        if (sender instanceof Player p) {
          p.getInventory().addItem(plugin.arenas().wand());
          ok(p, "Varinha entregue. Esquerdo marca o canto 1, direito o canto 2.");
        } else {
          plugin.msg().send(sender, "players-only");
        }
      }
      case "arena" -> arena(sender, args);
      case "kit" -> kit(sender, args);
      case "stop" -> {
        if (args.length < 2) {
          help(sender);
          return true;
        }
        Player t = Bukkit.getPlayerExact(args[1]);
        if (t == null || plugin.matches().matchOf(t.getUniqueId()) == null) err(sender, "Esse jogador não está em duelo.");
        else {
          plugin.matches().stopByAdmin(t);
          ok(sender, "Duelo encerrado.");
        }
      }
      case "resetstats" -> {
        if (args.length < 2) {
          help(sender);
          return true;
        }
        Player t = Bukkit.getPlayerExact(args[1]);
        UUID id = t != null ? t.getUniqueId() : plugin.stats().findByName(args[1]);
        if (id == null) err(sender, "Jogador sem estatísticas.");
        else {
          plugin.stats().reset(id);
          ok(sender, "Estatísticas zeradas.");
        }
      }
      case "reload" -> {
        plugin.reloadConfig();
        plugin.msg().reload();
        ok(sender, "Config e mensagens recarregadas. Arenas e kits não mudam com reload.");
      }
      default -> help(sender);
    }
    return true;
  }

  private void arena(CommandSender sender, String[] args) {
    ArenaManager am = plugin.arenas();
    if (args.length < 2) {
      help(sender);
      return;
    }
    String sub = args[1].toLowerCase(Locale.ROOT);
    if (sub.equals("list")) {
      if (am.all().isEmpty()) {
        err(sender, "Nenhuma arena criada.");
        return;
      }
      for (Arena a : am.all()) {
        sender.sendMessage(Component.text(a.name + ": " + a.problem() + " (" + a.region.volume() + " blocos)",
            a.ready() ? NamedTextColor.GREEN : NamedTextColor.YELLOW));
      }
      return;
    }
    if (args.length < 3) {
      help(sender);
      return;
    }
    String name = args[2];
    if (sub.equals("create")) {
      if (!(sender instanceof Player p)) {
        plugin.msg().send(sender, "players-only");
        return;
      }
      String e = am.create(name, p);
      if (e != null) err(p, e);
      else ok(p, "Arena " + name + " criada. Agora: /duels arena setspawn " + name + " 1 e 2.");
      return;
    }
    Arena a = am.get(name);
    if (a == null) {
      err(sender, "Arena " + name + " não existe.");
      return;
    }
    switch (sub) {
      case "setspawn" -> {
        if (!(sender instanceof Player p)) {
          plugin.msg().send(sender, "players-only");
          return;
        }
        if (args.length < 4 || !(args[3].equals("1") || args[3].equals("2"))) {
          err(p, "Use /duels arena setspawn " + a.name + " <1|2>");
          return;
        }
        if (!a.region.contains(p.getLocation())) {
          err(p, "Fique dentro da arena para marcar o spawn.");
          return;
        }
        if (args[3].equals("1")) a.spawn1 = p.getLocation().clone();
        else a.spawn2 = p.getLocation().clone();
        am.save();
        ok(p, "Spawn " + args[3] + " da arena " + a.name + " salvo. Situação: " + a.problem() + ".");
      }
      case "snapshot" -> {
        if (a.state != Arena.State.IDLE) {
          err(sender, "Só com a arena parada (agora: " + a.problem() + ").");
          return;
        }
        am.recapture(a, sender instanceof Player p ? p : null);
      }
      case "regen" -> {
        if (a.state != Arena.State.IDLE) {
          err(sender, "Só com a arena parada (agora: " + a.problem() + ").");
          return;
        }
        am.regenerate(a, null, () -> ok(sender, "Arena " + a.name + " regenerada."));
      }
      case "enable", "disable" -> {
        a.enabled = sub.equals("enable");
        am.save();
        ok(sender, "Arena " + a.name + (a.enabled ? " ativada." : " desativada (partidas em andamento terminam normalmente)."));
      }
      case "delete" -> {
        if (am.delete(a)) ok(sender, "Arena " + a.name + " apagada.");
        else err(sender, "Só dá para apagar com a arena parada.");
      }
      case "info" -> sender.sendMessage(Component.text(String.join("\n",
          "Arena " + a.name + ": " + a.problem(),
          "Mundo " + a.region.world() + ", de " + a.region.minX() + "," + a.region.minY() + "," + a.region.minZ()
              + " até " + a.region.maxX() + "," + a.region.maxY() + "," + a.region.maxZ(),
          "Spawn 1: " + (a.spawn1 == null ? "-" : fmt(a.spawn1)) + " | Spawn 2: " + (a.spawn2 == null ? "-" : fmt(a.spawn2))),
          NamedTextColor.YELLOW));
      case "tp" -> {
        if (sender instanceof Player p) {
          plugin.teleport(p, a.spawn1 != null ? a.spawn1 : a.region.center());
        }
      }
      default -> help(sender);
    }
  }

  private static String fmt(org.bukkit.Location l) {
    return l.getBlockX() + "," + l.getBlockY() + "," + l.getBlockZ();
  }

  private void kit(CommandSender sender, String[] args) {
    KitManager km = plugin.kits();
    if (args.length < 2) {
      help(sender);
      return;
    }
    String sub = args[1].toLowerCase(Locale.ROOT);
    if (sub.equals("list")) {
      if (km.all().isEmpty()) err(sender, "Nenhum kit criado.");
      for (KitManager.Kit k : km.all()) {
        sender.sendMessage(Component.text(k.name + (k.build ? " (constrói)" : " (sem construir)"), NamedTextColor.YELLOW));
      }
      return;
    }
    if (args.length < 3) {
      help(sender);
      return;
    }
    switch (sub) {
      case "save" -> {
        if (!(sender instanceof Player p)) {
          plugin.msg().send(sender, "players-only");
          return;
        }
        if (plugin.matches().isInvolved(p.getUniqueId())) {
          err(p, "Não dá para salvar kit no meio de um duelo.");
          return;
        }
        String e = km.saveFrom(p, args[2]);
        if (e != null) err(p, e);
        else ok(p, "Kit " + args[2] + " salvo com seu inventário e efeitos atuais.");
      }
      case "build" -> {
        KitManager.Kit k = km.get(args[2]);
        if (k == null || args.length < 4) {
          err(sender, "Use /duels kit build <kit> <true|false>");
          return;
        }
        k.build = Boolean.parseBoolean(args[3]);
        km.save();
        ok(sender, "Kit " + k.name + (k.build ? " agora pode construir." : " agora não constrói."));
      }
      case "delete" -> {
        if (km.delete(args[2])) ok(sender, "Kit apagado.");
        else err(sender, "Kit não existe.");
      }
      default -> help(sender);
    }
  }

  @Override
  public List<String> onTabComplete(CommandSender sender, Command cmd, String label, String[] args) {
    List<String> out = new ArrayList<>();
    if (args.length == 1) out.addAll(List.of("wand", "arena", "kit", "stop", "resetstats", "reload"));
    else if (args.length == 2 && args[0].equalsIgnoreCase("arena")) {
      out.addAll(List.of("create", "setspawn", "snapshot", "regen", "enable", "disable", "delete", "info", "tp", "list"));
    } else if (args.length == 2 && args[0].equalsIgnoreCase("kit")) {
      out.addAll(List.of("save", "build", "delete", "list"));
    } else if (args.length == 3 && args[0].equalsIgnoreCase("arena")) {
      for (Arena a : plugin.arenas().all()) out.add(a.name);
    } else if (args.length == 3 && args[0].equalsIgnoreCase("kit")) {
      for (KitManager.Kit k : plugin.kits().all()) out.add(k.name);
    } else if (args.length == 4 && args[1].equalsIgnoreCase("setspawn")) {
      out.addAll(List.of("1", "2"));
    } else if (args.length == 4 && args[1].equalsIgnoreCase("build")) {
      out.addAll(List.of("true", "false"));
    } else if (args.length == 2) {
      for (Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
    }
    String cur = args[args.length - 1].toLowerCase(Locale.ROOT);
    out.removeIf(s -> !s.toLowerCase(Locale.ROOT).startsWith(cur));
    return out;
  }
}
