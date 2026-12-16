package com.usk.servercore.managers;

import com.usk.servercore.UskServerCore;
import org.bukkit.configuration.file.FileConfiguration;

public class ConfigManager {

    private final UskServerCore plugin;
    private int sleepPercentage;

    public ConfigManager(UskServerCore plugin) {
        this.plugin = plugin;
        load();
    }

    public void load() {
        plugin.reloadConfig();
        FileConfiguration config = plugin.getConfig();
        sleepPercentage = config.getInt("sleep-percentage", 50);
    }

    public int getSleepPercentage() {
        return sleepPercentage;
    }

    public void setSleepPercentage(int percentage) {
        this.sleepPercentage = Math.max(1, Math.min(100, percentage));
        plugin.getConfig().set("sleep-percentage", this.sleepPercentage);
        plugin.saveConfig();
    }
}
