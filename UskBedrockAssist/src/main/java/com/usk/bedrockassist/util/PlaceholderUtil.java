package com.usk.bedrockassist.util;

import com.usk.bedrockassist.UskBedrockAssist;
import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class PlaceholderUtil {

    private final UskBedrockAssist plugin;
    private boolean papiAvailable = false;

    public PlaceholderUtil(UskBedrockAssist plugin) {
        this.plugin = plugin;
        this.papiAvailable = Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null;
    }

    public boolean isAvailable() {
        return papiAvailable;
    }

    public String parse(Player player, String text) {
        if (!papiAvailable || player == null) return text;
        return PlaceholderAPI.setPlaceholders(player, text);
    }

    public String parse(String text) {
        if (!papiAvailable) return text;
        return PlaceholderAPI.setBracketPlaceholders(null, text);
    }

    public void registerExpansion() {
        if (papiAvailable) {
            new BedrockPlaceholderExpansion(plugin).register();
            plugin.getLogger().info("BedrockAssist PlaceholderAPI expansion registered!");
        }
    }

    public String getServerOnline() {
        if (!papiAvailable) return String.valueOf(Bukkit.getOnlinePlayers().size());
        return PlaceholderAPI.setBracketPlaceholders(null, "%server_online%");
    }

    public String getBedrockOnline() {
        if (!papiAvailable) return "0";
        int count = 0;
        for (org.bukkit.entity.Player p : Bukkit.getOnlinePlayers()) {
            if (plugin.getFloodgateUtil().isBedrockPlayer(p)) {
                count++;
            }
        }
        return String.valueOf(count);
    }

    public String getJavaOnline() {
        if (!papiAvailable) return String.valueOf(Bukkit.getOnlinePlayers().size());
        int count = 0;
        for (org.bukkit.entity.Player p : Bukkit.getOnlinePlayers()) {
            if (!plugin.getFloodgateUtil().isBedrockPlayer(p)) {
                count++;
            }
        }
        return String.valueOf(count);
    }
}