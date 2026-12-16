package com.usk.bedrockassist;

import com.usk.bedrockassist.api.BedrockAssistAPI;
import com.usk.bedrockassist.commands.BedrockAssistCommand;
import com.usk.bedrockassist.commands.BedrockMenuCommand;
import com.usk.bedrockassist.config.ConfigManager;
import com.usk.bedrockassist.config.MenuConfig;
import com.usk.bedrockassist.form.FormManager;
import com.usk.bedrockassist.listener.CommandInterceptor;
import com.usk.bedrockassist.listener.InventoryListener;
import com.usk.bedrockassist.listener.PlayerListener;
import com.usk.bedrockassist.menu.BedrockMenuItem;
import com.usk.bedrockassist.util.FloodgateUtil;
import com.usk.bedrockassist.util.PlaceholderUtil;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Logger;

public class UskBedrockAssist extends JavaPlugin {

    private static UskBedrockAssist instance;
    
    private ConfigManager configManager;
    private MenuConfig menuConfig;
    private FormManager formManager;
    private BedrockAssistAPI api;
    private FloodgateUtil floodgateUtil;
    private PlaceholderUtil placeholderUtil;
    private BedrockMenuItem bedrockMenuItem;

    @Override
    public void onEnable() {
        instance = this;
        Logger logger = getLogger();
        logger.info("UskBedrockAssist is starting up...");

        // Save default configs
        saveDefaultConfig();
        saveResource("menus.yml", true);
        saveResource("items.yml", false);
        saveResource("commands.yml", false);

        // Initialize utilities
        floodgateUtil = new FloodgateUtil(this);
        placeholderUtil = new PlaceholderUtil(this);

        // Initialize managers
        configManager = new ConfigManager(this);
        menuConfig = new MenuConfig(this);
        formManager = new FormManager(this);

        // Initialize API
        api = new BedrockAssistAPI(this);

        // Initialize bedrock menu item
        bedrockMenuItem = new BedrockMenuItem(this);

        // Register commands
        BedrockAssistCommand adminCommand = new BedrockAssistCommand(this);
        getCommand("bedrockassist").setExecutor(adminCommand);
        getCommand("bedrockassist").setTabCompleter(adminCommand);
        getCommand("ba").setExecutor(adminCommand);
        getCommand("bedrockmenu").setExecutor(new BedrockMenuCommand(this));

        // Register listeners
        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
        getServer().getPluginManager().registerEvents(new CommandInterceptor(this), this);
        getServer().getPluginManager().registerEvents(new InventoryListener(this), this);
        getServer().getPluginManager().registerEvents(bedrockMenuItem, this);

        // Register bedrock menu item if enabled
        if (configManager.isMenuItemEnabled()) {
            bedrockMenuItem.registerMenuItem();
        }

        // Check integrations
        checkIntegrations();

        logger.info("UskBedrockAssist has been enabled successfully!");
        logger.info("Bedrock players will now use forms for better experience!");
    }

    @Override
    public void onDisable() {
        getLogger().info("UskBedrockAssist is shutting down...");
        if (api != null) {
            api.shutdown();
        }
        getLogger().info("UskBedrockAssist has been disabled.");
    }

    private void checkIntegrations() {
        Logger logger = getLogger();
        
        if (getServer().getPluginManager().getPlugin("floodgate") != null) {
            logger.info("✓ Floodgate detected - Bedrock forms enabled");
        } else {
            logger.warning("✗ Floodgate not found - Bedrock detection disabled");
        }

        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            logger.info("✓ PlaceholderAPI detected - Dynamic placeholders enabled");
            placeholderUtil.registerExpansion();
        }

        if (getServer().getPluginManager().getPlugin("Vault") != null) {
            logger.info("✓ Vault detected - Economy integration available");
        }

        if (getServer().getPluginManager().getPlugin("LuckPerms") != null) {
            logger.info("✓ LuckPerms detected - Permission support enabled");
        }

        // Check for common plugins
        String[] commonPlugins = {"EssentialsX", "PlayerWarps", "AuctionHouse", "SimpleClans", "DynamicShop"};
        for (String plugin : commonPlugins) {
            if (getServer().getPluginManager().getPlugin(plugin) != null) {
                logger.info("✓ " + plugin + " detected - Integration available");
            }
        }
    }

    public static UskBedrockAssist getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public MenuConfig getMenuConfig() {
        return menuConfig;
    }

    public FormManager getFormManager() {
        return formManager;
    }

    public FloodgateUtil getFloodgateUtil() {
        return floodgateUtil;
    }

    public PlaceholderUtil getPlaceholderUtil() {
        return placeholderUtil;
    }

    public BedrockAssistAPI getApi() {
        return api;
    }

    public BedrockMenuItem getBedrockMenuItem() {
        return bedrockMenuItem;
    }
}