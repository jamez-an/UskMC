package com.usk.clans;

import com.usk.clans.api.ClanService;
import com.usk.clans.api.ClanServiceImpl;
import com.usk.clans.update.ClanUpdateListener;
import com.usk.clans.update.ClanUpdateService;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

public final class UskClans extends JavaPlugin {

    private static UskClans instance;
    private DatabaseManager databaseManager;
    private VaultManager vaultManager;
    private ClanManager clanManager;
    private ClanEventManager eventManager;
    private ClanGUI clanGUI;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        databaseManager = new DatabaseManager(this);
        databaseManager.connect();

        vaultManager = new VaultManager(this);
        if (!vaultManager.setupEconomy()) {
            getLogger().warning("Vault not found or no economy plugin present! Economy features disabled.");
        } else {
            getLogger().info("Vault Economy hooked successfully!");
        }

        clanManager = new ClanManager(this);
        clanManager.loadAll();

        eventManager = new ClanEventManager(this);
        eventManager.loadAll();

        // Initialize Clan Update system
        ClanUpdateService updateService = new ClanUpdateService(
                new com.usk.clans.update.ClanUpdateDAO(databaseManager), clanManager);
        clanManager.setUpdateService(updateService);
        if (getConfig().getBoolean("updates.enabled", true)) {
            getServer().getPluginManager().registerEvents(new ClanUpdateListener(clanManager, updateService), this);
        }

        getServer().getServicesManager().register(ClanService.class,
            new ClanServiceImpl(clanManager), this, ServicePriority.Normal);

        clanGUI = new ClanGUI(this);
        getServer().getPluginManager().registerEvents(clanGUI, this);
        
        ClanListener clanListener = new ClanListener(this);
        getServer().getPluginManager().registerEvents(clanListener, this);
        
        ClanCommand clanCommand = new ClanCommand(this, clanListener);
        getCommand("clan").setExecutor(clanCommand);
        getCommand("clan").setTabCompleter(clanCommand);

        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new UskClansPlaceholderExpansion(this).register();
        }

        getLogger().info("UskClans has been enabled!");
    }

    @Override
    public void onDisable() {
        if (clanManager != null) {
            clanManager.saveAll();
        }
        if (databaseManager != null) {
            databaseManager.disconnect();
        }
        getLogger().info("UskClans has been disabled!");
    }

    public static UskClans getInstance() {
        return instance;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public VaultManager getVaultManager() {
        return vaultManager;
    }

    public ClanManager getClanManager() {
        return clanManager;
    }

    public ClanEventManager getEventManager() {
        return eventManager;
    }

    public ClanGUI getClanGUI() {
        return clanGUI;
    }

    public static String formatTag(String raw) {
        if (raw == null || raw.isEmpty()) return "";
        if (raw.contains("<") && raw.contains(">")) {
            try {
                return net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacySection().serialize(
                    net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize(raw)
                );
            } catch (Exception e) {
                return raw.replace("&", "§");
            }
        }
        return raw.replace("&", "§");
    }
}
