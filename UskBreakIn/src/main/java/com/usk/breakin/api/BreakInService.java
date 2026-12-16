package com.usk.breakin.api;

import com.usk.breakin.domain.Beacon;
import com.usk.breakin.domain.Raid;
import com.usk.breakin.domain.RaidType;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.UUID;

/**
 * Public API for UskBreakIn.
 * Obtain via Bukkit.getServicesManager().load(BreakInService.class).
 */
public interface BreakInService {

    Beacon getBeacon(UUID beaconId);

    Beacon getBeaconAt(Location location);

    Collection<Beacon> getAllBeacons();

    Beacon createBeacon(Player owner, Location location, int level);

    boolean removeBeacon(UUID beaconId);

    Raid getRaid(UUID raidId);

    Raid getRaidForBeacon(UUID beaconId);

    Raid startRaid(UUID beaconId, Player attacker, RaidType type);

    boolean endRaid(UUID raidId);

    boolean isRaidRunning(UUID beaconId);

    boolean isRaidActive(UUID beaconId);

    Collection<Raid> getActiveRaids();

    boolean isProtected(Location location);

    boolean canBreak(Player player, Block block);

    boolean canPlace(Player player, Block block);

    int getProtectionLevel(Location location);
}
