package com.usk.login;

import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

public final class UskLoginPlugin extends JavaPlugin {
  /** Comandos liberados antes do login (sem a barra e sem o "usklogin:"). */
  static final Set<String> AUTH_COMMANDS = Set.of("login", "l", "logar", "register", "reg", "registrar");
  /** Comandos cujo texto leva senha e não pode aparecer no console. */
  static final Set<String> SECRET_COMMANDS = Set.of(
      "login", "l", "logar", "register", "reg", "registrar", "changepassword", "trocarsenha");

  private final MiniMessage mm = MiniMessage.miniMessage();
  private AccountStore store;
  private FloodgateHook floodgate;

  /** Quem ainda não fez login. Tudo que não está aqui está liberado. */
  private final Set<UUID> pending = ConcurrentHashMap.newKeySet();
  /** Conta lida no pré-login (thread assíncrona), usada no join. */
  private final Map<UUID, Optional<AccountStore.Account>> preloaded = new ConcurrentHashMap<>();
  private final Map<UUID, Integer> attempts = new ConcurrentHashMap<>();
  private final Map<UUID, BukkitTask> timeouts = new ConcurrentHashMap<>();
  /** Evita /login repetido enquanto o hash anterior ainda está sendo calculado. */
  private final Set<UUID> busy = ConcurrentHashMap.newKeySet();
  /** Quem recebeu cegueira do plugin (para não tirar cegueira que veio do jogo). */
  private final Set<UUID> blinded = ConcurrentHashMap.newKeySet();

  @Override
  public void onEnable() {
    saveDefaultConfig();
    store = new AccountStore(getDataFolder());
    try {
      getDataFolder().mkdirs();
      store.open();
    } catch (SQLException e) {
      getLogger().log(Level.SEVERE, "Não consegui abrir o banco de contas; desligando o UskLogin.", e);
      Bukkit.getPluginManager().disablePlugin(this);
      return;
    }
    floodgate = FloodgateHook.detect();
    if (floodgate.available()) getLogger().info("Floodgate encontrado: jogadores Bedrock entram sem senha.");

    try {
      PasswordLogFilter.install(SECRET_COMMANDS);
    } catch (LinkageError | ClassCastException e) {
      getLogger().warning("Não consegui instalar o filtro de senhas do console: " + e);
    }

    Bukkit.getPluginManager().registerEvents(new LoginListener(this), this);

    // /reload ou plugin ligado com gente online: todo mundo precisa logar de novo.
    for (Player p : Bukkit.getOnlinePlayers()) {
      UUID id = p.getUniqueId();
      runAsync(() -> preloaded.put(id, loadQuietly(id)), () -> startAuth(p));
    }
  }

  @Override
  public void onDisable() {
    for (Player p : Bukkit.getOnlinePlayers()) removeBlindness(p);
    timeouts.values().forEach(BukkitTask::cancel);
    if (store != null) store.close();
  }

  // ---------------------------------------------------------------- estado

  AccountStore store() {
    return store;
  }

  boolean needsAuth(Player p) {
    return pending.contains(p.getUniqueId());
  }

  void preload(UUID uuid, Optional<AccountStore.Account> account) {
    preloaded.put(uuid, account);
  }

  /** Chamado no join: decide se entra direto (sessão/Bedrock) ou precisa de senha. */
  void startAuth(Player p) {
    UUID id = p.getUniqueId();
    if (!p.isOnline()) return;
    pending.add(id);
    attempts.remove(id);
    String ip = ipOf(p);

    if (getConfig().getBoolean("floodgate-auto-login", true) && floodgate.isBedrock(id)) {
      authenticate(p, "floodgate-login");
      return;
    }

    Optional<AccountStore.Account> acc = preloaded.getOrDefault(id, Optional.empty());
    if (acc.isPresent() && acc.get().registered() && sessionValid(acc.get(), ip)) {
      authenticate(p, "session-resumed");
      return;
    }

    applyBlindness(p);
    send(p, acc.isPresent() && acc.get().registered() ? "need-login" : "need-register");
    scheduleTimeout(p);
  }

  void onQuit(Player p) {
    UUID id = p.getUniqueId();
    boolean wasAuthed = !pending.remove(id);
    preloaded.remove(id);
    attempts.remove(id);
    busy.remove(id);
    BukkitTask t = timeouts.remove(id);
    if (t != null) t.cancel();
    if (blinded.contains(id)) removeBlindness(p);
    if (wasAuthed) {
      // A sessão conta a partir da saída: voltar do mesmo IP logo depois não pede senha.
      String ip = ipOf(p);
      long now = Instant.now().getEpochSecond();
      runAsync(() -> {
        try {
          store.touch(id, ip, now);
        } catch (SQLException e) {
          getLogger().warning("Falha ao salvar sessão de " + p.getName() + ": " + e.getMessage());
        }
      }, null);
    }
  }

  private void authenticate(Player p, String messageKey) {
    UUID id = p.getUniqueId();
    pending.remove(id);
    attempts.remove(id);
    BukkitTask t = timeouts.remove(id);
    if (t != null) t.cancel();
    removeBlindness(p);
    send(p, messageKey);
    String ip = ipOf(p);
    long now = Instant.now().getEpochSecond();
    runAsync(() -> {
      try {
        store.touch(id, ip, now);
      } catch (SQLException e) {
        getLogger().warning("Falha ao salvar login de " + p.getName() + ": " + e.getMessage());
      }
    }, null);
  }

  private boolean sessionValid(AccountStore.Account a, String ip) {
    long minutes = getConfig().getLong("session-minutes", 10);
    if (minutes <= 0 || a.lastIp() == null || !a.lastIp().equals(ip) || a.lastLogin() <= 0) return false;
    return Instant.now().getEpochSecond() - a.lastLogin() <= minutes * 60;
  }

  private void scheduleTimeout(Player p) {
    UUID id = p.getUniqueId();
    int seconds = Math.max(15, getConfig().getInt("auth-timeout-seconds", 60));
    BukkitTask old = timeouts.put(id, Bukkit.getScheduler().runTaskLater(this, () -> {
      timeouts.remove(id);
      if (p.isOnline() && pending.contains(id)) p.kick(plain("timeout"));
    }, seconds * 20L));
    if (old != null) old.cancel();
  }

  private void applyBlindness(Player p) {
    if (!getConfig().getBoolean("blind-while-unauthenticated", true)) return;
    int ticks = (Math.max(15, getConfig().getInt("auth-timeout-seconds", 60)) + 10) * 20;
    // Duração limitada de propósito: se o plugin for removido, a cegueira acaba sozinha.
    p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, ticks, 0, false, false, false));
    blinded.add(p.getUniqueId());
  }

  private void removeBlindness(Player p) {
    if (blinded.remove(p.getUniqueId())) p.removePotionEffect(PotionEffectType.BLINDNESS);
  }

  // ---------------------------------------------------------------- comandos

  @Override
  public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
    String name = command.getName().toLowerCase(Locale.ROOT);
    if (name.equals("usklogin")) return adminCommand(sender, args);
    if (!(sender instanceof Player p)) {
      sender.sendMessage("Use dentro do jogo.");
      return true;
    }
    switch (name) {
      case "register" -> register(p, args);
      case "login" -> login(p, args);
      case "changepassword" -> changePassword(p, args);
      case "logout" -> logout(p);
      default -> {
        return false;
      }
    }
    return true;
  }

  @Override
  public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
    if (command.getName().equalsIgnoreCase("usklogin")) {
      if (args.length == 1) {
        return List.of("reload", "info", "unregister", "setpassword").stream()
            .filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
      }
      if (args.length == 2 && !args[0].equalsIgnoreCase("reload")) return null; // nicks online
    }
    return List.of();
  }

  private void register(Player p, String[] args) {
    UUID id = p.getUniqueId();
    if (!needsAuth(p)) {
      send(p, "already-logged-in");
      return;
    }
    if (args.length < 2) {
      send(p, "need-register");
      return;
    }
    Optional<AccountStore.Account> acc = preloaded.getOrDefault(id, Optional.empty());
    if (acc.isPresent() && acc.get().registered()) {
      send(p, "already-registered");
      return;
    }
    if (!args[0].equals(args[1])) {
      send(p, "passwords-dont-match");
      return;
    }
    if (!passwordOk(p, args[0])) return;
    if (!busy.add(id)) {
      send(p, "please-wait");
      return;
    }
    String password = args[0];
    String nick = p.getName();
    String ip = ipOf(p);
    runAsync(() -> {
      try {
        String hash = PasswordHasher.hash(password);
        long now = Instant.now().getEpochSecond();
        store.savePassword(id, nick, hash, ip, now);
        preloaded.put(id, Optional.of(new AccountStore.Account(id, nick, hash, ip, now)));
      } catch (SQLException e) {
        getLogger().log(Level.WARNING, "Falha ao registrar " + nick, e);
        preloaded.put(id, Optional.empty());
      }
    }, () -> {
      busy.remove(id);
      if (!p.isOnline()) return;
      Optional<AccountStore.Account> now = preloaded.getOrDefault(id, Optional.empty());
      if (now.isPresent() && now.get().registered()) authenticate(p, "registered");
      else p.sendMessage(Component.text("Erro ao salvar a conta. Avise um admin."));
    });
  }

  private void login(Player p, String[] args) {
    UUID id = p.getUniqueId();
    if (!needsAuth(p)) {
      send(p, "already-logged-in");
      return;
    }
    if (args.length < 1) {
      send(p, "need-login");
      return;
    }
    Optional<AccountStore.Account> acc = preloaded.getOrDefault(id, Optional.empty());
    if (acc.isEmpty() || !acc.get().registered()) {
      send(p, "not-registered");
      return;
    }
    if (!busy.add(id)) {
      send(p, "please-wait");
      return;
    }
    String password = args[0];
    String stored = acc.get().password();
    String nick = p.getName();
    String ip = ipOf(p);
    AtomicBoolean ok = new AtomicBoolean();
    runAsync(() -> {
      ok.set(PasswordHasher.verify(password, stored));
      if (ok.get() && PasswordHasher.needsRehash(stored)) {
        // Conta antiga em texto puro (ou hash fraco): regrava com o hash atual.
        try {
          String hash = PasswordHasher.hash(password);
          long now = Instant.now().getEpochSecond();
          store.savePassword(id, nick, hash, ip, now);
          preloaded.put(id, Optional.of(new AccountStore.Account(id, nick, hash, ip, now)));
        } catch (SQLException e) {
          getLogger().warning("Falha ao atualizar hash de " + nick + ": " + e.getMessage());
        }
      }
    }, () -> {
      busy.remove(id);
      if (!p.isOnline() || !needsAuth(p)) return;
      if (ok.get()) {
        authenticate(p, "logged-in");
        return;
      }
      int max = Math.max(1, getConfig().getInt("max-login-attempts", 5));
      int used = attempts.merge(id, 1, Integer::sum);
      if (used >= max) {
        p.kick(plain("too-many-attempts"));
        getLogger().info(nick + " foi expulso por errar a senha " + used + " vezes (IP " + ip + ").");
      } else {
        send(p, "wrong-password", Placeholder.unparsed("left", String.valueOf(max - used)));
      }
    });
  }

  private void changePassword(Player p, String[] args) {
    UUID id = p.getUniqueId();
    if (needsAuth(p)) {
      send(p, "must-login-first");
      return;
    }
    if (args.length < 2) {
      p.sendMessage(Component.text("Use: /changepassword <senha-atual> <senha-nova>"));
      return;
    }
    Optional<AccountStore.Account> acc = preloaded.getOrDefault(id, Optional.empty());
    if (acc.isEmpty() || !acc.get().registered()) {
      // Ex.: jogador Bedrock que entrou sem senha: não tem senha para trocar.
      send(p, "not-registered");
      return;
    }
    if (!passwordOk(p, args[1])) return;
    if (!busy.add(id)) {
      send(p, "please-wait");
      return;
    }
    String current = args[0];
    String next = args[1];
    String stored = acc.get().password();
    String nick = p.getName();
    String ip = ipOf(p);
    AtomicBoolean ok = new AtomicBoolean();
    runAsync(() -> {
      if (!PasswordHasher.verify(current, stored)) return;
      try {
        String hash = PasswordHasher.hash(next);
        long now = Instant.now().getEpochSecond();
        store.savePassword(id, nick, hash, ip, now);
        preloaded.put(id, Optional.of(new AccountStore.Account(id, nick, hash, ip, now)));
        ok.set(true);
      } catch (SQLException e) {
        getLogger().warning("Falha ao trocar senha de " + nick + ": " + e.getMessage());
      }
    }, () -> {
      busy.remove(id);
      if (!p.isOnline()) return;
      if (ok.get()) send(p, "password-changed");
      else send(p, "wrong-password", Placeholder.unparsed("left", "-"));
    });
  }

  private void logout(Player p) {
    if (needsAuth(p)) {
      send(p, "must-login-first");
      return;
    }
    UUID id = p.getUniqueId();
    runAsync(() -> {
      try {
        store.clearSession(id);
      } catch (SQLException e) {
        getLogger().warning("Falha ao limpar sessão de " + p.getName() + ": " + e.getMessage());
      }
      preloaded.put(id, loadQuietly(id));
    }, () -> {
      if (!p.isOnline()) return;
      pending.add(id);
      attempts.remove(id);
      send(p, "logged-out");
      applyBlindness(p);
      send(p, "need-login");
      scheduleTimeout(p);
    });
  }

  private boolean adminCommand(CommandSender sender, String[] args) {
    if (!sender.hasPermission("usklogin.admin")) {
      sender.sendMessage(Component.text("Sem permissão."));
      return true;
    }
    String sub = args.length > 0 ? args[0].toLowerCase(Locale.ROOT) : "";
    switch (sub) {
      case "reload" -> {
        reloadConfig();
        sender.sendMessage(Component.text("UskLogin: config recarregada."));
      }
      case "info" -> {
        if (args.length < 2) return false;
        String nick = args[1];
        runAsync(() -> {
          try {
            Optional<AccountStore.Account> a = store.findRegisteredByName(nick);
            String msg = a.map(acc -> "UskLogin: " + acc.name() + " registrado, último login "
                    + (acc.lastLogin() > 0 ? Instant.ofEpochSecond(acc.lastLogin()) : "nunca")
                    + (acc.lastIp() != null ? " (IP " + acc.lastIp() + ")" : ""))
                .orElse("UskLogin: " + nick + " não tem conta.");
            Bukkit.getScheduler().runTask(this, () -> sender.sendMessage(Component.text(msg)));
          } catch (SQLException e) {
            Bukkit.getScheduler().runTask(this, () -> sender.sendMessage(Component.text("Erro: " + e.getMessage())));
          }
        }, null);
      }
      case "unregister" -> {
        if (args.length < 2) return false;
        String nick = args[1];
        runAsync(() -> {
          int n;
          try {
            n = store.deleteByName(nick);
          } catch (SQLException e) {
            n = -1;
          }
          int removed = n;
          Bukkit.getScheduler().runTask(this, () -> {
            if (removed < 0) {
              sender.sendMessage(Component.text("Erro ao apagar a conta."));
              return;
            }
            sender.sendMessage(Component.text(removed > 0
                ? "UskLogin: conta de " + nick + " apagada." : "UskLogin: " + nick + " não tinha conta."));
            Player online = Bukkit.getPlayerExact(nick);
            if (online != null) {
              preloaded.put(online.getUniqueId(), Optional.empty());
              online.kick(Component.text("Sua conta foi apagada por um admin. Entre de novo e registre outra senha."));
            }
          });
        }, null);
      }
      case "setpassword" -> {
        if (args.length < 3) return false;
        String nick = args[1];
        String password = args[2];
        int min = getConfig().getInt("password.min-length", 6);
        if (password.length() < min) {
          sender.sendMessage(Component.text("A senha precisa ter pelo menos " + min + " caracteres."));
          return true;
        }
        Player online = Bukkit.getPlayerExact(nick);
        UUID id = online != null ? online.getUniqueId()
            : UUID.nameUUIDFromBytes(("OfflinePlayer:" + nick).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        String exactName = online != null ? online.getName() : nick;
        runAsync(() -> {
          try {
            String hash = PasswordHasher.hash(password);
            store.savePassword(id, exactName, hash, null, 0);
            if (online != null) {
              preloaded.put(id, Optional.of(new AccountStore.Account(id, exactName, hash, null, 0)));
            }
            Bukkit.getScheduler().runTask(this, () ->
                sender.sendMessage(Component.text("UskLogin: senha de " + exactName + " definida.")));
          } catch (SQLException e) {
            Bukkit.getScheduler().runTask(this, () -> sender.sendMessage(Component.text("Erro: " + e.getMessage())));
          }
        }, null);
      }
      default -> {
        return false;
      }
    }
    return true;
  }

  private boolean passwordOk(Player p, String password) {
    int min = getConfig().getInt("password.min-length", 6);
    int max = getConfig().getInt("password.max-length", 64);
    if (password.length() < min) {
      send(p, "password-too-short", Placeholder.unparsed("min", String.valueOf(min)));
      return false;
    }
    if (password.length() > max) {
      send(p, "password-too-long", Placeholder.unparsed("max", String.valueOf(max)));
      return false;
    }
    if (password.equalsIgnoreCase(p.getName())) {
      send(p, "password-is-name");
      return false;
    }
    return true;
  }

  // ---------------------------------------------------------------- utilidades

  Optional<AccountStore.Account> loadQuietly(UUID id) {
    try {
      return store.find(id);
    } catch (SQLException e) {
      getLogger().warning("Falha ao ler conta " + id + ": " + e.getMessage());
      return Optional.empty();
    }
  }

  /** Roda {@code work} fora da thread principal e depois {@code then} na thread principal. */
  void runAsync(Runnable work, Runnable then) {
    Bukkit.getScheduler().runTaskAsynchronously(this, () -> {
      try {
        work.run();
      } catch (RuntimeException e) {
        getLogger().log(Level.WARNING, "Erro numa tarefa do UskLogin", e);
      } finally {
        if (then != null && isEnabled()) Bukkit.getScheduler().runTask(this, then);
      }
    });
  }

  static String ipOf(Player p) {
    return p.getAddress() == null ? "" : p.getAddress().getAddress().getHostAddress();
  }

  String raw(String key) {
    return getConfig().getString("messages." + key, key);
  }

  void send(Player p, String key, TagResolver... resolvers) {
    p.sendMessage(mm.deserialize(raw("prefix") + raw(key), resolvers));
  }

  Component plain(String key, TagResolver... resolvers) {
    return mm.deserialize(raw(key), resolvers);
  }

}
