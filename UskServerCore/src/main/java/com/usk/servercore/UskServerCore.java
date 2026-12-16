package com.usk.servercore;

import com.usk.servercore.commands.ServerCoreCommand;
import com.usk.servercore.gui.GUIListener;
import com.usk.servercore.managers.ConfigManager;
import com.usk.servercore.managers.EconomyManager;
import com.usk.servercore.managers.GUIManager;
import com.usk.servercore.managers.PlayerManager;
import com.usk.servercore.util.VanishBridge;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public class UskServerCore extends JavaPlugin {

    private static UskServerCore instance;

    private ConfigManager configManager;
    private EconomyManager economyManager;
    private VanishBridge vanishBridge;
    private PlayerManager playerManager;
    private GUIManager guiManager;

    @Override
    public void onEnable() {
        try {
            instance = this;

            saveDefaultConfig();

            configManager = new ConfigManager(this);
            economyManager = new EconomyManager(this);
            vanishBridge = new VanishBridge(this);
            playerManager = new PlayerManager(this);
            guiManager = new GUIManager(this);

            PluginCommand cmd = getCommand("servercore");
            if (cmd != null) {
                cmd.setExecutor(new ServerCoreCommand(this));
            } else {
                getLogger().severe("Command 'servercore' not found in plugin.yml!");
            }

            getServer().getPluginManager().registerEvents(new GUIListener(this), this);
            getServer().getPluginManager().registerEvents(playerManager, this);

            getLogger().info("UskServerCore enabled successfully.");
        } catch (Throwable t) {
            getLogger().severe("Failed to enable UskServerCore: " + t.getMessage());
            t.printStackTrace();
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {
    }

    public static UskServerCore getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() { return configManager; }
    public EconomyManager getEconomyManager() { return economyManager; }
    public VanishBridge getVanishBridge() { return vanishBridge; }
    public PlayerManager getPlayerManager() { return playerManager; }
    public GUIManager getGuiManager() { return guiManager; }
}
