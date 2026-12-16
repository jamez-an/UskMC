package com.usk.assist.config;

import com.usk.assist.UskAssist;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.*;

public class ConfigManager {

    private final UskAssist plugin;
    private FileConfiguration config;
    
    private boolean menuItemEnabled;
    private String menuItemMaterial;
    private int menuItemModelData;
    private String menuItemName;
    private String[] menuItemLore;
    private int menuItemSlot;
    private boolean menuItemUnbreakable;
    private boolean menuItemHideFlags;
    private boolean usePlaceholderAPI;
    private boolean logCommands;

    private boolean universalEnabled;
    private String universalGiveMessage;
    private String universalNoPermMessage;
    private String universalDisabledMessage;

    public ConfigManager(UskAssist plugin) {
        this.plugin = plugin;
        load();
    }

    public void load() {
        plugin.reloadConfig();
        config = plugin.getConfig();

        menuItemEnabled = config.getBoolean("menu-item.enabled", true);
        menuItemMaterial = config.getString("menu-item.material", "COMPASS");
        menuItemModelData = config.getInt("menu-item.custom-model-data", 1);
        menuItemName = config.getString("menu-item.name", "§6§lPainel do Jogador");
        menuItemLore = config.getStringList("menu-item.lore").toArray(new String[0]);
        menuItemSlot = config.getInt("menu-item.slot", 8);
        menuItemUnbreakable = config.getBoolean("menu-item.unbreakable", true);
        menuItemHideFlags = config.getBoolean("menu-item.hide-flags", true);
        usePlaceholderAPI = config.getBoolean("use-placeholderapi", true);
        logCommands = config.getBoolean("log-commands", false);

        universalEnabled = config.getBoolean("universal-command.enabled", true);
        universalGiveMessage = config.getString("universal-command.message-give", "§aItem de menu recebido!");
        universalNoPermMessage = config.getString("universal-command.message-no-permission", "§cSem permissao.");
        universalDisabledMessage = config.getString("universal-command.message-disabled", "§cO item de menu esta desabilitado no config.");
    }

    public void save() {
        plugin.getConfig().set("menu-item.enabled", menuItemEnabled);
        plugin.getConfig().set("menu-item.material", menuItemMaterial);
        plugin.getConfig().set("menu-item.custom-model-data", menuItemModelData);
        plugin.getConfig().set("menu-item.name", menuItemName);
        plugin.getConfig().set("menu-item.lore", Arrays.asList(menuItemLore));
        plugin.getConfig().set("menu-item.slot", menuItemSlot);
        plugin.getConfig().set("menu-item.unbreakable", menuItemUnbreakable);
        plugin.getConfig().set("menu-item.hide-flags", menuItemHideFlags);
        plugin.saveConfig();
    }

    public boolean isMenuItemEnabled() { return menuItemEnabled; }
    public String getMenuItemMaterial() { return menuItemMaterial; }
    public int getMenuItemModelData() { return menuItemModelData; }
    public String getMenuItemName() { return menuItemName; }
    public String[] getMenuItemLore() { return menuItemLore; }
    public int getMenuItemSlot() { return menuItemSlot; }
    public boolean isMenuItemUnbreakable() { return menuItemUnbreakable; }
    public boolean isMenuItemHideFlags() { return menuItemHideFlags; }
    public boolean isUsePlaceholderAPI() { return usePlaceholderAPI; }
    public boolean logCommands() { return logCommands; }
    public boolean isUniversalEnabled() { return universalEnabled; }
    public String getUniversalGiveMessage() { return universalGiveMessage; }
    public String getUniversalNoPermissionMessage() { return universalNoPermMessage; }
    public String getUniversalDisabledMessage() { return universalDisabledMessage; }
}