package com.usk.mechanics;

import com.usk.mechanics.listener.AntiKDFarmListener;
import com.usk.mechanics.listener.DeathListener;
import com.usk.mechanics.listener.KDProtectListener;
import com.usk.mechanics.listener.NoSpreadListener;
import com.usk.mechanics.listener.PetNametagFixListener;
import com.usk.mechanics.listener.SpawnProtectionListener;
import com.usk.mechanics.enchant.NeoEnchantListener;
import com.usk.mechanics.anvil.AnvilFixListener;
import com.usk.mechanics.arena.ArenaCommand;
import com.usk.mechanics.arena.ArenaListener;
import com.usk.mechanics.arena.ArenaManager;
import com.usk.mechanics.enderchest.EnderChestListener;
import com.usk.mechanics.raid.RaidCommand;
import com.usk.mechanics.raid.RaidDeathListener;
import com.usk.mechanics.raid.RaidListener;
import com.usk.mechanics.raid.RaidManager;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public class UskMechanics extends JavaPlugin {

    private static UskMechanics instance;
    private Economy economy;
    private RaidManager raidManager;
    private ArenaManager arenaManager;
    private ArenaCommand arenaCommand;
    private NeoEnchantListener neoEnchantListener;
    private EnderChestListener enderChestListener;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        setConfigDefaults();
        ensureConfigDefaults();

        if (!setupEconomy()) {
            getLogger().severe("Vault economy not found! Disabling plugin.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        getServer().getPluginManager().registerEvents(new DeathListener(this), this);
        getServer().getPluginManager().registerEvents(new KDProtectListener(this), this);
        getServer().getPluginManager().registerEvents(new AntiKDFarmListener(this), this);

        PetNametagFixListener petFix = new PetNametagFixListener(this);
        getServer().getPluginManager().registerEvents(petFix, this);
        petFix.start();

        getServer().getPluginManager().registerEvents(new SpawnProtectionListener(this), this);
        getServer().getPluginManager().registerEvents(new NoSpreadListener(), this);
        neoEnchantListener = new NeoEnchantListener();
        getServer().getPluginManager().registerEvents(neoEnchantListener, this);
        getServer().getScheduler().runTaskLater(this, () -> neoEnchantListener.fixAllLoadedTrialSpawners(), 100L);

        getServer().getPluginManager().registerEvents(new AnvilFixListener(), this);

        enderChestListener = new EnderChestListener(this);
        getServer().getPluginManager().registerEvents(enderChestListener, this);

        arenaManager = new ArenaManager(this);
        arenaCommand = new ArenaCommand(this, arenaManager);
        getServer().getPluginManager().registerEvents(new ArenaListener(arenaCommand), this);
        getCommand("arena").setExecutor(arenaCommand);
        getCommand("arena").setTabCompleter(arenaCommand);
        getLogger().info("Arena system initialized!");

        if (getConfig().getBoolean("raid.enabled", true)) {
            raidManager = new RaidManager(this);
            getServer().getPluginManager().registerEvents(new RaidListener(raidManager), this);
            getServer().getPluginManager().registerEvents(new RaidDeathListener(raidManager), this);
            getCommand("bossraid").setExecutor(new RaidCommand(this, raidManager));
            getCommand("bossraid").setTabCompleter(new RaidCommand(this, raidManager));
            raidManager.start();
            getLogger().info("Raid system initialized!");
        }

        getLogger().info("UskMechanics has been enabled!");
    }

    @Override
    public void onDisable() {
        if (raidManager != null) raidManager.stop();
        if (enderChestListener != null) enderChestListener.saveAllOpen();
        getLogger().info("UskMechanics has been disabled!");
    }

    private void setConfigDefaults() {
        getConfig().addDefault("raid.enabled", true);
        getConfig().addDefault("raid.countdown-seconds", 30);
        getConfig().addDefault("raid.total-reward", 5000.0);
        getConfig().addDefault("raid.regen-blocks-per-tick", 500);
        getConfig().addDefault("raid.join-require-permission", false);
        getConfig().addDefault("raid.join-permission", "uskmechanics.raid.join");
        getConfig().addDefault("raid.schedule.enabled", false);
        getConfig().addDefault("raid.schedule.interval-minutes", 0);
        getConfig().addDefault("raid.blocked-commands", java.util.Arrays.asList(
            "ah", "sellgui", "clan", "factions", "shop", "warp", "tpa", "home"
        ));
        getConfig().options().copyDefaults(true);
        saveConfig();
    }

    private void ensureConfigDefaults() {
        if (!getConfig().contains("raid.blocked-commands")) {
            getConfig().set("raid.blocked-commands", java.util.Arrays.asList(
                "ah", "sellgui", "clan", "factions", "shop", "warp", "tpa", "home"
            ));
            saveConfig();
        }
    }

    private boolean setupEconomy() {
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) return false;
        economy = rsp.getProvider();
        return economy != null;
    }

    public Economy getEconomy() {
        return economy;
    }

    public RaidManager getRaidManager() {
        return raidManager;
    }

    public ArenaManager getArenaManager() {
        return arenaManager;
    }

    public static UskMechanics getInstance() {
        return instance;
    }
}
