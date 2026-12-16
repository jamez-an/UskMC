package com.usk.assist.gui;

import com.usk.assist.UskAssist;
import com.usk.assist.config.MenuConfig;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.List;

public class MenuHolder implements InventoryHolder {

    private final UskAssist plugin;
    private final String menuId;
    private final String title;
    private final Inventory inventory;
    private final Player viewer;

    public MenuHolder(UskAssist plugin, String menuId, String title, int size, Player viewer) {
        this.plugin = plugin;
        this.menuId = menuId;
        this.title = title;
        this.viewer = viewer;
        this.inventory = Bukkit.createInventory(this, size, title);
        buildMenu(menuId);
    }

    private void buildMenu(String menuId) {
        var menuConfig = plugin.getMenuConfig();
        var items = menuConfig.getItems(menuId);
        String background = menuConfig.getBackground(menuId);
        Material bgMaterial = Material.matchMaterial(background);
        if (bgMaterial == null) bgMaterial = Material.GRAY_STAINED_GLASS_PANE;

        ItemStack filler = new ItemStack(bgMaterial);
        var meta = filler.getItemMeta();
        if (meta != null) meta.setDisplayName(" ");
        filler.setItemMeta(meta);

        for (int i = 0; i < inventory.getSize(); i++) {
            if (inventory.getItem(i) == null) {
                inventory.setItem(i, filler);
            }
        }

        var player = viewer;
        for (var item : items) {
            if (item.slot < 0 || item.slot >= inventory.getSize()) continue;

            if (!item.permission.isEmpty() && player != null && !player.hasPermission(item.permission)) {
                continue;
            }

            Material material = Material.matchMaterial(item.material);
            if (material == null) material = Material.STONE;

            ItemStack itemStack = new ItemStack(material);
            ItemMeta itemMeta;

            if (material == Material.PLAYER_HEAD && item.skullTexture != null && !item.skullTexture.isEmpty()) {
                itemStack = new ItemStack(Material.PLAYER_HEAD);
                SkullMeta skullMeta = (SkullMeta) itemStack.getItemMeta();
                if (skullMeta != null) {
                    try {
                        com.destroystokyo.paper.profile.PlayerProfile profile = Bukkit.createProfile(java.util.UUID.randomUUID());
                        profile.getProperties().add(new com.destroystokyo.paper.profile.ProfileProperty("textures", item.skullTexture));
                        skullMeta.setPlayerProfile(profile);
                    } catch (Exception e) {
                        plugin.getLogger().warning("Failed to set skull texture for " + item.id + ": " + e.getMessage());
                    }
                }
                itemMeta = skullMeta;
            } else {
                itemMeta = itemStack.getItemMeta();
            }
            if (itemMeta != null) {
                String name = item.name;
                if (player != null) {
                    name = plugin.getPlaceholderUtil().parse(player, name);
                }
                itemMeta.setDisplayName(name);

                List<String> lore = item.lore;
                if (player != null && !lore.isEmpty()) {
                    lore = plugin.getPlaceholderUtil().parse(player, lore);
                }
                itemMeta.setLore(lore);
            }
            itemStack.setItemMeta(itemMeta);

            inventory.setItem(item.slot, itemStack);
        }
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public String getMenuId() {
        return menuId;
    }

    public String getTitle() {
        return title;
    }

    public Player getViewer() {
        return viewer;
    }

    public void open(Player player) {
        player.openInventory(inventory);
    }

    public static void openMenu(UskAssist plugin, Player player, String menuId) {
        var menuConfig = plugin.getMenuConfig();
        String title = plugin.getPlaceholderUtil().parse(player, menuConfig.getTitle(menuId));
        int size = menuConfig.getSize(menuId);

        MenuHolder holder = new MenuHolder(plugin, menuId, title, size, player);
        holder.open(player);
    }
}