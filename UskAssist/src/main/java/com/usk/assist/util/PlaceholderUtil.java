package com.usk.assist.util;

import com.usk.assist.UskAssist;
import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class PlaceholderUtil {

    private final UskAssist plugin;
    private boolean papiAvailable;

    public PlaceholderUtil(UskAssist plugin) {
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

    public List<String> parse(Player player, List<String> texts) {
        if (!papiAvailable || player == null) return texts;
        List<String> result = new ArrayList<>();
        for (String text : texts) {
            result.add(PlaceholderAPI.setPlaceholders(player, text));
        }
        return result;
    }

    public void registerExpansion() {
        if (papiAvailable) {
            new AssistPlaceholderExpansion(plugin).register();
        }
    }

    public int getJavaOnline() {
        int count = 0;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!isBedrockPlayer(p)) count++;
        }
        return count;
    }

    public int getBedrockOnline() {
        int count = 0;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (isBedrockPlayer(p)) count++;
        }
        return count;
    }

    private boolean isBedrockPlayer(Player player) {
        try {
            var floodgateClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
            var getInstance = floodgateClass.getMethod("getInstance");
            var api = getInstance.invoke(null);
            var isFloodgatePlayer = floodgateClass.getMethod("isFloodgatePlayer", java.util.UUID.class);
            return (boolean) isFloodgatePlayer.invoke(api, player.getUniqueId());
        } catch (Exception e) {
            return false;
        }
    }
}