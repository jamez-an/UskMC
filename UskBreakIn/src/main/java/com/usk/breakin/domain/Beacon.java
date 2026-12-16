package com.usk.breakin.domain;

import com.usk.breakin.UskBreakInPlugin;
import org.bukkit.Location;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class Beacon {

    private UUID id;
    private UUID ownerUuid;
    private Location location;
    private int level;
    private long raidEndTime;
    private Map<UUID, String> members;
    private Map<String, Integer> upgrades;

    private static final long CHILL_DURATION_MS = 10 * 60 * 1000L;

    public Beacon(UUID id, UUID ownerUuid, Location location, int level) {
        this.id = id;
        this.ownerUuid = ownerUuid;
        this.location = location;
        this.level = level;
        this.raidEndTime = 0;
        this.members = new HashMap<>();
        this.upgrades = new HashMap<>();
    }

    public UUID getId() { return id; }
    public UUID getOwnerUuid() { return ownerUuid; }
    public Location getLocation() { return location; }
    public int getLevel() { return level; }
    public void setLevel(int level) { this.level = level; }
    public long getRaidEndTime() { return raidEndTime; }
    public void setRaidEndTime(long raidEndTime) { this.raidEndTime = raidEndTime; }

    public boolean isInChill() {
        if (raidEndTime == 0) return false;
        return System.currentTimeMillis() - raidEndTime < CHILL_DURATION_MS;
    }

    public boolean isExposed() {
        if (raidEndTime == 0) return false;
        return System.currentTimeMillis() - raidEndTime >= CHILL_DURATION_MS;
    }

    public long getChillRemaining() {
        if (raidEndTime == 0) return 0;
        long elapsed = System.currentTimeMillis() - raidEndTime;
        if (elapsed >= CHILL_DURATION_MS) return 0;
        return CHILL_DURATION_MS - elapsed;
    }

    public boolean isProtected() {
        return raidEndTime == 0;
    }

    public Map<UUID, String> getMembers() { return members; }
    public void setMembers(Map<UUID, String> members) { this.members = members; }
    public void addMember(UUID uuid, String role) { this.members.put(uuid, role); }
    public void removeMember(UUID uuid) { this.members.remove(uuid); }
    public boolean isMember(UUID uuid) { return members.containsKey(uuid); }
    public Map<String, Integer> getUpgrades() { return upgrades; }
    public void setUpgrades(Map<String, Integer> upgrades) { this.upgrades = upgrades; }
    public void setUpgrade(String upgradeType, int level) { this.upgrades.put(upgradeType, level); }

    public void save() {
        UskBreakInPlugin.getInstance().getBeaconRepository().saveBeacon(this);
    }
}
