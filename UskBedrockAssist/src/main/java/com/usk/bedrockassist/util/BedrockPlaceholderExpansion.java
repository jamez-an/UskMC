package com.usk.bedrockassist.util;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import com.usk.bedrockassist.UskBedrockAssist;

import java.util.UUID;

public class BedrockPlaceholderExpansion extends PlaceholderExpansion {

    private final UskBedrockAssist plugin;

    public BedrockPlaceholderExpansion(UskBedrockAssist plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "bedrockassist";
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
        if (player == null) return null;
        UUID uuid = player.getUniqueId();

        switch (params.toLowerCase()) {
            case "is_bedrock":
                return String.valueOf(plugin.getFloodgateUtil().isBedrockPlayer(uuid));
            case "is_java":
                return String.valueOf(!plugin.getFloodgateUtil().isBedrockPlayer(uuid));
            case "bedrock_online":
                return plugin.getPlaceholderUtil().getBedrockOnline();
            case "java_online":
                return plugin.getPlaceholderUtil().getJavaOnline();
            case "total_online":
                return String.valueOf(Bukkit.getOnlinePlayers().size());
            default:
                return null;
        }
    }
}