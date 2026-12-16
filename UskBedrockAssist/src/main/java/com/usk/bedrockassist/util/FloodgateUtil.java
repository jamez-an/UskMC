package com.usk.bedrockassist.util;

import com.usk.bedrockassist.UskBedrockAssist;
import org.geysermc.floodgate.api.FloodgateApi;

import java.util.UUID;

public class FloodgateUtil {

    private final UskBedrockAssist plugin;
    private final FloodgateApi floodgateApi;
    private final boolean available;

    public FloodgateUtil(UskBedrockAssist plugin) {
        this.plugin = plugin;
        this.floodgateApi = FloodgateApi.getInstance();
        this.available = floodgateApi != null;
    }

    public boolean isAvailable() {
        return available;
    }

    public boolean isBedrockPlayer(UUID uuid) {
        if (!available) return false;
        return floodgateApi.isFloodgatePlayer(uuid);
    }

    public boolean isBedrockPlayer(org.bukkit.entity.Player player) {
        return isBedrockPlayer(player.getUniqueId());
    }

    public boolean shouldUseForms(org.bukkit.entity.Player player) {
        if (!available) return false;
        if (player.hasPermission("uskbedrockassist.bypass")) return false;
        return isBedrockPlayer(player);
    }
}