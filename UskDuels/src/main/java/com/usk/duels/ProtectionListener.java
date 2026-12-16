package com.usk.duels;

import java.util.Set;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Allay;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.Hanging;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFadeEvent;
import org.bukkit.event.block.BlockFormEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockGrowEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockSpreadEvent;
import org.bukkit.event.block.LeavesDecayEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerHarvestBlockEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerTakeLecternBookEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.entity.minecart.StorageMinecart;
import org.bukkit.entity.AbstractVillager;
import org.bukkit.persistence.PersistentDataType;

/**
 * Protege as arenas o tempo todo. Como a arena volta ao original depois de cada partida, qualquer
 * jeito de tirar item de dentro dela (baú, jukebox, estante, hopper, quebra de bloco...) viraria
 * fonte infinita; por isso só quem duela com kit mexe em blocos, e só na própria arena em partida.
 * Admins com uskduels.bypass, fora de duelo, podem editar a arena.
 */
final class ProtectionListener implements Listener {
  private static final Set<String> BLOCKED_SPAWNS = Set.of("NATURAL", "PATROL", "RAID", "REINFORCEMENTS",
      "VILLAGE_DEFENSE", "VILLAGE_INVASION", "JOCKEY", "MOUNT", "TRAP", "SPAWNER", "TRIAL_SPAWNER", "CHUNK_GEN",
      "ENDER_PEARL", "SILVERFISH_BLOCK", "LIGHTNING", "DUPLICATION", "FROZEN", "METAMORPHOSIS", "PIGLIN_ZOMBIFIED",
      "DROWNED", "INFECTION", "CURED", "SHEARED", "EGG");

  private final MatchManager mm;
  private final ArenaManager arenas;
  private final NamespacedKey fallingKey;

  ProtectionListener(UskDuels plugin, MatchManager mm, ArenaManager arenas) {
    this.mm = mm;
    this.arenas = arenas;
    this.fallingKey = new NamespacedKey(plugin, "falling-from-arena");
  }

  private boolean admin(Player p) {
    return p.hasPermission("uskduels.bypass") && !mm.isInvolved(p.getUniqueId());
  }

  /** Quem duela com kit, na própria arena e com a partida rolando. */
  private boolean kitFighterIn(Player p, Arena a) {
    Match m = mm.matchOf(p.getUniqueId());
    return m != null && m.arena == a && m.kit != null && m.stage == Match.Stage.FIGHTING;
  }

  // ---------------------------------------------------------------- jogadores

  @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
  public void onBreak(BlockBreakEvent e) {
    Arena a = arenas.at(e.getBlock());
    if (a != null && !admin(e.getPlayer()) && mm.matchOf(e.getPlayer().getUniqueId()) == null) e.setCancelled(true);
  }

  @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
  public void onPlace(BlockPlaceEvent e) {
    Arena a = arenas.at(e.getBlockPlaced());
    if (a != null && !admin(e.getPlayer()) && mm.matchOf(e.getPlayer().getUniqueId()) == null) e.setCancelled(true);
  }

  @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
  public void onBucketEmpty(PlayerBucketEmptyEvent e) {
    Arena a = arenas.at(e.getBlock());
    if (a != null && !admin(e.getPlayer()) && mm.matchOf(e.getPlayer().getUniqueId()) == null) e.setCancelled(true);
  }

  @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
  public void onBucketFill(PlayerBucketFillEvent e) {
    Arena a = arenas.at(e.getBlock());
    if (a != null && !admin(e.getPlayer()) && mm.matchOf(e.getPlayer().getUniqueId()) == null) e.setCancelled(true);
  }

  @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
  public void onEntityPlace(org.bukkit.event.entity.EntityPlaceEvent e) {
    Arena a = arenas.at(e.getBlock());
    Player p = e.getPlayer();
    if (a != null && (p == null || (!admin(p) && mm.matchOf(p.getUniqueId()) == null))) e.setCancelled(true);
  }

  /**
   * Clique em bloco dentro da arena: quem está fora da partida não mexe em nada; quem duela com o
   * próprio inventário usa os itens (comida, pérola, arco), mas não interage com o bloco (nada de
   * tirar disco de jukebox, livro de estante, lava de caldeirão...).
   */
  @EventHandler(priority = EventPriority.LOW)
  public void onInteract(PlayerInteractEvent e) {
    Block b = e.getClickedBlock();
    if (b == null) return;
    Arena a = arenas.at(b);
    if (a == null) return;
    Player p = e.getPlayer();
    if (admin(p)) return;
    if (kitFighterIn(p, a)) return;
    Match m = mm.matchOf(p.getUniqueId());
    if (m != null && m.arena == a && m.stage == Match.Stage.FIGHTING && e.getAction() != org.bukkit.event.block.Action.PHYSICAL) {
      e.setUseInteractedBlock(Event.Result.DENY);
      return;
    }
    e.setCancelled(true);
  }

  @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
  public void onInteractEntity(PlayerInteractEntityEvent e) {
    Entity en = e.getRightClicked();
    Arena a = arenas.at(en.getLocation());
    if (a == null || admin(e.getPlayer())) return;
    boolean storesItems = en instanceof Hanging || en instanceof ArmorStand || en instanceof InventoryHolder
        || en instanceof StorageMinecart || en instanceof AbstractVillager || en instanceof Allay;
    if (storesItems || !kitFighterIn(e.getPlayer(), a)) e.setCancelled(true);
  }

  @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
  public void onArmorStand(PlayerArmorStandManipulateEvent e) {
    if (arenas.at(e.getRightClicked().getLocation()) != null && !admin(e.getPlayer())) e.setCancelled(true);
  }

  @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
  public void onHarvest(PlayerHarvestBlockEvent e) {
    if (arenas.at(e.getHarvestedBlock()) != null && !admin(e.getPlayer())) e.setCancelled(true);
  }

  @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
  public void onLectern(PlayerTakeLecternBookEvent e) {
    if (arenas.at(e.getLectern().getLocation()) != null && !admin(e.getPlayer())) e.setCancelled(true);
  }

  /** Container dentro de arena (bloco ou entidade) só abre para admin fora de duelo. */
  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onOpen(InventoryOpenEvent e) {
    Location l = e.getInventory().getLocation();
    if (l == null || arenas.at(l) == null) return;
    if (e.getPlayer() instanceof Player p && admin(p)) return;
    e.setCancelled(true);
  }

  /** Hopper (ou carrinho-hopper) puxando ou empurrando item de container de arena. */
  @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
  public void onHopper(InventoryMoveItemEvent e) {
    if (inArena(e.getSource().getLocation()) || inArena(e.getDestination().getLocation())) e.setCancelled(true);
  }

  @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
  public void onHopperPickup(InventoryPickupItemEvent e) {
    if (inArena(e.getInventory().getLocation()) || inArena(e.getItem().getLocation())) e.setCancelled(true);
  }

  private boolean inArena(Location l) {
    return l != null && arenas.at(l) != null;
  }

  /** Dentro da arena só pega item do chão quem duela com kit (o kit é apagado no fim). */
  @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
  public void onPickup(EntityPickupItemEvent e) {
    Arena a = arenas.at(e.getItem().getLocation());
    if (e.getEntity() instanceof Player p) {
      if (mm.isKitItem(e.getItem().getItemStack()) && mm.matchOf(p.getUniqueId()) == null) {
        e.setCancelled(true);
        e.getItem().remove();
        return;
      }
      if (a != null && !admin(p) && !kitFighterIn(p, a)) e.setCancelled(true);
    } else if (a != null) {
      e.setCancelled(true);
    }
  }

  @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
  public void onHangingBreak(HangingBreakEvent e) {
    if (arenas.at(e.getEntity().getLocation()) == null) return;
    if (e instanceof HangingBreakByEntityEvent hb && hb.getRemover() instanceof Player p && admin(p)) return;
    e.setCancelled(true);
  }

  @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
  public void onHangingPlace(HangingPlaceEvent e) {
    if (arenas.at(e.getEntity().getLocation()) == null) return;
    if (e.getPlayer() != null && admin(e.getPlayer())) return;
    e.setCancelled(true);
  }

  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onDecorationDamage(EntityDamageByEntityEvent e) {
    Entity v = e.getEntity();
    if (!(v instanceof Hanging || v instanceof ArmorStand) || arenas.at(v.getLocation()) == null) return;
    Player attacker = MatchListener.attackerOf(e.getDamager());
    if (attacker != null && admin(attacker)) return;
    e.setCancelled(true);
  }

  // ---------------------------------------------------------------- mundo

  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onEntityExplode(EntityExplodeEvent e) {
    Arena src = arenas.at(e.getLocation());
    filterExplosion(src, e.blockList());
    if (src != null) e.setYield(0f);
  }

  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onBlockExplode(BlockExplodeEvent e) {
    Arena src = arenas.at(e.getBlock());
    filterExplosion(src, e.blockList());
    if (src != null) e.setYield(0f);
  }

  /**
   * Explosão de dentro de uma arena só quebra blocos dela, e só em partida; explosão de fora não
   * quebra nada de arena. Containers de arena nunca quebram (o conteúdo cairia no chão).
   */
  private void filterExplosion(Arena src, java.util.List<Block> blocks) {
    blocks.removeIf(b -> {
      Arena a = arenas.at(b);
      if (a == null) return src != null;
      if (a != src || a.state != Arena.State.IN_USE) return true;
      return b.getState() instanceof InventoryHolder;
    });
  }

  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onFlow(BlockFromToEvent e) {
    Arena from = arenas.at(e.getBlock());
    Arena to = arenas.at(e.getToBlock());
    if (from != to || (to != null && to.state != Arena.State.IN_USE)) e.setCancelled(true);
  }

  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onSpread(BlockSpreadEvent e) {
    Arena src = arenas.at(e.getSource());
    Arena dst = arenas.at(e.getBlock());
    if (src != dst || (dst != null && dst.state != Arena.State.IN_USE)) e.setCancelled(true);
  }

  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onIgnite(BlockIgniteEvent e) {
    Arena dst = arenas.at(e.getBlock());
    Arena src = dst;
    if (e.getIgnitingBlock() != null) src = arenas.at(e.getIgnitingBlock());
    else if (e.getIgnitingEntity() != null) src = arenas.at(e.getIgnitingEntity().getLocation());
    if (src != dst) {
      e.setCancelled(true);
      return;
    }
    if (dst != null && dst.state != Arena.State.IN_USE && (e.getPlayer() == null || !admin(e.getPlayer()))) {
      e.setCancelled(true);
    }
  }

  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onBurn(BlockBurnEvent e) {
    Arena dst = arenas.at(e.getBlock());
    Arena src = e.getIgnitingBlock() == null ? dst : arenas.at(e.getIgnitingBlock());
    if (src != dst || (dst != null && dst.state != Arena.State.IN_USE)) e.setCancelled(true);
  }

  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onPistonExtend(BlockPistonExtendEvent e) {
    if (pistonCrosses(e.getBlock(), e.getBlocks(), e.getDirection())) e.setCancelled(true);
  }

  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onPistonRetract(BlockPistonRetractEvent e) {
    if (pistonCrosses(e.getBlock(), e.getBlocks(), e.getDirection())) e.setCancelled(true);
  }

  /** Pistão não empurra nem puxa bloco atravessando a borda de uma arena. */
  private boolean pistonCrosses(Block piston, java.util.List<Block> moved, BlockFace dir) {
    Arena pa = arenas.at(piston);
    if (pa != null && pa.state == Arena.State.REGENERATING) return true;
    if (arenas.at(piston.getRelative(dir)) != pa) return true;
    for (Block b : moved) {
      if (arenas.at(b) != pa || arenas.at(b.getRelative(dir)) != pa || arenas.at(b.getRelative(dir.getOppositeFace())) != pa) {
        return true;
      }
    }
    return false;
  }

  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onDecay(LeavesDecayEvent e) {
    if (arenas.at(e.getBlock()) != null) e.setCancelled(true);
  }

  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onFade(BlockFadeEvent e) {
    Arena a = arenas.at(e.getBlock());
    if (a != null && a.state != Arena.State.IN_USE) e.setCancelled(true);
  }

  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onForm(BlockFormEvent e) {
    Arena a = arenas.at(e.getBlock());
    if (a != null && a.state != Arena.State.IN_USE) e.setCancelled(true);
  }

  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onGrow(BlockGrowEvent e) {
    Arena a = arenas.at(e.getBlock());
    if (a != null && a.state != Arena.State.IN_USE) e.setCancelled(true);
  }

  /**
   * Bloco que cai (areia, cascalho...) só muda bloco dentro de arena em partida, e bloco que saiu
   * de uma arena não pousa fora dela. Mob mexendo em bloco de arena é sempre bloqueado.
   */
  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onEntityChangeBlock(EntityChangeBlockEvent e) {
    Arena a = arenas.at(e.getBlock());
    Entity en = e.getEntity();
    if (en instanceof FallingBlock fb) {
      boolean fromArena = fb.getPersistentDataContainer().has(fallingKey, PersistentDataType.BYTE);
      if (a == null) {
        if (fromArena) {
          e.setCancelled(true);
          fb.setDropItem(false);
          fb.remove();
        }
        return;
      }
      if (a.state != Arena.State.IN_USE) {
        e.setCancelled(true);
        fb.setDropItem(false);
        return;
      }
      fb.getPersistentDataContainer().set(fallingKey, PersistentDataType.BYTE, (byte) 1);
      fb.setDropItem(false);
      return;
    }
    if (a != null && !(en instanceof Player p && admin(p))) e.setCancelled(true);
  }

  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onSpawn(CreatureSpawnEvent e) {
    Arena a = arenas.at(e.getLocation());
    if (a == null) return;
    String reason = e.getSpawnReason().name();
    if (a.state != Arena.State.IN_USE) {
      if (!reason.equals("CUSTOM") && !reason.equals("COMMAND")) e.setCancelled(true);
    } else if (BLOCKED_SPAWNS.contains(reason)) {
      e.setCancelled(true);
    }
  }

  /** Pet seguindo o dono (ou qualquer mob) não entra em arena em uso. */
  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onEntityTeleport(org.bukkit.event.entity.EntityTeleportEvent e) {
    if (e.getEntity() instanceof Player || e.getTo() == null) return;
    Arena a = arenas.at(e.getTo());
    if (a != null && a.locked() && arenas.at(e.getFrom()) != a) e.setCancelled(true);
  }

  /** Mob que morre na arena não deixa drop nem XP. */
  @EventHandler(priority = EventPriority.HIGH)
  public void onEntityDeath(EntityDeathEvent e) {
    if (e.getEntity() instanceof Player) return;
    if (arenas.at(e.getEntity().getLocation()) == null) return;
    e.getDrops().clear();
    e.setDroppedExp(0);
  }
}
