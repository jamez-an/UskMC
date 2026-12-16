package com.usk.homes;

import com.usk.homes.api.HomeService;
import com.usk.homes.api.HomeServiceImpl;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

public final class UskHomes extends JavaPlugin {

    private static UskHomes instance;
    private DatabaseManager databaseManager;
    private HomeManager homeManager;
    private TeleportManager teleportManager;
    private VaultManager vaultManager;
    private HomeGUI homeGUI;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        databaseManager = new DatabaseManager(this);
        databaseManager.connect();

        vaultManager = new VaultManager(this);
        if (!vaultManager.setupEconomy()) {
            getLogger().warning("Vault economy not hooked.");
        }

        homeManager = new HomeManager(this);
        homeManager.loadAll();

        teleportManager = new TeleportManager(this);
        getServer().getPluginManager().registerEvents(new TeleportListener(this), this);

        getServer().getServicesManager().register(HomeService.class,
            new HomeServiceImpl(homeManager, teleportManager), this, ServicePriority.Normal);

        homeGUI = new HomeGUI(this);
        getServer().getPluginManager().registerEvents(homeGUI, this);

        getCommand("sethome").setExecutor(new SetHomeCommand(this));
        HomeCommand homeCmd = new HomeCommand(this);
        getCommand("home").setExecutor(homeCmd);
        getCommand("home").setTabCompleter(homeCmd);
        DelHomeCommand delHomeCmd = new DelHomeCommand(this);
        getCommand("delhome").setExecutor(delHomeCmd);
        getCommand("delhome").setTabCompleter(delHomeCmd);
        getCommand("setclanhome").setExecutor(new SetClanHomeCommand(this));
        getCommand("clanhome").setExecutor(new ClanHomeCommand(this));

        getCommand("homes").setExecutor((sender, command, label, args) -> {
            if (sender instanceof org.bukkit.entity.Player) {
                homeGUI.openGUI((org.bukkit.entity.Player) sender);
            }
            return true;
        });
        getCommand("homes").setTabCompleter((sender, command, label, args) -> List.of());

        getLogger().info("UskHomes has been enabled!");
    }

    @Override
    public void onDisable() {
        if (databaseManager != null) {
            databaseManager.disconnect();
        }
        getLogger().info("UskHomes has been disabled!");
    }

    public static UskHomes getInstance() {
        return instance;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public HomeManager getHomeManager() {
        return homeManager;
    }

    public TeleportManager getTeleportManager() {
        return teleportManager;
    }

    public VaultManager getVaultManager() {
        return vaultManager;
    }

    public HomeGUI getHomeGUI() {
        return homeGUI;
    }
}
