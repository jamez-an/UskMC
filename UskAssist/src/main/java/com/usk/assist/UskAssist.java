package com.usk.assist;

import com.usk.assist.commands.AssistCommand;
import com.usk.assist.commands.DuelCommand;
import com.usk.assist.commands.HelpCommand;
import com.usk.assist.commands.ScoreboardCommand;
import com.usk.assist.commands.UskAssistCommand;
import com.usk.assist.config.ConfigManager;
import com.usk.assist.config.MenuConfig;
import com.usk.assist.gui.GUIListener;
import com.usk.assist.gui.MenuHolder;
import com.usk.assist.listener.ItemListener;
import com.usk.assist.listener.PlayerListener;
import com.usk.assist.util.PlaceholderUtil;
import com.usk.assist.util.AssistPlaceholderExpansion;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class UskAssist extends JavaPlugin {

    private static UskAssist instance;
    
    private ConfigManager configManager;
    private MenuConfig menuConfig;
    private PlaceholderUtil placeholderUtil;
    private MenuHolder menuHolder;
    private ScoreboardCommand scoreboardCommand;

    @Override
    public void onEnable() {
        instance = this;
        getLogger().info("UskAssist is starting up...");

        saveDefaultConfig();
        saveResource("menus.yml", true);

        placeholderUtil = new PlaceholderUtil(this);
        configManager = new ConfigManager(this);
        menuConfig = new MenuConfig(this);

        if (configManager.isUsePlaceholderAPI() && 
            getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new AssistPlaceholderExpansion(this).register();
            getLogger().info("PlaceholderAPI integration enabled");
        }

        getCommand("uskassist").setExecutor(new UskAssistCommand(this));
        getCommand("uskassist").setTabCompleter(new UskAssistCommand(this));
        getCommand("assist").setExecutor(new AssistCommand(this));

        scoreboardCommand = new ScoreboardCommand();
        getCommand("sb").setExecutor(scoreboardCommand);

        getCommand("help").setExecutor(new HelpCommand(this));

        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
        getServer().getPluginManager().registerEvents(new GUIListener(this), this);
        getServer().getPluginManager().registerEvents(new ItemListener(this), this);

        checkIntegrations();
        getLogger().info("UskAssist has been enabled successfully!");
    }

    @Override
    public void onDisable() {
        getLogger().info("UskAssist is shutting down...");
    }

    private void checkIntegrations() {
        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null)
            getLogger().info("PlaceholderAPI detected");
        if (getServer().getPluginManager().getPlugin("Vault") != null)
            getLogger().info("Vault detected");
        if (getServer().getPluginManager().getPlugin("LuckPerms") != null)
            getLogger().info("LuckPerms detected");
    }

    public boolean isBedrockPlayer(Player player) {
        try {
            var floodgateClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
            var getInstance = floodgateClass.getMethod("getInstance");
            var api = getInstance.invoke(null);
            var isFloodgatePlayer = floodgateClass.getMethod("isFloodgatePlayer", UUID.class);
            return (boolean) isFloodgatePlayer.invoke(api, player.getUniqueId());
        } catch (Exception e) {
            return false;
        }
    }

    public void giveMenuItem(Player player) {
        if (!configManager.isMenuItemEnabled()) return;
        if (isBedrockPlayer(player)) return;
        if (hasMenuItemAnywhere(player)) return;

        ItemStack item = createMenuItem(player);
        int slot = configManager.getMenuItemSlot();
        if (slot >= 0 && slot < 40) {
            ItemStack current = player.getInventory().getItem(slot);
            if (current == null || current.getType() == Material.AIR) {
                player.getInventory().setItem(slot, item);
            } else {
                player.getInventory().addItem(item).values().forEach(dropped ->
                    player.getWorld().dropItem(player.getLocation(), dropped));
            }
        } else {
            player.getInventory().addItem(item).values().forEach(dropped ->
                player.getWorld().dropItem(player.getLocation(), dropped));
        }
    }

    private boolean hasMenuItemAnywhere(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (isMenuItem(item)) return true;
        }
        for (ItemStack item : player.getInventory().getArmorContents()) {
            if (isMenuItem(item)) return true;
        }
        if (isMenuItem(player.getInventory().getItemInOffHand())) return true;
        return false;
    }

    private boolean isMenuItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(
            new NamespacedKey(this, "menu_item"),
            PersistentDataType.BYTE
        );
    }

    public ItemStack createMenuItem(Player player) {
        var config = configManager;
        Material material = Material.matchMaterial(config.getMenuItemMaterial());
        if (material == null) material = Material.COMPASS;

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        String name = placeholderUtil.parse(player, config.getMenuItemName());
        meta.setDisplayName(name);

        List<String> lore = new ArrayList<>();
        for (String line : config.getMenuItemLore()) {
            lore.add(placeholderUtil.parse(player, line));
        }
        meta.setLore(lore);

        if (config.getMenuItemModelData() > 0) {
            meta.setCustomModelData(config.getMenuItemModelData());
        }

        if (config.isMenuItemUnbreakable()) {
            meta.setUnbreakable(true);
        }

        if (config.isMenuItemHideFlags()) {
            meta.addItemFlags(ItemFlag.values());
        }

        meta.getPersistentDataContainer().set(
            new NamespacedKey(this, "menu_item"),
            PersistentDataType.BYTE, (byte) 1
        );

        item.setItemMeta(meta);
        return item;
    }

    public static UskAssist getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() { return configManager; }
    public MenuConfig getMenuConfig() { return menuConfig; }
    public PlaceholderUtil getPlaceholderUtil() { return placeholderUtil; }
}