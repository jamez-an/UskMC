package com.usk.breakin.listeners;

import com.usk.breakin.UskBreakInPlugin;
import com.usk.breakin.domain.Beacon;
import com.usk.breakin.domain.Raid;
import com.usk.breakin.domain.RaidState;
import com.usk.breakin.gui.RaidEntryGUI;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class RaidEntryListener implements Listener {

    private final UskBreakInPlugin plugin;
    private final Set<UUID> promptedPlayers = new HashSet<>();

    public RaidEntryListener(UskBreakInPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        if (event.getFrom().getBlockX() == event.getTo().getBlockX()
                && event.getFrom().getBlockZ() == event.getTo().getBlockZ()) {
            return;
        }

        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();

        Beacon beacon = plugin.getBeaconManager().getBeaconAt(event.getTo());

        if (beacon == null) {
            promptedPlayers.remove(playerId);
            return;
        }

        // Owner/member don't get prompted
        if (beacon.getOwnerUuid().equals(playerId) || beacon.isMember(playerId)) {
            promptedPlayers.remove(playerId);
            return;
        }

        // Exposed: no protection, don't prompt
        if (beacon.isExposed()) {
            promptedPlayers.remove(playerId);
            return;
        }

        // Chill: unraidable, don't prompt
        if (beacon.isInChill()) {
            promptedPlayers.remove(playerId);
            return;
        }

        // Already prompted
        if (promptedPlayers.contains(playerId)) return;

        // Active raid: attackers already in, don't re-prompt
        Raid active = plugin.getRaidManager().getRaidForBeacon(beacon.getId());
        if (active != null && active.getState() == RaidState.ACTIVE) return;

        promptedPlayers.add(playerId);
        RaidEntryGUI.open(player, beacon);
    }
}
