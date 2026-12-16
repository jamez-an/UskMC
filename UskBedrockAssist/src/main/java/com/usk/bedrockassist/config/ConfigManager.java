package com.usk.bedrockassist.config;

import com.usk.bedrockassist.UskBedrockAssist;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;

public class ConfigManager {

    private final UskBedrockAssist plugin;
    private FileConfiguration config;
    
    // Menu item settings
    private boolean menuItemEnabled;
    private String menuItemMaterial;
    private int menuItemModelData;
    private String menuItemName;
    private String[] menuItemLore;
    private int menuItemSlot;
    private boolean menuItemUnbreakable;
    private boolean menuItemHideFlags;

    // General settings
    private boolean usePlaceholderAPI;
    private boolean logCommands;

    // Universal command settings
    private boolean universalCommandEnabled;
    private String universalCommand;
    private String[] universalCommandAliases;
    private String universalCommandPermission;

    public ConfigManager(UskBedrockAssist plugin) {
        this.plugin = plugin;
        load();
    }

    public void load() {
        plugin.reloadConfig();
        config = plugin.getConfig();

        // Menu item settings
        menuItemEnabled = config.getBoolean("menu-item.enabled", true);
        menuItemMaterial = config.getString("menu-item.material", "COMPASS");
        menuItemModelData = config.getInt("menu-item.custom-model-data", 1);
        menuItemName = config.getString("menu-item.name", "§6§lPainel do Jogador");
        menuItemLore = config.getStringList("menu-item.lore").toArray(new String[0]);
        menuItemSlot = config.getInt("menu-item.slot", 8);
        menuItemUnbreakable = config.getBoolean("menu-item.unbreakable", true);
        menuItemHideFlags = config.getBoolean("menu-item.hide-flags", true);

        // General settings
        usePlaceholderAPI = config.getBoolean("use-placeholderapi", true);
        logCommands = config.getBoolean("log-commands", false);

        // Universal command settings
        universalCommandEnabled = config.getBoolean("universal-command.enabled", true);
        universalCommand = config.getString("universal-command.command", "assist");
        universalCommandAliases = config.getStringList("universal-command.aliases").toArray(new String[0]);
        universalCommandPermission = config.getString("universal-command.permission", "uskbedrockassist.use");
    }

    public void save() {
        plugin.getConfig().set("menu-item.enabled", menuItemEnabled);
        plugin.getConfig().set("menu-item.material", menuItemMaterial);
        plugin.getConfig().set("menu-item.custom-model-data", menuItemModelData);
        plugin.getConfig().set("menu-item.name", menuItemName);
        plugin.getConfig().set("menu-item.lore", java.util.Arrays.asList(menuItemLore));
        plugin.getConfig().set("menu-item.slot", menuItemSlot);
        plugin.getConfig().set("menu-item.unbreakable", menuItemUnbreakable);
        plugin.getConfig().set("menu-item.hide-flags", menuItemHideFlags);
        plugin.getConfig().set("universal-command.enabled", universalCommandEnabled);
        plugin.getConfig().set("universal-command.command", universalCommand);
        plugin.getConfig().set("universal-command.aliases", java.util.Arrays.asList(universalCommandAliases));
        plugin.getConfig().set("universal-command.permission", universalCommandPermission);
        plugin.saveConfig();
    }

    public boolean isMenuItemEnabled() {
        return menuItemEnabled;
    }

    public String getMenuItemMaterial() {
        return menuItemMaterial;
    }

    public int getMenuItemModelData() {
        return menuItemModelData;
    }

    public String getMenuItemName() {
        return menuItemName;
    }

    public String[] getMenuItemLore() {
        return menuItemLore;
    }

    public int getMenuItemSlot() {
        return menuItemSlot;
    }

    public boolean isMenuItemUnbreakable() {
        return menuItemUnbreakable;
    }

    public boolean isMenuItemHideFlags() {
        return menuItemHideFlags;
    }

    public boolean usePlaceholderAPI() {
        return usePlaceholderAPI;
    }

    public boolean logCommands() {
        return logCommands;
    }
}