package com.usk.clans;

import org.bukkit.Location;

import java.util.UUID;

public class ClanPlayer {

    private final UUID uuid;
    private String clanId;
    private Role role;
    private String customRoleName;
    private int kills;
    private int deaths;
    private int contributedExp;
    private long joinDate;

    public ClanPlayer(UUID uuid, String clanId, Role role, int kills, int deaths, long joinDate) {
        this.uuid = uuid;
        this.clanId = clanId;
        this.role = role;
        this.customRoleName = "";
        this.kills = kills;
        this.deaths = deaths;
        this.contributedExp = 0;
        this.joinDate = joinDate;
    }

    public UUID getUuid() { return uuid; }
    public String getClanId() { return clanId; }
    public void setClanId(String clanId) { this.clanId = clanId; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public String getCustomRoleName() { return customRoleName; }
    public void setCustomRoleName(String name) { this.customRoleName = name; }
    public String getDisplayRole() {
        return customRoleName != null && !customRoleName.isEmpty() ? customRoleName : role.name();
    }
    public int getKills() { return kills; }
    public void addKill() { this.kills++; }
    public int getDeaths() { return deaths; }
    public void addDeath() { this.deaths++; }
    public int getContributedExp() { return contributedExp; }
    public void addContributedExp(int exp) { this.contributedExp += exp; }
    public double getKdr() {
        if (deaths == 0) return kills;
        return (double) kills / deaths;
    }
    public long getJoinDate() { return joinDate; }
    public void setJoinDate(long joinDate) { this.joinDate = joinDate; }
    public boolean isOnline() {
        return org.bukkit.Bukkit.getPlayer(uuid) != null && org.bukkit.Bukkit.getPlayer(uuid).isOnline();
    }
    public Location getLocation() {
        org.bukkit.entity.Player p = org.bukkit.Bukkit.getPlayer(uuid);
        return p != null ? p.getLocation() : null;
    }
    public String getWorldName() {
        org.bukkit.entity.Player p = org.bukkit.Bukkit.getPlayer(uuid);
        return p != null ? p.getWorld().getName() : "offline";
    }
}