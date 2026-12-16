package com.usk.duels;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

/** Guarda as arenas (arenas.yml + snapshots), a varinha de seleção e o ciclo de regeneração. */
final class ArenaManager implements Listener {
  private final UskDuels plugin;
  private final File file;
  private final File snapDir;
  private final Map<String, Arena> arenas = new LinkedHashMap<>();
  private final Map<UUID, Location[]> selections = new HashMap<>();
  private final NamespacedKey wandKey;

  ArenaManager(UskDuels plugin) {
    this.plugin = plugin;
    this.file = new File(plugin.getDataFolder(), "arenas.yml");
    this.snapDir = new File(plugin.getDataFolder(), "arenas");
    this.wandKey = new NamespacedKey(plugin, "wand");
  }

  // ---------------------------------------------------------------- consulta

  Collection<Arena> all() {
    return Collections.unmodifiableCollection(arenas.values());
  }

  Arena get(String name) {
    return name == null ? null : arenas.get(name.toLowerCase(Locale.ROOT));
  }

  /** Arena que contém esse ponto (as arenas não podem se sobrepor). */
  Arena at(Location l) {
    if (l == null) return null;
    for (Arena a : arenas.values()) if (a.region.contains(l)) return a;
    return null;
  }

  Arena at(Block b) {
    if (b == null) return null;
    for (Arena a : arenas.values()) if (a.region.contains(b)) return a;
    return null;
  }

  Arena pickReady() {
    List<Arena> ready = new ArrayList<>();
    for (Arena a : arenas.values()) if (a.ready()) ready.add(a);
    if (ready.isEmpty()) return null;
    return ready.get((int) (Math.random() * ready.size()));
  }

  boolean anyUsable() {
    for (Arena a : arenas.values()) {
      if (a.enabled && a.spawn1 != null && a.spawn2 != null && a.snapshot != null) return true;
    }
    return false;
  }

  // ---------------------------------------------------------------- arquivo

  void load() {
    arenas.clear();
    YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
    ConfigurationSection root = y.getConfigurationSection("arenas");
    if (root == null) return;
    for (String key : root.getKeys(false)) {
      ConfigurationSection s = root.getConfigurationSection(key);
      if (s == null) continue;
      try {
        Cuboid region = new Cuboid(s.getString("world"),
            s.getInt("min.x"), s.getInt("min.y"), s.getInt("min.z"),
            s.getInt("max.x"), s.getInt("max.y"), s.getInt("max.z"));
        Arena a = new Arena(s.getString("name", key), region);
        a.enabled = s.getBoolean("enabled", true);
        a.dirty = s.getBoolean("dirty", false);
        a.spawn1 = readLoc(s.getConfigurationSection("spawn1"));
        a.spawn2 = readLoc(s.getConfigurationSection("spawn2"));
        File snapFile = snapFile(a.name);
        if (snapFile.exists()) {
          try {
            ArenaSnapshot snap = ArenaSnapshot.load(snapFile);
            if (!snap.region.equals(region)) throw new IOException("região do snapshot não bate com a arena");
            snap.parse();
            a.snapshot = snap;
          } catch (IOException ex) {
            plugin.getLogger().severe("Arena " + a.name + ": snapshot inválido (" + ex.getMessage()
                + "). Use /duels arena snapshot " + a.name + " depois de conferir a arena.");
          }
        }
        arenas.put(a.name.toLowerCase(Locale.ROOT), a);
      } catch (Exception ex) {
        plugin.getLogger().severe("Arena " + key + " ignorada: " + ex);
      }
    }
  }

  void save() {
    YamlConfiguration y = new YamlConfiguration();
    for (Arena a : arenas.values()) {
      String p = "arenas." + a.name.toLowerCase(Locale.ROOT) + ".";
      y.set(p + "name", a.name);
      y.set(p + "world", a.region.world());
      y.set(p + "min.x", a.region.minX());
      y.set(p + "min.y", a.region.minY());
      y.set(p + "min.z", a.region.minZ());
      y.set(p + "max.x", a.region.maxX());
      y.set(p + "max.y", a.region.maxY());
      y.set(p + "max.z", a.region.maxZ());
      y.set(p + "enabled", a.enabled);
      y.set(p + "dirty", a.dirty);
      writeLoc(y, p + "spawn1", a.spawn1);
      writeLoc(y, p + "spawn2", a.spawn2);
    }
    try {
      y.save(file);
    } catch (IOException ex) {
      plugin.getLogger().severe("Não consegui salvar arenas.yml: " + ex);
    }
  }

  private File snapFile(String name) {
    return new File(snapDir, name.toLowerCase(Locale.ROOT) + ".snap");
  }

  private static Location readLoc(ConfigurationSection s) {
    if (s == null) return null;
    World w = Bukkit.getWorld(s.getString("world", ""));
    if (w == null) return null;
    return new Location(w, s.getDouble("x"), s.getDouble("y"), s.getDouble("z"),
        (float) s.getDouble("yaw"), (float) s.getDouble("pitch"));
  }

  private static void writeLoc(YamlConfiguration y, String path, Location l) {
    if (l == null || l.getWorld() == null) return;
    y.set(path + ".world", l.getWorld().getName());
    y.set(path + ".x", l.getX());
    y.set(path + ".y", l.getY());
    y.set(path + ".z", l.getZ());
    y.set(path + ".yaw", l.getYaw());
    y.set(path + ".pitch", l.getPitch());
  }

  // ---------------------------------------------------------------- criação

  /** Erro em texto, ou null se deu certo (a captura do snapshot continua em segundo plano). */
  String create(String name, Player admin) {
    if (!name.matches("[A-Za-z0-9_-]{1,32}")) return "Nome inválido: use letras, números, _ ou - (até 32).";
    if (get(name) != null) return "Já existe uma arena chamada " + name + ".";
    Location[] sel = selections.get(admin.getUniqueId());
    if (sel == null || sel[0] == null || sel[1] == null) return "Marque os dois cantos com a varinha (/duels wand).";
    if (!sel[0].getWorld().equals(sel[1].getWorld())) return "Os dois cantos precisam estar no mesmo mundo.";
    Cuboid region = Cuboid.of(sel[0], sel[1]);
    long max = plugin.getConfig().getLong("settings.max-arena-volume", 250000);
    if (region.volume() > max) return "Arena grande demais: " + region.volume() + " blocos (máximo " + max + ").";
    for (Arena other : arenas.values()) {
      if (overlaps(other.region, region)) return "Essa região encosta na arena " + other.name + ".";
    }
    Arena a = new Arena(name, region);
    arenas.put(name.toLowerCase(Locale.ROOT), a);
    save();
    recapture(a, admin);
    return null;
  }

  private static boolean overlaps(Cuboid a, Cuboid b) {
    return a.world().equals(b.world())
        && a.minX() <= b.maxX() && b.minX() <= a.maxX()
        && a.minY() <= b.maxY() && b.minY() <= a.maxY()
        && a.minZ() <= b.maxZ() && b.minZ() <= a.maxZ();
  }

  /** Tira um snapshot novo do estado atual (só com a arena parada). */
  void recapture(Arena a, Player admin) {
    a.state = Arena.State.CAPTURING;
    if (admin != null) admin.sendMessage(Component.text("Salvando o snapshot da arena " + a.name + "...", NamedTextColor.GRAY));
    ArenaSnapshot.capture(plugin, a.region, snapFile(a.name), snap -> {
      a.snapshot = snap;
      a.dirty = false;
      a.state = Arena.State.IDLE;
      save();
      if (admin != null && admin.isOnline()) {
        admin.sendMessage(Component.text("Snapshot da arena " + a.name + " salvo (" + snap.palette.length
            + " tipos de bloco). Situação: " + a.problem() + ".", NamedTextColor.GREEN));
      }
    }, err -> {
      a.state = Arena.State.IDLE;
      if (admin != null && admin.isOnline()) admin.sendMessage(Component.text("Falha no snapshot: " + err, NamedTextColor.RED));
    });
  }

  boolean delete(Arena a) {
    if (a.state != Arena.State.IDLE) return false;
    arenas.remove(a.name.toLowerCase(Locale.ROOT));
    snapFile(a.name).delete();
    save();
    return true;
  }

  // ---------------------------------------------------------------- uso e regeneração

  void addTickets(Arena a) {
    World w = a.region.bukkitWorld();
    if (w == null) return;
    for (int cx = a.region.minX() >> 4; cx <= a.region.maxX() >> 4; cx++) {
      for (int cz = a.region.minZ() >> 4; cz <= a.region.maxZ() >> 4; cz++) w.addPluginChunkTicket(cx, cz, plugin);
    }
  }

  void removeTickets(Arena a) {
    World w = a.region.bukkitWorld();
    if (w == null) return;
    for (int cx = a.region.minX() >> 4; cx <= a.region.maxX() >> 4; cx++) {
      for (int cz = a.region.minZ() >> 4; cz <= a.region.maxZ() >> 4; cz++) w.removePluginChunkTicket(cx, cz, plugin);
    }
  }

  /** Regenera e devolve a arena para a fila de prontas. {@code after} roda no fim (pode ser null). */
  void regenerate(Arena a, Set<UUID> keepEntities, Runnable after) {
    if (a.snapshot == null || a.snapshot.parsed == null) {
      a.state = Arena.State.IDLE;
      if (after != null) after.run();
      return;
    }
    a.state = Arena.State.REGENERATING;
    a.dirty = true;
    save();
    addTickets(a);
    Regenerator.run(plugin, a, keepEntities == null ? new HashSet<>() : keepEntities, () -> {
      removeTickets(a);
      a.dirty = false;
      a.state = Arena.State.IDLE;
      save();
      if (after != null) after.run();
    });
  }

  /** Na inicialização: arenas que ficaram sujas (servidor caiu no meio de uma partida). */
  void regenDirtyOnStartup() {
    for (Arena a : arenas.values()) {
      if (a.dirty && a.snapshot != null && a.region.bukkitWorld() != null) {
        plugin.getLogger().info("Arena " + a.name + " ficou suja no último desligamento; regenerando.");
        regenerate(a, null, null);
      }
    }
  }

  // ---------------------------------------------------------------- varinha

  ItemStack wand() {
    ItemStack it = new ItemStack(Material.BLAZE_ROD);
    ItemMeta meta = it.getItemMeta();
    meta.displayName(Component.text("Varinha de arena", NamedTextColor.GOLD));
    meta.lore(List.of(
        Component.text("Esquerdo: canto 1", NamedTextColor.GRAY),
        Component.text("Direito: canto 2", NamedTextColor.GRAY)));
    meta.getPersistentDataContainer().set(wandKey, PersistentDataType.BYTE, (byte) 1);
    it.setItemMeta(meta);
    return it;
  }

  private boolean isWand(ItemStack it) {
    if (it == null || !it.hasItemMeta()) return false;
    return it.getItemMeta().getPersistentDataContainer().has(wandKey, PersistentDataType.BYTE);
  }

  @EventHandler(priority = EventPriority.LOW)
  public void onWand(PlayerInteractEvent e) {
    if (e.getHand() != EquipmentSlot.HAND || e.getClickedBlock() == null) return;
    if (!isWand(e.getItem())) return;
    Player p = e.getPlayer();
    if (!p.hasPermission("uskduels.admin")) return;
    int corner;
    if (e.getAction() == Action.LEFT_CLICK_BLOCK) corner = 0;
    else if (e.getAction() == Action.RIGHT_CLICK_BLOCK) corner = 1;
    else return;
    e.setCancelled(true);
    Location l = e.getClickedBlock().getLocation();
    Location[] sel = selections.computeIfAbsent(p.getUniqueId(), k -> new Location[2]);
    sel[corner] = l;
    String extra = "";
    if (sel[0] != null && sel[1] != null && sel[0].getWorld().equals(sel[1].getWorld())) {
      extra = " (" + Cuboid.of(sel[0], sel[1]).volume() + " blocos)";
    }
    p.sendMessage(Component.text("Canto " + (corner + 1) + ": " + l.getBlockX() + ", " + l.getBlockY() + ", "
        + l.getBlockZ() + extra, NamedTextColor.YELLOW));
  }

  @EventHandler
  public void onQuit(PlayerQuitEvent e) {
    selections.remove(e.getPlayer().getUniqueId());
  }
}
