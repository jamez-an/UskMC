package com.usk.duels;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChunkSnapshot;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

/**
 * Volta a arena para o snapshot: compara bloco a bloco fora da thread principal e só reescreve o
 * que mudou, em lotes por tick. Faz duas passadas (a segunda pega o que mudou durante a primeira,
 * como líquido escorrendo), depois restaura block entities e remove as entidades que a partida
 * deixou (itens, flechas, TNT, blocos caindo...).
 */
final class Regenerator {
  private final UskDuels plugin;
  private final Arena arena;
  private final ArenaSnapshot snap;
  private final Set<UUID> keep;
  private final Runnable done;

  private Regenerator(UskDuels plugin, Arena arena, Set<UUID> keep, Runnable done) {
    this.plugin = plugin;
    this.arena = arena;
    this.snap = arena.snapshot;
    this.keep = keep;
    this.done = done;
  }

  static void run(UskDuels plugin, Arena arena, Set<UUID> keepEntities, Runnable done) {
    new Regenerator(plugin, arena, keepEntities, done).pass(0);
  }

  private void pass(int n) {
    World w = snap.region.bukkitWorld();
    if (w == null || snap.parsed == null) {
      plugin.getLogger().warning("Arena " + arena.name + ": mundo ausente, regeneração adiada.");
      done.run();
      return;
    }
    Map<Long, ChunkSnapshot> chunks = new HashMap<>();
    for (int cx = snap.region.minX() >> 4; cx <= snap.region.maxX() >> 4; cx++) {
      for (int cz = snap.region.minZ() >> 4; cz <= snap.region.maxZ() >> 4; cz++) {
        chunks.put(ArenaSnapshot.key(cx, cz), w.getChunkAt(cx, cz).getChunkSnapshot(false, false, false));
      }
    }
    Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
      List<Integer> changed = snap.diff(chunks);
      Bukkit.getScheduler().runTask(plugin, () -> apply(w, changed, n));
    });
  }

  private void apply(World w, List<Integer> changed, int n) {
    int perTick = Math.max(100, plugin.getConfig().getInt("settings.regen-blocks-per-tick", 4000));
    new BukkitRunnable() {
      int i = 0;

      @Override
      public void run() {
        int end = Math.min(changed.size(), i + perTick);
        for (; i < end; i++) {
          int idx = changed.get(i);
          w.getBlockAt(snap.xOf(idx), snap.yOf(idx), snap.zOf(idx)).setBlockData(snap.parsed[snap.data[idx]], false);
        }
        if (i >= changed.size()) {
          cancel();
          if (n == 0 && !changed.isEmpty()) pass(1);
          else finish(w);
        }
      }
    }.runTaskTimer(plugin, 1L, 1L);
  }

  private void finish(World w) {
    try {
      if (snap.tileStates != null) {
        for (BlockState st : snap.tileStates.values()) st.update(true, false);
      }
      for (Map.Entry<Integer, byte[][]> e : snap.containers.entrySet()) {
        if (snap.tileStates != null && snap.tileStates.containsKey(e.getKey())) continue;
        int idx = e.getKey();
        Block b = w.getBlockAt(snap.xOf(idx), snap.yOf(idx), snap.zOf(idx));
        if (b.getState() instanceof Container c) {
          Inventory inv = c.getInventory();
          ItemStack[] items = ArenaSnapshot.deserialize(e.getValue());
          inv.setContents(Arrays.copyOf(items, inv.getSize()));
        }
      }
      cleanupEntities(w);
    } catch (Exception ex) {
      plugin.getLogger().severe("Arena " + arena.name + ": erro no fim da regeneração: " + ex);
    }
    done.run();
  }

  private void cleanupEntities(World w) {
    for (Entity e : w.getNearbyEntities(snap.region.box().expand(1.0))) {
      if (e instanceof Player) continue;
      // Pet, mob com nome ou preso na guia é de alguém: nunca é apagado (ele volta para o dono sozinho).
      if (e instanceof Tameable t && t.isTamed()) continue;
      if (e.customName() != null && !(e instanceof Item)) continue;
      if (e instanceof LivingEntity le && le.isLeashed()) continue;
      UUID id = e.getUniqueId();
      if (keep.contains(id) || snap.baselineEntities.contains(id)) continue;
      e.remove();
    }
  }
}
