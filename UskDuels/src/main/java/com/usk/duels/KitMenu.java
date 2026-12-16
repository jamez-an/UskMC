package com.usk.duels;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/** Menu de escolha do kit ao desafiar alguém. Funciona também no Bedrock (via Geyser). */
final class KitMenu implements InventoryHolder {
  /** Slot -> nome do kit; null = próprio inventário. */
  private final Map<Integer, String> slots = new HashMap<>();
  private final UUID target;
  private final Inventory inv;

  private KitMenu(UskDuels plugin, UUID target, Component title, List<KitManager.Kit> kits, boolean own) {
    this.target = target;
    int count = kits.size() + (own ? 1 : 0);
    int size = Math.min(54, Math.max(9, ((count + 8) / 9) * 9));
    this.inv = Bukkit.createInventory(this, size, title);
    int slot = 0;
    for (KitManager.Kit k : kits) {
      if (slot >= size) break;
      ItemStack it = new ItemStack(k.icon);
      ItemMeta meta = it.getItemMeta();
      meta.displayName(Component.text(k.name, NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false));
      meta.lore(List.of(Component.text(k.build ? "Pode construir" : "Sem construir", NamedTextColor.GRAY)
          .decoration(TextDecoration.ITALIC, false)));
      it.setItemMeta(meta);
      inv.setItem(slot, it);
      slots.put(slot, k.name);
      slot++;
    }
    if (own && slot < size) {
      ItemStack it = new ItemStack(Material.CHEST);
      ItemMeta meta = it.getItemMeta();
      meta.displayName(plugin.msg().get("own-inventory-name").decoration(TextDecoration.ITALIC, false));
      meta.lore(List.of(Component.text("Ninguém perde nem ganha itens", NamedTextColor.GRAY)
          .decoration(TextDecoration.ITALIC, false)));
      it.setItemMeta(meta);
      inv.setItem(slot, it);
      slots.put(slot, null);
    }
  }

  static void open(UskDuels plugin, Player p, Player target) {
    List<KitManager.Kit> kits = new ArrayList<>(plugin.kits().all());
    boolean own = plugin.getConfig().getBoolean("settings.own-inventory-enabled", true);
    if (kits.isEmpty() && !own) {
      plugin.msg().send(p, "no-kits");
      return;
    }
    p.openInventory(new KitMenu(plugin, target.getUniqueId(), plugin.msg().get("kit-menu-title"), kits, own).getInventory());
  }

  @Override
  public Inventory getInventory() {
    return inv;
  }

  static final class Listen implements Listener {
    private final UskDuels plugin;

    Listen(UskDuels plugin) {
      this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onClick(InventoryClickEvent e) {
      if (!(e.getView().getTopInventory().getHolder() instanceof KitMenu menu)) return;
      e.setCancelled(true);
      if (!(e.getWhoClicked() instanceof Player p)) return;
      if (e.getClickedInventory() != menu.inv) return;
      if (!menu.slots.containsKey(e.getRawSlot())) return;
      String kitName = menu.slots.get(e.getRawSlot());
      p.closeInventory();
      Player target = Bukkit.getPlayer(menu.target);
      if (target == null) {
        plugin.msg().send(p, "player-not-found", Msg.p("name", "?"));
        return;
      }
      KitManager.Kit kit = null;
      if (kitName != null) {
        kit = plugin.kits().get(kitName);
        if (kit == null) {
          plugin.msg().send(p, "kit-not-found", Msg.p("kit", kitName));
          return;
        }
      }
      plugin.matches().sendRequest(p, target, kit);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDrag(InventoryDragEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof KitMenu) e.setCancelled(true);
    }
  }
}
