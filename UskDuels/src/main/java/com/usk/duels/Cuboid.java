package com.usk.duels;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.util.BoundingBox;

/** Região retangular de blocos, com os dois cantos incluídos. */
record Cuboid(String world, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {

  static Cuboid of(Location a, Location b) {
    return new Cuboid(
        a.getWorld().getName(),
        Math.min(a.getBlockX(), b.getBlockX()),
        Math.min(a.getBlockY(), b.getBlockY()),
        Math.min(a.getBlockZ(), b.getBlockZ()),
        Math.max(a.getBlockX(), b.getBlockX()),
        Math.max(a.getBlockY(), b.getBlockY()),
        Math.max(a.getBlockZ(), b.getBlockZ()));
  }

  int sizeX() {
    return maxX - minX + 1;
  }

  int sizeY() {
    return maxY - minY + 1;
  }

  int sizeZ() {
    return maxZ - minZ + 1;
  }

  long volume() {
    return (long) sizeX() * sizeY() * sizeZ();
  }

  boolean contains(String w, double x, double y, double z, int margin) {
    return world.equals(w)
        && x >= minX - margin && x < maxX + 1 + margin
        && y >= minY - margin && y < maxY + 1 + margin
        && z >= minZ - margin && z < maxZ + 1 + margin;
  }

  boolean contains(Location l) {
    return l != null && l.getWorld() != null && contains(l.getWorld().getName(), l.getX(), l.getY(), l.getZ(), 0);
  }

  boolean contains(Location l, int margin) {
    return l != null && l.getWorld() != null && contains(l.getWorld().getName(), l.getX(), l.getY(), l.getZ(), margin);
  }

  boolean contains(Block b) {
    return b != null && contains(b.getWorld().getName(), b.getX(), b.getY(), b.getZ(), 0);
  }

  World bukkitWorld() {
    return Bukkit.getWorld(world);
  }

  BoundingBox box() {
    return new BoundingBox(minX, minY, minZ, maxX + 1, maxY + 1, maxZ + 1);
  }

  Location center() {
    World w = bukkitWorld();
    return w == null ? null : new Location(w, (minX + maxX + 1) / 2.0, (minY + maxY + 1) / 2.0, (minZ + maxZ + 1) / 2.0);
  }
}
