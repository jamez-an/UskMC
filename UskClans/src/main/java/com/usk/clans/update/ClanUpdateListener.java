package com.usk.clans.update;

import com.usk.clans.Clan;
import com.usk.clans.ClanManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

public class ClanUpdateListener implements Listener {

    private final ClanManager clanManager;
    private final ClanUpdateService updateService;

    public ClanUpdateListener(ClanManager clanManager, ClanUpdateService updateService) {
        this.clanManager = clanManager;
        this.updateService = updateService;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (!clanManager.isUpdateEnabled() || !clanManager.isShowOnLogin()) return;

        Clan clan = clanManager.getClan(clanManager.getPlayerClanId(player.getUniqueId()));
        if (clan == null) return;

        List<ClanUpdate> updates = updateService.getUnreadUpdates(player);
        if (updates.isEmpty()) return;

        player.sendMessage("§8§m━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        player.sendMessage("§6§l📰 Atualizações do seu Clã");
        player.sendMessage("");

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm");
        int count = 0;
        for (ClanUpdate update : updates) {
            if (count >= clanManager.getMaxUpdateMessages()) break;
            String icon = getIcon(update.getType());
            String dateStr = sdf.format(new Date(update.getTimestamp()));
            player.sendMessage(" §7[" + dateStr + "] " + icon + " §f" + update.getDescription());
            count++;
        }

        if (clanManager.getUpdateHistoryCount() > count) {
            player.sendMessage("");
            player.sendMessage("§eDigite §6/clan updates §epara ver todas.");
        }

        player.sendMessage("§8§m━━━━━━━━━━━━━━━━━━━━━━━━━━━━");

        updateService.markRead(player);
    }

    private String getIcon(UpdateType type) {
        switch (type.getCategory()) {
            case "members": return "§b👤";
            case "bank": return "§6💰";
            case "beacon": return "§d🛡";
            case "wars": return "§c⚔";
            case "raids": return "§4⚔";
            case "administration": return "§e⚙";
            default: return "§7•";
        }
    }
}
