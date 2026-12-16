package com.usk.servercore.managers;

import com.usk.servercore.UskServerCore;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.util.UUID;

public class EconomyManager {

    private final UskServerCore plugin;
    private Economy econ;

    public EconomyManager(UskServerCore plugin) {
        this.plugin = plugin;
        setupEconomy();
    }

    private boolean setupEconomy() {
        if (plugin.getServer().getPluginManager().getPlugin("Vault") == null) return false;
        RegisteredServiceProvider<Economy> rsp = plugin.getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) return false;
        econ = rsp.getProvider();
        return econ != null;
    }

    public boolean isAvailable() {
        return econ != null;
    }

    public double getBalance(UUID uuid) {
        if (econ == null) return 0;
        OfflinePlayer player = Bukkit.getOfflinePlayer(uuid);
        return econ.getBalance(player);
    }

    public String format(double amount) {
        if (econ == null) return String.format("%.2f", amount);
        return econ.format(amount);
    }
}
