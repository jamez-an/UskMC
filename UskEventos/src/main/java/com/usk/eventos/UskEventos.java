package com.usk.eventos;

import org.bukkit.plugin.java.JavaPlugin;

public class UskEventos extends JavaPlugin {

    private static UskEventos instance;
    private SkinManager skinManager;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        saveResource("skins.yml", false);

        skinManager = new SkinManager(this);
        skinManager.loadSkins();

        getServer().getPluginManager().registerEvents(new EventosListener(this), this);
        getCommand("uskeventos").setExecutor(new EventosCommand(this));

        getLogger().info("UskEventos enabled!");
    }

    @Override
    public void onDisable() {
        getLogger().info("UskEventos disabled!");
    }

    public SkinManager getSkinManager() {
        return skinManager;
    }

    public static UskEventos getInstance() {
        return instance;
    }
}
