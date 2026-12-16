package com.usk.assist.util;

import com.usk.assist.UskAssist;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

public class AssistPlaceholderExpansion extends PlaceholderExpansion {

    private final UskAssist plugin;

    public AssistPlaceholderExpansion(UskAssist plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "uskassist";
    }

    @Override
    public @NotNull String getAuthor() {
        return String.join(", ", plugin.getDescription().getAuthors());
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        switch (params.toLowerCase()) {
            case "java_online":
                return String.valueOf(plugin.getPlaceholderUtil().getJavaOnline());
            case "bedrock_online":
                return String.valueOf(plugin.getPlaceholderUtil().getBedrockOnline());
            case "total_online":
                return String.valueOf(Bukkit.getOnlinePlayers().size());
            default:
                return null;
        }
    }
}