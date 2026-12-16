package com.usk.duels;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;

/** Kits salvos em kits.yml. Os itens são guardados no formato binário do Paper (base64). */
final class KitManager {
  static final class Kit {
    final String name;
    Material icon;
    ItemStack[] contents;
    List<PotionEffect> effects;
    boolean build;

    Kit(String name, Material icon, ItemStack[] contents, List<PotionEffect> effects, boolean build) {
      this.name = name;
      this.icon = icon;
      this.contents = contents;
      this.effects = effects;
      this.build = build;
    }

    ItemStack[] copyContents() {
      ItemStack[] out = new ItemStack[contents.length];
      for (int i = 0; i < contents.length; i++) out[i] = contents[i] == null ? null : contents[i].clone();
      return out;
    }
  }

  private final UskDuels plugin;
  private final File file;
  private final Map<String, Kit> kits = new LinkedHashMap<>();

  KitManager(UskDuels plugin) {
    this.plugin = plugin;
    this.file = new File(plugin.getDataFolder(), "kits.yml");
  }

  Collection<Kit> all() {
    return Collections.unmodifiableCollection(kits.values());
  }

  Kit get(String name) {
    return name == null ? null : kits.get(name.toLowerCase(Locale.ROOT));
  }

  void load() {
    kits.clear();
    YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
    ConfigurationSection root = y.getConfigurationSection("kits");
    if (root == null) return;
    for (String key : root.getKeys(false)) {
      ConfigurationSection s = root.getConfigurationSection(key);
      if (s == null) continue;
      try {
        List<String> raw = s.getStringList("items");
        ItemStack[] items = new ItemStack[raw.size()];
        for (int i = 0; i < raw.size(); i++) {
          String b = raw.get(i);
          items[i] = (b == null || b.isEmpty()) ? null : ItemStack.deserializeBytes(Base64.getDecoder().decode(b));
        }
        List<PotionEffect> effects = new ArrayList<>();
        for (Object o : s.getList("effects", List.of())) if (o instanceof PotionEffect pe) effects.add(pe);
        Material icon = Material.matchMaterial(s.getString("icon", "IRON_SWORD"));
        kits.put(key.toLowerCase(Locale.ROOT), new Kit(s.getString("name", key),
            icon == null || !icon.isItem() ? Material.IRON_SWORD : icon, items, effects, s.getBoolean("build", true)));
      } catch (Exception ex) {
        plugin.getLogger().severe("Kit " + key + " ignorado: " + ex);
      }
    }
  }

  void save() {
    YamlConfiguration y = new YamlConfiguration();
    for (Kit k : kits.values()) {
      String p = "kits." + k.name.toLowerCase(Locale.ROOT) + ".";
      List<String> raw = new ArrayList<>();
      for (ItemStack it : k.contents) {
        raw.add(it == null || it.getType().isAir() ? "" : Base64.getEncoder().encodeToString(it.serializeAsBytes()));
      }
      y.set(p + "name", k.name);
      y.set(p + "icon", k.icon.name());
      y.set(p + "build", k.build);
      y.set(p + "items", raw);
      y.set(p + "effects", k.effects);
    }
    try {
      y.save(file);
    } catch (IOException ex) {
      plugin.getLogger().severe("Não consegui salvar kits.yml: " + ex);
    }
  }

  /** Salva (ou substitui) o kit com o inventário e os efeitos atuais do admin. */
  String saveFrom(Player p, String name) {
    if (!name.matches("[A-Za-z0-9_-]{1,24}")) return "Nome inválido: use letras, números, _ ou - (até 24).";
    ItemStack[] contents = p.getInventory().getContents();
    boolean empty = true;
    for (ItemStack it : contents) if (it != null && !it.getType().isAir()) empty = false;
    if (empty) return "Seu inventário está vazio: monte o kit no inventário antes de salvar.";
    ItemStack[] copy = new ItemStack[contents.length];
    for (int i = 0; i < contents.length; i++) copy[i] = contents[i] == null ? null : contents[i].clone();
    Material icon = p.getInventory().getItemInMainHand().getType();
    if (icon.isAir()) icon = Material.IRON_SWORD;
    Kit old = get(name);
    Kit k = new Kit(name, icon, copy, new ArrayList<>(p.getActivePotionEffects()), old == null || old.build);
    kits.put(name.toLowerCase(Locale.ROOT), k);
    save();
    return null;
  }

  boolean delete(String name) {
    boolean removed = kits.remove(name.toLowerCase(Locale.ROOT)) != null;
    if (removed) save();
    return removed;
  }
}
