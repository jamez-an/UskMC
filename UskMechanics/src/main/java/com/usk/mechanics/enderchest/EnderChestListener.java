package com.usk.mechanics.enderchest;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import com.usk.mechanics.UskMechanics;

import java.io.File;
import java.io.IOException;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class EnderChestListener implements Listener {

    private static final String TITLE = "Ender Chest";
    private static final int TOTAL_SLOTS = 54;
    private static final int VANILLA_SLOTS = 27;
    private static final int EXTRA_SLOTS = TOTAL_SLOTS - VANILLA_SLOTS;

    private final UskMechanics plugin;
    private final File dataFolder;

    public EnderChestListener(UskMechanics plugin) {
        this.plugin = plugin;
        this.dataFolder = new File(plugin.getDataFolder(), "enderchest");
        if (!dataFolder.exists()) dataFolder.mkdirs();
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getClickedBlock() == null || event.getClickedBlock().getType() != Material.ENDER_CHEST) return;
        if (event.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) return;
        event.setCancelled(true);
        openEnderChest(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryOpen(InventoryOpenEvent event) {
        if (event.getInventory().getType() != InventoryType.ENDER_CHEST) return;
        event.setCancelled(true);
        openEnderChest((Player) event.getPlayer());
    }

    private void openEnderChest(Player player) {
        Inventory inv = Bukkit.createInventory(null, TOTAL_SLOTS, TITLE);

        ItemStack[] chestContents = player.getEnderChest().getContents();
        for (int i = 0; i < VANILLA_SLOTS && i < chestContents.length; i++) {
            inv.setItem(i, chestContents[i]);
        }

        Map<Integer, String> extras = loadExtra(player.getUniqueId());
        if (extras != null) {
            for (Map.Entry<Integer, String> entry : extras.entrySet()) {
                try {
                    inv.setItem(entry.getKey(), ItemStack.deserializeBytes(Base64.getDecoder().decode(entry.getValue())));
                } catch (Exception ignored) {}
            }
        }

        player.openInventory(inv);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        if (!TITLE.equals(event.getView().getTitle())) return;
        if (event.getInventory().getSize() != TOTAL_SLOTS) return;

        saveEnderChest(player, event.getInventory());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (player.getOpenInventory() == null) return;
        if (!TITLE.equals(player.getOpenInventory().getTitle())) return;
        if (player.getOpenInventory().getTopInventory().getSize() != TOTAL_SLOTS) return;

        saveEnderChest(player, player.getOpenInventory().getTopInventory());
    }

    private void saveEnderChest(Player player, Inventory inv) {
        ItemStack[] chestContents = new ItemStack[VANILLA_SLOTS];
        for (int i = 0; i < VANILLA_SLOTS; i++) {
            chestContents[i] = inv.getItem(i);
        }
        player.getEnderChest().setContents(chestContents);

        Map<Integer, String> extras = new HashMap<>();
        for (int i = VANILLA_SLOTS; i < TOTAL_SLOTS; i++) {
            ItemStack item = inv.getItem(i);
            if (item != null && item.getType() != Material.AIR) {
                extras.put(i, Base64.getEncoder().encodeToString(item.serializeAsBytes()));
            }
        }

        saveExtra(player.getUniqueId(), extras);
    }

    private File playerFile(UUID uuid) {
        return new File(dataFolder, uuid.toString() + ".yml");
    }

    private Map<Integer, String> loadExtra(UUID uuid) {
        File file = playerFile(uuid);
        if (!file.exists()) return null;

        org.bukkit.configuration.file.YamlConfiguration cfg = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(file);
        Map<Integer, String> extras = new HashMap<>();
        for (String key : cfg.getKeys(false)) {
            extras.put(Integer.parseInt(key), cfg.getString(key));
        }
        return extras.isEmpty() ? null : extras;
    }

    private void saveExtra(UUID uuid, Map<Integer, String> extras) {
        File file = playerFile(uuid);

        if (extras.isEmpty()) {
            if (file.exists()) file.delete();
            return;
        }

        org.bukkit.configuration.file.YamlConfiguration cfg = new org.bukkit.configuration.file.YamlConfiguration();
        for (Map.Entry<Integer, String> entry : extras.entrySet()) {
            cfg.set(entry.getKey().toString(), entry.getValue());
        }
        try {
            cfg.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save ender chest data for " + uuid);
        }
    }

    public void saveAllOpen() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getOpenInventory() == null) continue;
            if (!TITLE.equals(player.getOpenInventory().getTitle())) continue;
            if (player.getOpenInventory().getTopInventory().getSize() != TOTAL_SLOTS) continue;
            saveEnderChest(player, player.getOpenInventory().getTopInventory());
        }
    }
}
