package com.usk.breakin;

import com.usk.breakin.api.BreakInService;
import com.usk.breakin.api.BreakInServiceImpl;
import com.usk.breakin.config.ConfigManager;
import com.usk.breakin.database.BeaconRepository;
import com.usk.breakin.database.DatabaseManager;
import com.usk.breakin.domain.Beacon;
import com.usk.breakin.integration.ClanProvider;
import com.usk.breakin.integration.DummyClanProvider;
import com.usk.breakin.integration.UskClansProvider;
import com.usk.breakin.integration.VaultEconomy;
import com.usk.breakin.listeners.BeaconProtectionListener;
import com.usk.breakin.managers.BeaconManager;
import com.usk.breakin.managers.HologramManager;
import com.usk.breakin.managers.ProgressiveDefenseManager;
import com.usk.breakin.managers.RaidManager;
import com.usk.breakin.managers.AllyManager;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.sql.SQLException;
import java.util.logging.Logger;

public class UskBreakInPlugin extends JavaPlugin {

    private static UskBreakInPlugin instance;

    private ConfigManager configManager;
    private DatabaseManager databaseManager;
    private HologramManager hologramManager;
    private BeaconManager beaconManager;
    private RaidManager raidManager;
    private VaultEconomy vaultEconomy;
    private ProgressiveDefenseManager progressiveDefenseManager;
    private AllyManager allyManager;
    private ClanProvider clanProvider;
    private BeaconRepository beaconRepository;

    @Override
    public void onEnable() {
        instance = this;
        Logger logger = getLogger();
        logger.info("UskBreakIn is starting up...");

        // Save default config
        saveDefaultConfig();

        // Initialize Managers
        configManager = new ConfigManager(this);
        hologramManager = new HologramManager();
        beaconManager = new BeaconManager(hologramManager);
        progressiveDefenseManager = new ProgressiveDefenseManager(this);
        raidManager = new RaidManager(this);
        allyManager = new AllyManager(this);

        databaseManager = new DatabaseManager();
        beaconRepository = new BeaconRepository(databaseManager);
        try {
            databaseManager.connect();
            logger.info("Successfully connected to SQLite database.");
        } catch (SQLException e) {
            logger.severe("Failed to connect to database! " + e.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        // Load beacons from database
        for (Beacon beacon : beaconRepository.loadAllBeacons()) {
            beaconManager.loadBeacon(beacon);
        }
        logger.info("Loaded " + beaconManager.getAllBeacons().size() + " beacons from database.");

        vaultEconomy = new VaultEconomy();
        if (vaultEconomy.setupEconomy()) {
            logger.info("Vault Economy hooked successfully.");
        } else {
            logger.warning("Vault not found or no economy plugin registered.");
        }

        // Initialize Clan Provider
        initClanProvider();

        // Register Commands
        getCommand("breakin").setExecutor(new com.usk.breakin.commands.BreakInCommand(this));

        // Register API service
        getServer().getServicesManager().register(BreakInService.class,
            new BreakInServiceImpl(this, beaconManager, raidManager), this, ServicePriority.Normal);

        // Register Listeners
        getServer().getPluginManager().registerEvents(new BeaconProtectionListener(this, beaconManager, raidManager), this);
        getServer().getPluginManager().registerEvents(new com.usk.breakin.listeners.MobTargetListener(progressiveDefenseManager, beaconManager, raidManager), this);
        getServer().getPluginManager().registerEvents(new com.usk.breakin.gui.GuiListener(this), this);
        getServer().getPluginManager().registerEvents(new com.usk.breakin.listeners.RaidEntryListener(this), this);
        getServer().getPluginManager().registerEvents(new com.usk.breakin.listeners.RaidShulkerBulletListener(raidManager, beaconManager), this);

        logger.info("UskBreakIn has been enabled successfully.");
    }

    private void initClanProvider() {
        if (getServer().getServicesManager().load(com.usk.clans.api.ClanService.class) != null) {
            try {
                clanProvider = new UskClansProvider();
                getLogger().info("UskClans integration enabled via ClanService API!");
                return;
            } catch (Exception e) {
                getLogger().warning("Failed to initialize UskClans integration: " + e.getMessage());
                e.printStackTrace();
            }
        }
        clanProvider = new DummyClanProvider();
        getLogger().info("No clan plugin found, using dummy provider.");
    }

    public ClanProvider getClanProvider() {
        return clanProvider;
    }

    @Override
    public void onDisable() {
        getLogger().info("UskBreakIn is shutting down...");

        if (hologramManager != null) {
            hologramManager.clearAll();
        }

        if (progressiveDefenseManager != null) {
            progressiveDefenseManager.cleanup();
        }

        if (raidManager != null) {
            raidManager.cleanup();
        }
        
        // Save all beacons before disconnecting
        if (beaconManager != null && beaconRepository != null) {
            for (Beacon beacon : beaconManager.getAllBeacons()) {
                beaconRepository.saveBeacon(beacon);
            }
            getLogger().info("Saved " + beaconManager.getAllBeacons().size() + " beacons to database.");
        }

        if (databaseManager != null) {
            databaseManager.disconnect();
        }

        getLogger().info("UskBreakIn has been disabled.");
    }

    public static UskBreakInPlugin getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public BeaconManager getBeaconManager() {
        return beaconManager;
    }

    public RaidManager getRaidManager() {
        return raidManager;
    }

    public VaultEconomy getVaultEconomy() {
        return vaultEconomy;
    }

    public ProgressiveDefenseManager getProgressiveDefenseManager() {
        return progressiveDefenseManager;
    }

    public AllyManager getAllyManager() {
        return allyManager;
    }

    public BeaconRepository getBeaconRepository() {
        return beaconRepository;
    }
}
