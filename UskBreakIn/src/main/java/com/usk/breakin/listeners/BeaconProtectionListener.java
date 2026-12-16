package com.usk.breakin.listeners;

import com.usk.breakin.UskBreakInPlugin;
import com.usk.breakin.domain.Beacon;
import com.usk.breakin.domain.Raid;
import com.usk.breakin.domain.RaidState;
import com.usk.breakin.domain.RaidType;
import com.usk.breakin.gui.BeaconMenu;
import com.usk.breakin.managers.BeaconManager;
import com.usk.breakin.managers.RaidManager;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class BeaconProtectionListener implements Listener {

    private final UskBreakInPlugin plugin;
    private final BeaconManager beaconManager;
    private final RaidManager raidManager;
    private final Map<UUID, Map<UUID, Integer>> blocksBrokenPerRaid = new HashMap<>();
    private final Map<UUID, Map<UUID, Integer>> blocksPlacedPerRaid = new HashMap<>();

    public BeaconProtectionListener(UskBreakInPlugin plugin, BeaconManager beaconManager, RaidManager raidManager) {
        this.plugin = plugin;
        this.beaconManager = beaconManager;
        this.raidManager = raidManager;
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        if (event.getItemInHand().getType() == Material.BEACON && event.getItemInHand().hasItemMeta()) {
            NamespacedKey key = new NamespacedKey(plugin, "is_usk_beacon");
            if (event.getItemInHand().getItemMeta().getPersistentDataContainer().has(key, PersistentDataType.BYTE)) {
                Beacon existing = beaconManager.getBeaconAt(event.getBlock().getLocation());
                if (existing != null) {
                    event.setCancelled(true);
                    event.getPlayer().sendMessage("§cYou cannot place a beacon inside another beacon's territory.");
                    return;
                }
                Beacon beacon = beaconManager.createBeacon(
                        event.getPlayer().getUniqueId(),
                        event.getBlock().getLocation(),
                        1
                );
                event.getPlayer().sendMessage("§aProtection Beacon established! Right-click to manage.");
                return;
            }
        }
        handleBlockInteraction(event.getPlayer(), event.getBlock().getLocation(), event, false);
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Beacon beacon = beaconManager.getBeaconAt(event.getBlock().getLocation());
        if (beacon == null) return;
        Player player = event.getPlayer();

        // Beacon block is unbreakable — remove only via menu
        if (event.getBlock().getLocation().equals(beacon.getLocation())) {
            event.setCancelled(true);
            player.sendMessage("§cThe beacon is indestructible. Use the beacon menu to remove it.");
            return;
        }

        handleBlockInteraction(player, event.getBlock().getLocation(), event, true);
    }

    private void handleBlockInteraction(Player player, Location location, Object event, boolean isBreak) {
        Beacon beacon = beaconManager.getBeaconAt(location);
        if (beacon == null) return;

        // Owner/member can always interact
        if (beacon.getOwnerUuid().equals(player.getUniqueId()) || beacon.isMember(player.getUniqueId())) return;

        // Exposed: anyone can interact
        if (beacon.isExposed()) return;

        // Chill: fully protected
        if (beacon.isInChill()) {
            cancelEvent(event, "§cThis territory is in chill mode after a raid. Wait for it to pass or the owner can repair.");
            return;
        }

        // Protected (normal state)
        if (beacon.isProtected()) {
            Raid activeRaid = raidManager.getRaidForBeacon(beacon.getId());
            if (activeRaid == null || activeRaid.getState() != RaidState.ACTIVE) {
                cancelEvent(event, "§cThis territory is protected by a beacon.");
                return;
            }

            // During active raid: allow with limits
            if (isBreak) {
                if (activeRaid.getType() == RaidType.STEAL) {
                    int brokenCount = blocksBrokenPerRaid.getOrDefault(activeRaid.getId(), new HashMap<>()).getOrDefault(player.getUniqueId(), 0);
                    int maxBreak = plugin.getConfigManager().getStealMaxBlocksBroken();
                    if (brokenCount >= maxBreak) {
                        cancelEvent(event, "§cYou've reached the block break limit for this raid (" + maxBreak + ").");
                        return;
                    }
                    blocksBrokenPerRaid.computeIfAbsent(activeRaid.getId(), k -> new HashMap<>()).merge(player.getUniqueId(), 1, Integer::sum);
                }
                // GRIEF: no block break limit
            } else {
                if (activeRaid.getType() == RaidType.STEAL) {
                    Material placed = ((BlockPlaceEvent) event).getBlock().getType();
                    if (plugin.getConfigManager().isFreeBlock(placed.name())) return;
                    int placedCount = blocksPlacedPerRaid.getOrDefault(activeRaid.getId(), new HashMap<>()).getOrDefault(player.getUniqueId(), 0);
                    int maxPlace = plugin.getConfigManager().getStealMaxBlocksPlaced();
                    if (placedCount >= maxPlace) {
                        cancelEvent(event, "§cYou've reached the block placement limit for this raid (" + maxPlace + ").");
                        return;
                    }
                    blocksPlacedPerRaid.computeIfAbsent(activeRaid.getId(), k -> new HashMap<>()).merge(player.getUniqueId(), 1, Integer::sum);
                }
                // GRIEF: no limit
            }
        }
    }

    private void cancelEvent(Object event, String message) {
        if (event instanceof BlockBreakEvent) {
            ((BlockBreakEvent) event).setCancelled(true);
            ((BlockBreakEvent) event).getPlayer().sendMessage(message);
        } else if (event instanceof BlockPlaceEvent) {
            ((BlockPlaceEvent) event).setCancelled(true);
            ((BlockPlaceEvent) event).getPlayer().sendMessage(message);
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getClickedBlock() == null) return;
        Beacon beacon = beaconManager.getBeaconAt(event.getClickedBlock().getLocation());
        if (beacon == null) return;
        if (event.getClickedBlock().getLocation().equals(beacon.getLocation())) {
            event.setCancelled(true);
            if (beacon.getOwnerUuid().equals(event.getPlayer().getUniqueId()) || beacon.isMember(event.getPlayer().getUniqueId())) {
                new BeaconMenu(plugin, beacon).open(event.getPlayer());
            } else {
                event.getPlayer().sendMessage("§cYou do not own this beacon.");
            }
        }
    }
}
