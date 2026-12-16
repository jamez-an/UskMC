package com.usk.clans;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.*;

public class Clan {

    private final String id;
    private String name;
    private String tag;
    private String description;
    private boolean friendlyFire;
    private double bankBalance;
    private final long creationDate;
    private int level;
    private int exp;
    private int power;

    private final Set<UUID> members;
    private final Set<String> allies;
    private final Set<String> rivalries;
    private final Set<UUID> invitedPlayers;
    private final Map<String, Long> allyRequestsSent;
    private final Map<String, Long> allyRequestsReceived;
    private final Map<String, ClanWar> activeWars;
    private final List<ClanWar> warHistory;

    private String baseWorld;
    private double baseX, baseY, baseZ;
    private float baseYaw, basePitch;
    private boolean hasBase;

    private final Map<Integer, String> customRoles;
    private String color;

    private final String[] homeWorld = new String[4];
    private final double[] homeX = new double[4];
    private final double[] homeY = new double[4];
    private final double[] homeZ = new double[4];
    private final float[] homeYaw = new float[4];
    private final float[] homePitch = new float[4];

    public Clan(String id, String name, String tag, boolean friendlyFire, double bankBalance, long creationDate) {
        this.id = id;
        this.name = name;
        this.tag = tag;
        this.description = "";
        this.friendlyFire = friendlyFire;
        this.bankBalance = bankBalance;
        this.creationDate = creationDate;
        this.level = 1;
        this.exp = 0;
        this.power = 0;
        this.members = new HashSet<>();
        this.allies = new HashSet<>();
        this.rivalries = new HashSet<>();
        this.invitedPlayers = new HashSet<>();
        this.allyRequestsSent = new HashMap<>();
        this.allyRequestsReceived = new HashMap<>();
        this.activeWars = new HashMap<>();
        this.warHistory = new ArrayList<>();
        this.hasBase = false;
        this.customRoles = new HashMap<>();
        this.color = "PURPLE";
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getTag() { return tag; }
    public void setTag(String tag) { this.tag = tag; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public boolean isFriendlyFire() { return friendlyFire; }
    public void setFriendlyFire(boolean friendlyFire) { this.friendlyFire = friendlyFire; }
    public double getBankBalance() { return bankBalance; }
    public void setBankBalance(double bankBalance) { this.bankBalance = bankBalance; }
    public void deposit(double amount) { this.bankBalance += amount; }
    public boolean withdraw(double amount) {
        if (this.bankBalance < amount) return false;
        this.bankBalance -= amount;
        return true;
    }
    public long getCreationDate() { return creationDate; }
    public int getLevel() { return level; }
    public void setLevel(int level) { this.level = level; }
    public int getExp() { return exp; }
    public void setExp(int exp) { this.exp = exp; }

    public void addExp(int amount) {
        this.exp += amount;
        int expNeeded = getExpForNextLevel();
        while (this.exp >= expNeeded) {
            this.exp -= expNeeded;
            this.level++;
            expNeeded = getExpForNextLevel();
        }
    }

    public int getExpForNextLevel() { return level * 100 + 200; }
    public int getPower() { return power; }
    public void setPower(int power) { this.power = power; }

    public void recalculatePower(ClanManager manager) {
        int totalKills = 0;
        int totalDeaths = 0;
        for (UUID uuid : members) {
            ClanPlayer cp = manager.getPlayer(uuid);
            if (cp != null) {
                totalKills += cp.getKills();
                totalDeaths += cp.getDeaths();
            }
        }
        double kdr = totalDeaths == 0 ? totalKills : (double) totalKills / totalDeaths;
        this.power = (int) ((members.size() * 10) + (level * 50) + (totalKills * 2) + (kdr * 20));
    }

    public Set<UUID> getMembers() { return members; }
    public void addMember(UUID uuid) { members.add(uuid); }
    public void removeMember(UUID uuid) { members.remove(uuid); }
    public Set<String> getAllies() { return allies; }
    public void addAlly(String clanId) { allies.add(clanId); }
    public void removeAlly(String clanId) { allies.remove(clanId); }
    public boolean isAlly(String clanId) { return allies.contains(clanId); }
    public Set<String> getRivalries() { return rivalries; }
    public void addRivalry(String clanId) { rivalries.add(clanId); }
    public void removeRivalry(String clanId) { rivalries.remove(clanId); }
    public boolean isRival(String clanId) { return rivalries.contains(clanId); }

    public Set<UUID> getInvitedPlayers() { return invitedPlayers; }
    public void addInvite(UUID uuid) { invitedPlayers.add(uuid); }
    public boolean isInvited(UUID uuid) { return invitedPlayers.contains(uuid); }
    public void removeInvite(UUID uuid) { invitedPlayers.remove(uuid); }

    public Map<String, Long> getAllyRequestsSent() { return allyRequestsSent; }
    public Map<String, Long> getAllyRequestsReceived() { return allyRequestsReceived; }

    public Map<String, ClanWar> getActiveWars() { return activeWars; }
    public void startWar(ClanWar war) { activeWars.put(war.getEnemyId(this), war); }
    public void endWar(String enemyId) { ClanWar war = activeWars.remove(enemyId); if (war != null) warHistory.add(war); }
    public List<ClanWar> getWarHistory() { return warHistory; }
    public boolean isAtWarWith(String clanId) { return activeWars.containsKey(clanId); }

    public List<Player> getOnlineMembers(ClanManager manager) {
        List<Player> online = new ArrayList<>();
        for (UUID uuid : members) {
            ClanPlayer cp = manager.getPlayer(uuid);
            if (cp != null && cp.isOnline()) {
                Player p = Bukkit.getPlayer(uuid);
                if (p != null) online.add(p);
            }
        }
        return online;
    }

    // --- Base ---
    public boolean hasBase() { return hasBase; }
    public void setBase(Location loc) {
        this.baseWorld = loc.getWorld().getName();
        this.baseX = loc.getX();
        this.baseY = loc.getY();
        this.baseZ = loc.getZ();
        this.baseYaw = loc.getYaw();
        this.basePitch = loc.getPitch();
        this.hasBase = true;
    }
    public Location getBase() {
        if (!hasBase) return null;
        return new Location(Bukkit.getWorld(baseWorld), baseX, baseY, baseZ, baseYaw, basePitch);
    }
    public String getBaseWorld() { return baseWorld; }
    public void setBaseWorld(String w) { this.baseWorld = w; this.hasBase = w != null && !w.isEmpty(); }
    public double getBaseX() { return baseX; }
    public void setBaseX(double x) { this.baseX = x; }
    public double getBaseY() { return baseY; }
    public void setBaseY(double y) { this.baseY = y; }
    public double getBaseZ() { return baseZ; }
    public void setBaseZ(double z) { this.baseZ = z; }
    public float getBaseYaw() { return baseYaw; }
    public void setBaseYaw(float y) { this.baseYaw = y; }
    public float getBasePitch() { return basePitch; }
    public void setBasePitch(float p) { this.basePitch = p; }
    public void setHasBase(boolean b) { this.hasBase = b; }

    // --- Custom Roles ---
    public Map<Integer, String> getCustomRoles() { return customRoles; }
    public void addCustomRole(int weight, String name) { customRoles.put(weight, name); }
    public void removeCustomRole(int weight) { customRoles.remove(weight); }
    public String getCustomRole(int weight) { return customRoles.getOrDefault(weight, ""); }

    // --- Clan Homes ---
    public boolean hasClanHome(int slot) {
        return slot >= 1 && slot <= 3 && homeWorld[slot] != null && !homeWorld[slot].isEmpty();
    }

    public Location getClanHomeLocation(int slot) {
        if (!hasClanHome(slot)) return null;
        org.bukkit.World w = Bukkit.getWorld(homeWorld[slot]);
        return w != null ? new Location(w, homeX[slot], homeY[slot], homeZ[slot], homeYaw[slot], homePitch[slot]) : null;
    }

    public void setClanHome(int slot, String world, double x, double y, double z, float yaw, float pitch) {
        if (slot < 1 || slot > 3) return;
        homeWorld[slot] = world;
        homeX[slot] = x; homeY[slot] = y; homeZ[slot] = z;
        homeYaw[slot] = yaw; homePitch[slot] = pitch;
    }
}