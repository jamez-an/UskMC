package com.usk.duels;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;

/**
 * Tudo o que o duelo muda no jogador, guardado antes de mexer nele. Vai para disco antes de
 * qualquer alteração, para o servidor cair no meio do duelo sem ninguém perder itens nem ficar
 * com o kit.
 */
final class PlayerState {
  final UUID uuid;
  /** false no duelo com próprio inventário e no espectador: o inventário não é restaurado. */
  final boolean hasInventory;
  final String world;
  final double x;
  final double y;
  final double z;
  final float yaw;
  final float pitch;
  final ItemStack[] contents;
  final int level;
  final float exp;
  final double health;
  final double absorption;
  final int food;
  final float saturation;
  final float exhaustion;
  final List<PotionEffect> effects;
  final GameMode gameMode;
  final boolean allowFlight;
  final boolean flying;
  final int fireTicks;
  final int air;
  final int freezeTicks;

  private PlayerState(UUID uuid, boolean hasInventory, String world, double x, double y, double z, float yaw,
      float pitch, ItemStack[] contents, int level, float exp, double health, double absorption, int food,
      float saturation, float exhaustion, List<PotionEffect> effects, GameMode gameMode, boolean allowFlight,
      boolean flying, int fireTicks, int air, int freezeTicks) {
    this.uuid = uuid;
    this.hasInventory = hasInventory;
    this.world = world;
    this.x = x;
    this.y = y;
    this.z = z;
    this.yaw = yaw;
    this.pitch = pitch;
    this.contents = contents;
    this.level = level;
    this.exp = exp;
    this.health = health;
    this.absorption = absorption;
    this.food = food;
    this.saturation = saturation;
    this.exhaustion = exhaustion;
    this.effects = effects;
    this.gameMode = gameMode;
    this.allowFlight = allowFlight;
    this.flying = flying;
    this.fireTicks = fireTicks;
    this.air = air;
    this.freezeTicks = freezeTicks;
  }

  /** Chame com o inventário fechado (itens da mesa de craft e do cursor já devolvidos). */
  static PlayerState capture(Player p, boolean withInventory) {
    Location l = p.getLocation();
    ItemStack[] inv = null;
    if (withInventory) {
      ItemStack[] raw = p.getInventory().getContents();
      inv = new ItemStack[raw.length];
      for (int i = 0; i < raw.length; i++) inv[i] = raw[i] == null ? null : raw[i].clone();
    }
    return new PlayerState(p.getUniqueId(), withInventory, l.getWorld().getName(), l.getX(), l.getY(), l.getZ(),
        l.getYaw(), l.getPitch(), inv, p.getLevel(), p.getExp(), p.getHealth(), p.getAbsorptionAmount(),
        p.getFoodLevel(), p.getSaturation(), p.getExhaustion(), new ArrayList<>(p.getActivePotionEffects()),
        p.getGameMode(), p.getAllowFlight(), p.isFlying(), p.getFireTicks(), p.getRemainingAir(), p.getFreezeTicks());
  }

  Location location() {
    World w = Bukkit.getWorld(world);
    if (w == null) w = Bukkit.getWorlds().get(0);
    return w.getName().equals(world) ? new Location(w, x, y, z, yaw, pitch) : w.getSpawnLocation();
  }

  /**
   * Devolve o jogador ao estado salvo. O inventário aberto é fechado antes, para itens do kit que
   * estejam na mesa de craft ou no cursor não voltarem para o inventário verdadeiro depois.
   * Devolve false se o teleporte de volta foi recusado.
   */
  boolean apply(Player p, UskDuels plugin) {
    p.closeInventory();
    p.setItemOnCursor(null);
    if (hasInventory) {
      ItemStack[] copy = new ItemStack[contents.length];
      for (int i = 0; i < contents.length; i++) copy[i] = contents[i] == null ? null : contents[i].clone();
      p.getInventory().setContents(copy);
    }
    for (PotionEffect pe : p.getActivePotionEffects()) p.removePotionEffect(pe.getType());
    p.addPotionEffects(effects);
    p.setGameMode(gameMode);
    p.setAllowFlight(allowFlight);
    if (allowFlight) p.setFlying(flying);
    AttributeInstance max = p.getAttribute(Attribute.MAX_HEALTH);
    double cap = max == null ? 20.0 : max.getValue();
    p.setHealth(Math.max(0.5, Math.min(health, cap)));
    p.setAbsorptionAmount(Math.max(0.0, absorption));
    p.setFoodLevel(food);
    p.setSaturation(saturation);
    p.setExhaustion(exhaustion);
    p.setLevel(level);
    p.setExp(Math.max(0f, Math.min(exp, 0.9999f)));
    p.setRemainingAir(air);
    p.setFreezeTicks(freezeTicks);
    boolean ok = plugin.teleport(p, location());
    p.setFallDistance(0f);
    p.setFireTicks(fireTicks);
    return ok;
  }

  // ---------------------------------------------------------------- disco

  void write(File f) throws IOException {
    YamlConfiguration y = new YamlConfiguration();
    y.set("uuid", uuid.toString());
    y.set("has-inventory", hasInventory);
    y.set("world", world);
    y.set("x", x);
    y.set("y", this.y);
    y.set("z", z);
    y.set("yaw", yaw);
    y.set("pitch", pitch);
    if (hasInventory) {
      List<String> raw = new ArrayList<>();
      for (ItemStack it : contents) {
        raw.add(it == null || it.getType().isAir() ? "" : Base64.getEncoder().encodeToString(it.serializeAsBytes()));
      }
      y.set("inventory", raw);
    }
    y.set("level", level);
    y.set("exp", exp);
    y.set("health", health);
    y.set("absorption", absorption);
    y.set("food", food);
    y.set("saturation", saturation);
    y.set("exhaustion", exhaustion);
    y.set("effects", effects);
    y.set("gamemode", gameMode.name());
    y.set("allow-flight", allowFlight);
    y.set("flying", flying);
    y.set("fire-ticks", fireTicks);
    y.set("air", air);
    y.set("freeze-ticks", freezeTicks);
    f.getParentFile().mkdirs();
    File tmp = new File(f.getParentFile(), f.getName() + ".tmp");
    y.save(tmp);
    Files.move(tmp.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
  }

  static PlayerState read(File f) throws IOException {
    YamlConfiguration y = new YamlConfiguration();
    try {
      y.load(f);
    } catch (Exception ex) {
      throw new IOException(ex);
    }
    boolean hasInv = y.getBoolean("has-inventory");
    ItemStack[] inv = null;
    if (hasInv) {
      List<String> raw = y.getStringList("inventory");
      inv = new ItemStack[raw.size()];
      for (int i = 0; i < raw.size(); i++) {
        String b = raw.get(i);
        inv[i] = b == null || b.isEmpty() ? null : ItemStack.deserializeBytes(Base64.getDecoder().decode(b));
      }
    }
    List<PotionEffect> effects = new ArrayList<>();
    for (Object o : y.getList("effects", List.of())) if (o instanceof PotionEffect pe) effects.add(pe);
    GameMode gm;
    try {
      gm = GameMode.valueOf(y.getString("gamemode", "SURVIVAL"));
    } catch (IllegalArgumentException ex) {
      gm = GameMode.SURVIVAL;
    }
    return new PlayerState(UUID.fromString(y.getString("uuid")), hasInv, y.getString("world"),
        y.getDouble("x"), y.getDouble("y"), y.getDouble("z"), (float) y.getDouble("yaw"), (float) y.getDouble("pitch"),
        inv, y.getInt("level"), (float) y.getDouble("exp"), y.getDouble("health", 20), y.getDouble("absorption"),
        y.getInt("food", 20), (float) y.getDouble("saturation", 5), (float) y.getDouble("exhaustion"), effects, gm,
        y.getBoolean("allow-flight"), y.getBoolean("flying"), y.getInt("fire-ticks"), y.getInt("air", 300),
        y.getInt("freeze-ticks"));
  }
}
