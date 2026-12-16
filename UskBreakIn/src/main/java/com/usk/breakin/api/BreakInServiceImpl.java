package com.usk.breakin.api;

import com.usk.breakin.UskBreakInPlugin;
import com.usk.breakin.domain.Beacon;
import com.usk.breakin.domain.Raid;
import com.usk.breakin.domain.RaidType;
import com.usk.breakin.managers.BeaconManager;
import com.usk.breakin.managers.RaidManager;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public class BreakInServiceImpl implements BreakInService {

    private final UskBreakInPlugin plugin;
    private final BeaconManager beaconManager;
    private final RaidManager raidManager;

    public BreakInServiceImpl(UskBreakInPlugin plugin, BeaconManager beaconManager, RaidManager raidManager) {
        this.plugin = plugin;
        this.beaconManager = beaconManager;
        this.raidManager = raidManager;
    }

    @Override
    public Beacon getBeacon(UUID beaconId) {
        return beaconManager.getBeacon(beaconId);
    }

    @Override
    public Beacon getBeaconAt(Location location) {
        return beaconManager.getBeaconAt(location);
    }

    @Override
    public Collection<Beacon> getAllBeacons() {
        return List.copyOf(beaconManager.getAllBeacons());
    }

    @Override
    public Beacon createBeacon(Player owner, Location location, int level) {
        return beaconManager.createBeacon(owner.getUniqueId(), location, level);
    }

    @Override
    public boolean removeBeacon(UUID beaconId) {
        Beacon beacon = beaconManager.getBeacon(beaconId);
        if (beacon == null) return false;
        beaconManager.removeBeacon(beaconId);
        return true;
    }

    @Override
    public Raid getRaid(UUID raidId) {
        return raidManager.getRaid(raidId);
    }

    @Override
    public Raid getRaidForBeacon(UUID beaconId) {
        return raidManager.getRaidForBeacon(beaconId);
    }

    @Override
    public Raid startRaid(UUID beaconId, Player attacker, RaidType type) {
        return raidManager.startRaid(beaconId, attacker.getUniqueId(), type);
    }

    @Override
    public boolean endRaid(UUID raidId) {
        Raid raid = raidManager.getRaid(raidId);
        if (raid == null) return false;
        raidManager.endRaid(raidId);
        return true;
    }

    @Override
    public boolean isRaidRunning(UUID beaconId) {
        return raidManager.getRaidForBeacon(beaconId) != null;
    }

    @Override
    public boolean isRaidActive(UUID beaconId) {
        Raid raid = raidManager.getRaidForBeacon(beaconId);
        return raid != null && raid.getState() == com.usk.breakin.domain.RaidState.ACTIVE;
    }

    @Override
    public Collection<Raid> getActiveRaids() {
        return List.copyOf(raidManager.getActiveRaids());
    }

    @Override
    public boolean isProtected(Location location) {
        return beaconManager.getBeaconAt(location) != null;
    }

    @Override
    public boolean canBreak(Player player, Block block) {
        Beacon beacon = beaconManager.getBeaconAt(block.getLocation());
        if (beacon == null) return true;
        return beacon.getOwnerUuid().equals(player.getUniqueId()) || beacon.isMember(player.getUniqueId());
    }

    @Override
    public boolean canPlace(Player player, Block block) {
        return canBreak(player, block);
    }

    @Override
    public int getProtectionLevel(Location location) {
        Beacon beacon = beaconManager.getBeaconAt(location);
        return beacon != null ? beacon.getLevel() : 0;
    }
}
