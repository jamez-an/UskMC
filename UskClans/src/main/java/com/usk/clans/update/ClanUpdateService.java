package com.usk.clans.update;

import com.usk.clans.Clan;
import com.usk.clans.ClanManager;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

public class ClanUpdateService {

    private final ClanUpdateDAO dao;
    private final ClanManager clanManager;

    public ClanUpdateService(ClanUpdateDAO dao, ClanManager clanManager) {
        this.dao = dao;
        this.clanManager = clanManager;
    }

    public void log(String clanId, UpdateType type, Player player, String description) {
        log(clanId, type, player, description, "{}");
    }

    public void log(String clanId, UpdateType type, Player player, String description, String extraData) {
        if (!clanManager.isUpdateCategoryEnabled(type.getCategory())) return;
        ClanUpdate update = new ClanUpdate(
                0, clanId, type,
                player != null ? player.getUniqueId() : null,
                player != null ? player.getName() : "",
                description, System.currentTimeMillis(), extraData
        );
        dao.insert(update);
    }

    public void log(String clanId, UpdateType type, UUID playerUuid, String playerName, String description) {
        log(clanId, type, playerUuid, playerName, description, "{}");
    }

    public void log(String clanId, UpdateType type, UUID playerUuid, String playerName, String description, String extraData) {
        if (!clanManager.isUpdateCategoryEnabled(type.getCategory())) return;
        ClanUpdate update = new ClanUpdate(
                0, clanId, type, playerUuid, playerName != null ? playerName : "",
                description, System.currentTimeMillis(), extraData
        );
        dao.insert(update);
    }

    public List<ClanUpdate> getUnreadUpdates(Player player) {
        String clanId = clanManager.getPlayerClanId(player.getUniqueId());
        if (clanId == null) return List.of();
        long lastRead = dao.getLastReadTime(player.getUniqueId());
        int maxMsg = clanManager.getMaxUpdateMessages();
        return dao.getUpdatesSince(clanId, lastRead, maxMsg);
    }

    public void markRead(Player player) {
        dao.setLastReadTime(player.getUniqueId(), System.currentTimeMillis());
    }

    public List<ClanUpdate> getRecentUpdates(String clanId, int limit) {
        return dao.getRecentUpdates(clanId, limit);
    }

    public List<ClanUpdate> getRecentUpdatesByCategory(String clanId, List<String> categories, int limit) {
        return dao.getUpdatesByCategory(clanId, categories, limit);
    }
}
