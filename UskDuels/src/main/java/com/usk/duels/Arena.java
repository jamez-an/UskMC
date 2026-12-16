package com.usk.duels;

import org.bukkit.Location;

final class Arena {
  enum State { IDLE, CAPTURING, IN_USE, REGENERATING }

  final String name;
  Cuboid region;
  Location spawn1;
  Location spawn2;
  boolean enabled = true;
  /** Uma partida mexeu na arena e a regeneração ainda não terminou (sobrevive a reinício). */
  boolean dirty;
  State state = State.IDLE;
  ArenaSnapshot snapshot;

  Arena(String name, Cuboid region) {
    this.name = name;
    this.region = region;
  }

  boolean ready() {
    return enabled
        && state == State.IDLE
        && !dirty
        && spawn1 != null && spawn1.getWorld() != null
        && spawn2 != null && spawn2.getWorld() != null
        && snapshot != null && snapshot.parsed != null
        && region.bukkitWorld() != null;
  }

  /** A arena está em partida ou sendo regenerada: ninguém de fora entra. */
  boolean locked() {
    return state == State.IN_USE || state == State.REGENERATING;
  }

  String problem() {
    if (!enabled) return "desativada";
    if (region.bukkitWorld() == null) return "mundo não carregado";
    if (spawn1 == null) return "falta o spawn 1";
    if (spawn2 == null) return "falta o spawn 2";
    if (snapshot == null) return "sem snapshot";
    if (dirty && state == State.IDLE) return "precisa regenerar";
    return switch (state) {
      case IDLE -> "pronta";
      case CAPTURING -> "salvando snapshot";
      case IN_USE -> "em partida";
      case REGENERATING -> "regenerando";
    };
  }
}
