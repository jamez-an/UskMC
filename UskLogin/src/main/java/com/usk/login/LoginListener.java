package com.usk.login;

import io.papermc.paper.event.player.AsyncChatEvent;
import java.sql.SQLException;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

/** Pré-login, entrada, saída e o "limbo": tudo que um jogador sem login não pode fazer. */
final class LoginListener implements Listener {
  private final UskLoginPlugin plugin;

  LoginListener(UskLoginPlugin plugin) {
    this.plugin = plugin;
  }

  // ------------------------------------------------------------ conexão

  /** Roda numa thread assíncrona antes do jogador entrar: dá para consultar o banco aqui. */
  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onPreLogin(AsyncPlayerPreLoginEvent e) {
    String name = e.getName();
    UUID id = e.getUniqueId();

    // Sem esta trava, alguém com o mesmo nick derrubaria quem está jogando ("logged in from another location").
    if (plugin.getConfig().getBoolean("protect-online-players", true)) {
      Player online = Bukkit.getPlayerExact(name);
      if (online != null && !plugin.needsAuth(online)) {
        e.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER, plugin.plain("already-online"));
        return;
      }
    }

    try {
      // No modo offline o UUID vem do nick exato: "Steve" e "steve" seriam contas diferentes.
      // Isso deixaria alguém se passar por outra pessoa trocando só uma maiúscula.
      Optional<AccountStore.Account> byName = plugin.store().findRegisteredByName(name);
      if (byName.isPresent() && !byName.get().name().equals(name) && !byName.get().uuid().equals(id)) {
        e.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
            plugin.plain("wrong-name-case", Placeholder.unparsed("name", byName.get().name())));
        return;
      }
      plugin.preload(id, plugin.store().find(id));
    } catch (SQLException ex) {
      plugin.getLogger().warning("Falha ao ler conta de " + name + ": " + ex.getMessage());
      e.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
          Component.text("Erro ao carregar sua conta. Tente de novo em instantes."));
    }
  }

  @EventHandler(priority = EventPriority.LOWEST)
  public void onJoin(PlayerJoinEvent e) {
    plugin.startAuth(e.getPlayer());
  }

  @EventHandler(priority = EventPriority.MONITOR)
  public void onQuit(PlayerQuitEvent e) {
    plugin.onQuit(e.getPlayer());
  }

  // ------------------------------------------------------------ limbo

  private void block(Player p, Cancellable e) {
    if (plugin.needsAuth(p)) e.setCancelled(true);
  }

  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onMove(PlayerMoveEvent e) {
    if (!plugin.needsAuth(e.getPlayer())) return;
    Location from = e.getFrom();
    Location to = e.getTo();
    if (from.getX() != to.getX() || from.getY() != to.getY() || from.getZ() != to.getZ()) {
      // Deixa virar a cabeça, mas não sair do lugar.
      Location back = from.clone();
      back.setYaw(to.getYaw());
      back.setPitch(to.getPitch());
      e.setTo(back);
    }
  }

  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onTeleport(PlayerTeleportEvent e) {
    // Bloqueia pérola do ender, portal etc. Teleporte de plugin/comando de admin passa.
    if (e.getCause() == PlayerTeleportEvent.TeleportCause.PLUGIN
        || e.getCause() == PlayerTeleportEvent.TeleportCause.COMMAND) return;
    block(e.getPlayer(), e);
  }

  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onCommand(PlayerCommandPreprocessEvent e) {
    if (!plugin.needsAuth(e.getPlayer())) return;
    String msg = e.getMessage();
    String first = msg.length() > 1 ? msg.substring(1).split(" ", 2)[0].toLowerCase(Locale.ROOT) : "";
    int colon = first.indexOf(':');
    if (colon >= 0) first = first.substring(colon + 1);
    if (UskLoginPlugin.AUTH_COMMANDS.contains(first)) return;
    e.setCancelled(true);
    plugin.send(e.getPlayer(), "must-login-first");
  }

  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onChat(AsyncChatEvent e) {
    if (!plugin.needsAuth(e.getPlayer())) return;
    e.setCancelled(true);
    Player p = e.getPlayer();
    Bukkit.getScheduler().runTask(plugin, () -> plugin.send(p, "must-login-first"));
  }

  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onBreak(BlockBreakEvent e) { block(e.getPlayer(), e); }

  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onPlace(BlockPlaceEvent e) { block(e.getPlayer(), e); }

  @EventHandler(priority = EventPriority.LOWEST)
  public void onInteract(PlayerInteractEvent e) {
    if (plugin.needsAuth(e.getPlayer())) e.setCancelled(true);
  }

  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onInteractEntity(PlayerInteractEntityEvent e) { block(e.getPlayer(), e); }

  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onDrop(PlayerDropItemEvent e) { block(e.getPlayer(), e); }

  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onPickup(EntityPickupItemEvent e) {
    if (e.getEntity() instanceof Player p) block(p, e);
  }

  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onConsume(PlayerItemConsumeEvent e) { block(e.getPlayer(), e); }

  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onSwap(PlayerSwapHandItemsEvent e) { block(e.getPlayer(), e); }

  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onInventoryClick(InventoryClickEvent e) {
    if (e.getWhoClicked() instanceof Player p) block(p, e);
  }

  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onInventoryOpen(InventoryOpenEvent e) {
    if (e.getPlayer() instanceof Player p) block(p, e);
  }

  /** Sem login: não toma dano (não morre enquanto digita a senha) e não bate em ninguém. */
  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onDamage(EntityDamageEvent e) {
    if (e.getEntity() instanceof Player p) block(p, e);
    if (e instanceof EntityDamageByEntityEvent byEntity && byEntity.getDamager() instanceof Player attacker) {
      block(attacker, e);
    }
  }

  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onTarget(EntityTargetLivingEntityEvent e) {
    if (e.getTarget() instanceof Player p) block(p, e);
  }

  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onHunger(FoodLevelChangeEvent e) {
    if (e.getEntity() instanceof Player p) block(p, e);
  }
}
