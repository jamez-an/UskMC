package com.usk.duels;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.scheduler.BukkitTask;

final class Match {
  enum Stage { COUNTDOWN, FIGHTING, ENDING }

  final int id;
  final Arena arena;
  /** null = próprio inventário. */
  final KitManager.Kit kit;
  final UUID a;
  final UUID b;
  final String nameA;
  final String nameB;
  final String ipA;
  final String ipB;
  final boolean queued;
  Stage stage = Stage.COUNTDOWN;
  final Set<UUID> spectators = new HashSet<>();
  /** Entidades que já estavam na arena quando a partida começou (não são apagadas). */
  final Set<UUID> keepEntities = new HashSet<>();
  final List<BukkitTask> tasks = new ArrayList<>();

  Match(int id, Arena arena, KitManager.Kit kit, UUID a, String nameA, String ipA, UUID b, String nameB, String ipB,
      boolean queued) {
    this.id = id;
    this.arena = arena;
    this.kit = kit;
    this.a = a;
    this.b = b;
    this.nameA = nameA;
    this.nameB = nameB;
    this.ipA = ipA;
    this.ipB = ipB;
    this.queued = queued;
  }

  boolean has(UUID u) {
    return a.equals(u) || b.equals(u);
  }

  UUID opponent(UUID u) {
    return a.equals(u) ? b : a;
  }

  String name(UUID u) {
    return a.equals(u) ? nameA : nameB;
  }

  boolean build() {
    return kit != null && kit.build;
  }
}
