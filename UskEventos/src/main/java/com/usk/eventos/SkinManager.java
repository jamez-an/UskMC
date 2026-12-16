package com.usk.eventos;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class SkinManager {

    private final UskEventos plugin;
    private final List<SkinData> skinList = new ArrayList<>();

    public record SkinData(String name, String url) {}

    public SkinManager(UskEventos plugin) {
        this.plugin = plugin;
    }

    public void loadSkins() {
        skinList.clear();
        File file = new File(plugin.getDataFolder(), "skins.yml");
        if (!file.exists()) {
            plugin.saveResource("skins.yml", false);
        }
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        if (!cfg.contains("skins")) return;

        for (String key : cfg.getConfigurationSection("skins").getKeys(false)) {
            String path = "skins." + key;
            String name = cfg.getString(path + ".name", key);
            String url = cfg.getString(path + ".url");
            if (url == null || url.isEmpty()) continue;
            skinList.add(new SkinData(name, url));
        }
        plugin.getLogger().info("Loaded " + skinList.size() + " skins");
    }

    public List<SkinData> getAll() {
        return skinList;
    }

    public boolean isEmpty() {
        return skinList.isEmpty();
    }
}
