package com.usk.clans;

import org.bukkit.entity.Player;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;

public class ClanManager {

    private final UskClans plugin;
    private final Map<String, Clan> clansById;
    private final Map<String, Clan> clansByName;
    private final Map<UUID, ClanPlayer> players;
    private final Map<UUID, String> inviteMap;
    private long allyRequestExpiry = 300000;
    private long warDuration = 600000;
    private com.usk.clans.update.ClanUpdateService updateService;

    public ClanManager(UskClans plugin) {
        this.plugin = plugin;
        this.clansById = new HashMap<>();
        this.clansByName = new HashMap<>();
        this.players = new HashMap<>();
        this.inviteMap = new HashMap<>();
    }

    public void loadAll() {
        Connection conn = plugin.getDatabaseManager().getConnection();
        if (conn == null) return;

        int loadedClans = 0;
        int loadedPlayers = 0;

        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM clans");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                try {
                    Clan clan = new Clan(
                            rs.getString("id"),
                            rs.getString("name"),
                            rs.getString("tag"),
                            rs.getBoolean("friendly_fire"),
                            rs.getDouble("bank_balance"),
                            rs.getLong("creation_date")
                    );
                    clan.setDescription(rs.getString("description") != null ? rs.getString("description") : "");
                    clan.setLevel(rs.getInt("level"));
                    clan.setExp(rs.getInt("exp"));
                    clan.setPower(rs.getInt("power"));
                    clan.setHasBase(rs.getBoolean("has_base"));
                    clan.setBaseWorld(rs.getString("base_world"));
                    clan.setBaseX(rs.getDouble("base_x"));
                    clan.setBaseY(rs.getDouble("base_y"));
                    clan.setBaseZ(rs.getDouble("base_z"));
                    clan.setBaseYaw(rs.getFloat("base_yaw"));
                    clan.setBasePitch(rs.getFloat("base_pitch"));
                    String colorStr = null;
                    try { colorStr = rs.getString("color"); } catch (SQLException ignored) {}
                    if (colorStr != null) clan.setColor(colorStr);
                    String rolesStr = rs.getString("custom_roles");
                    if (rolesStr != null && !rolesStr.isEmpty()) {
                        for (String part : rolesStr.split(";")) {
                            String[] kv = part.split(":");
                            if (kv.length == 2) clan.addCustomRole(Integer.parseInt(kv[0]), kv[1]);
                        }
                    }
                    clansById.put(clan.getId().toLowerCase(), clan);
                    clansByName.put(clan.getName().toLowerCase(), clan);
                    loadedClans++;
                } catch (Exception e) {
                    plugin.getLogger().warning("Failed to load a clan row: " + e.getMessage());
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to load clans table: " + e.getMessage());
        }

        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM clan_players");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                try {
                    UUID uuid = UUID.fromString(rs.getString("uuid"));
                    String clanId = rs.getString("clan_id");
                    String roleStr = rs.getString("role");
                    Role role = Role.RECRUIT;
                    if (roleStr != null && !roleStr.isEmpty()) {
                        try {
                            role = Role.valueOf(roleStr.toUpperCase());
                        } catch (IllegalArgumentException ex) {
                            plugin.getLogger().warning("Invalid role '" + roleStr + "' for player " + uuid + ", using RECRUIT");
                        }
                    }
                    String customRoleName = rs.getString("custom_role_name");
                    int kills = rs.getInt("kills");
                    int deaths = rs.getInt("deaths");
                    int contributedExp = rs.getInt("contributed_exp");
                    long joinDate = rs.getLong("join_date");

                    ClanPlayer cp = new ClanPlayer(uuid, clanId, role, kills, deaths, joinDate);
                    cp.addContributedExp(contributedExp);
                    if (customRoleName != null && !customRoleName.isEmpty()) cp.setCustomRoleName(customRoleName);
                    players.put(uuid, cp);

                    if (clanId != null) {
                        Clan clan = clansById.get(clanId.toLowerCase());
                        if (clan != null) {
                            clan.addMember(uuid);
                        } else {
                            cp.setClanId(null);
                            savePlayer(cp);
                        }
                    }
                    loadedPlayers++;
                } catch (Exception e) {
                    plugin.getLogger().warning("Failed to load a clan_players row: " + e.getMessage());
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to load clan_players table: " + e.getMessage());
        }

        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM alliances");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                try {
                    String clan1 = rs.getString("clan_id_1");
                    String clan2 = rs.getString("clan_id_2");
                    Clan c1 = clansById.get(clan1.toLowerCase());
                    Clan c2 = clansById.get(clan2.toLowerCase());
                    if (c1 != null && c2 != null) {
                        c1.addAlly(c2.getId());
                        c2.addAlly(c1.getId());
                    }
                } catch (Exception ignored) {}
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to load alliances: " + e.getMessage());
        }

        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM rivalries");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                try {
                    String clan1 = rs.getString("clan_id_1");
                    String clan2 = rs.getString("clan_id_2");
                    Clan c1 = clansById.get(clan1.toLowerCase());
                    Clan c2 = clansById.get(clan2.toLowerCase());
                    if (c1 != null && c2 != null) {
                        c1.addRivalry(c2.getId());
                        c2.addRivalry(c1.getId());
                    }
                } catch (Exception ignored) {}
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to load rivalries: " + e.getMessage());
        }

        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM clan_homes");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                try {
                    String clanId = rs.getString("clan_id");
                    Clan clan = clansById.get(clanId.toLowerCase());
                    if (clan != null) {
                        int slot = rs.getInt("slot");
                        String world = rs.getString("world");
                        double x = rs.getDouble("x"), y = rs.getDouble("y"), z = rs.getDouble("z");
                        float yaw = rs.getFloat("yaw"), pitch = rs.getFloat("pitch");
                        clan.setClanHome(slot, world, x, y, z, yaw, pitch);
                    }
                } catch (Exception ignored) {}
            }
        } catch (SQLException ignored) {}

        for (Clan clan : clansById.values()) {
            clan.recalculatePower(this);
        }

        plugin.getLogger().info("Loaded " + loadedClans + " clans and " + loadedPlayers + " players.");
    }

    private void logUpdate(Clan clan, com.usk.clans.update.UpdateType type, Player player, String description) {
        if (updateService != null && clan != null) {
            updateService.log(clan.getId(), type, player, description);
        }
    }

    public void updateClanName(Clan clan, String newName) {
        clansByName.remove(clan.getName().toLowerCase());
        clan.setName(newName);
        clansByName.put(newName.toLowerCase(), clan);
        saveClan(clan);
    }

    public Clan createClan(String name, String tag, UUID ownerUuid) {
        String id = name.replaceAll("[^a-zA-Z0-9]", "_").toLowerCase();
        if (clansById.containsKey(id) || clansByName.containsKey(name.toLowerCase())) {
            return null;
        }

        Clan clan = new Clan(id, name, tag, false, 0.0, System.currentTimeMillis());
        clan.setDescription("Um novo clan!");
        clansById.put(id, clan);
        clansByName.put(name.toLowerCase(), clan);

        Connection conn = plugin.getDatabaseManager().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO clans (id, name, tag, description, friendly_fire, bank_balance, level, exp, power, creation_date) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            ps.setString(1, clan.getId());
            ps.setString(2, clan.getName());
            ps.setString(3, clan.getTag());
            ps.setString(4, clan.getDescription());
            ps.setBoolean(5, clan.isFriendlyFire());
            ps.setDouble(6, clan.getBankBalance());
            ps.setInt(7, clan.getLevel());
            ps.setInt(8, clan.getExp());
            ps.setInt(9, clan.getPower());
            ps.setLong(10, clan.getCreationDate());
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }

        ClanPlayer cp = getOrCreatePlayer(ownerUuid);
        cp.setClanId(id);
        cp.setRole(Role.OWNER);
        cp.setJoinDate(System.currentTimeMillis());
        clan.addMember(ownerUuid);
        savePlayer(cp);

        return clan;
    }

    public ClanPlayer getOrCreatePlayer(UUID uuid) {
        if (!players.containsKey(uuid)) {
            ClanPlayer cp = loadPlayerFromDb(uuid);
            if (cp == null) {
                cp = new ClanPlayer(uuid, null, Role.RECRUIT, 0, 0, System.currentTimeMillis());
            }
            players.put(uuid, cp);
        }
        return players.get(uuid);
    }

    private ClanPlayer loadPlayerFromDb(UUID uuid) {
        Connection conn = plugin.getDatabaseManager().getConnection();
        if (conn == null) return null;
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM clan_players WHERE uuid=?")) {
            ps.setString(1, uuid.toString());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                String clanId = rs.getString("clan_id");
                String roleStr = rs.getString("role");
                Role role = Role.RECRUIT;
                if (roleStr != null && !roleStr.isEmpty()) {
                    try {
                        role = Role.valueOf(roleStr.toUpperCase());
                    } catch (IllegalArgumentException ignored) {}
                }
                String customRoleName = rs.getString("custom_role_name");
                int kills = rs.getInt("kills");
                int deaths = rs.getInt("deaths");
                int contributedExp = rs.getInt("contributed_exp");
                long joinDate = rs.getLong("join_date");

                ClanPlayer cp = new ClanPlayer(uuid, clanId, role, kills, deaths, joinDate);
                cp.addContributedExp(contributedExp);
                if (customRoleName != null && !customRoleName.isEmpty()) cp.setCustomRoleName(customRoleName);
                if (clanId != null && !clansById.containsKey(clanId.toLowerCase())) {
                    plugin.getLogger().info("Player " + uuid + " had clanId " + clanId + " but clan no longer exists - clearing");
                    cp.setClanId(null);
                    savePlayer(cp);
                }
                return cp;
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("Failed to load player " + uuid + " from DB: " + e.getMessage());
        }
        return null;
    }

    public ClanPlayer getPlayer(UUID uuid) {
        return players.get(uuid);
    }

    public void savePlayer(ClanPlayer cp) {
        Connection conn = plugin.getDatabaseManager().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT OR REPLACE INTO clan_players (uuid, clan_id, role, custom_role_name, kills, deaths, contributed_exp, join_date) VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
            ps.setString(1, cp.getUuid().toString());
            ps.setString(2, cp.getClanId());
            ps.setString(3, cp.getRole().name());
            ps.setString(4, cp.getCustomRoleName() != null ? cp.getCustomRoleName() : "");
            ps.setInt(5, cp.getKills());
            ps.setInt(6, cp.getDeaths());
            ps.setInt(7, cp.getContributedExp());
            ps.setLong(8, cp.getJoinDate());
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void saveClan(Clan clan) {
        Connection conn = plugin.getDatabaseManager().getConnection();
        StringBuilder rolesBuilder = new StringBuilder();
        for (Map.Entry<Integer, String> e : clan.getCustomRoles().entrySet()) {
            if (rolesBuilder.length() > 0) rolesBuilder.append(";");
            rolesBuilder.append(e.getKey()).append(":").append(e.getValue());
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT OR REPLACE INTO clans (id, name, tag, description, friendly_fire, bank_balance, level, exp, power, creation_date, color, has_base, base_world, base_x, base_y, base_z, base_yaw, base_pitch, custom_roles) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            ps.setString(1, clan.getId());
            ps.setString(2, clan.getName());
            ps.setString(3, clan.getTag());
            ps.setString(4, clan.getDescription());
            ps.setBoolean(5, clan.isFriendlyFire());
            ps.setDouble(6, clan.getBankBalance());
            ps.setInt(7, clan.getLevel());
            ps.setInt(8, clan.getExp());
            ps.setInt(9, clan.getPower());
            ps.setLong(10, clan.getCreationDate());
            ps.setString(11, clan.getColor());
            ps.setBoolean(12, clan.hasBase());
            ps.setString(13, clan.getBaseWorld());
            ps.setDouble(14, clan.getBaseX());
            ps.setDouble(15, clan.getBaseY());
            ps.setDouble(16, clan.getBaseZ());
            ps.setFloat(17, clan.getBaseYaw());
            ps.setFloat(18, clan.getBasePitch());
            ps.setString(19, rolesBuilder.toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void saveAlliance(String clanId1, String clanId2) {
        Connection conn = plugin.getDatabaseManager().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT OR IGNORE INTO alliances (clan_id_1, clan_id_2) VALUES (?, ?)")) {
            ps.setString(1, clanId1);
            ps.setString(2, clanId2);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void deleteAlliance(String clanId1, String clanId2) {
        Connection conn = plugin.getDatabaseManager().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(
                "DELETE FROM alliances WHERE (clan_id_1=? AND clan_id_2=?) OR (clan_id_1=? AND clan_id_2=?)")) {
            ps.setString(1, clanId1); ps.setString(2, clanId2);
            ps.setString(3, clanId2); ps.setString(4, clanId1);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void saveRivalry(String clanId1, String clanId2) {
        Connection conn = plugin.getDatabaseManager().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT OR IGNORE INTO rivalries (clan_id_1, clan_id_2) VALUES (?, ?)")) {
            ps.setString(1, clanId1);
            ps.setString(2, clanId2);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void deleteRivalry(String clanId1, String clanId2) {
        Connection conn = plugin.getDatabaseManager().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(
                "DELETE FROM rivalries WHERE (clan_id_1=? AND clan_id_2=?) OR (clan_id_1=? AND clan_id_2=?)")) {
            ps.setString(1, clanId1); ps.setString(2, clanId2);
            ps.setString(3, clanId2); ps.setString(4, clanId1);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void saveWar(ClanWar war) {
        Connection conn = plugin.getDatabaseManager().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT OR REPLACE INTO wars (id, clan_id_1, clan_id_2, state, score1, score2, start_time, end_time, winner_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            ps.setString(1, war.getId());
            ps.setString(2, war.getClanId1());
            ps.setString(3, war.getClanId2());
            ps.setString(4, war.getState().name());
            ps.setInt(5, war.getScore1());
            ps.setInt(6, war.getScore2());
            ps.setLong(7, war.getStartTime());
            ps.setLong(8, war.getEndTime());
            ps.setString(9, war.getWinnerId());
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void sendAllyRequest(Clan sender, Clan target) {
        long now = System.currentTimeMillis();
        target.getAllyRequestsReceived().put(sender.getId(), now);
        sender.getAllyRequestsSent().put(target.getId(), now);
    }

    public void acceptAllyRequest(Clan clan, Clan requester) {
        clan.getAllyRequestsReceived().remove(requester.getId());
        requester.getAllyRequestsSent().remove(clan.getId());
        clan.addAlly(requester.getId());
        requester.addAlly(clan.getId());
        clan.getRivalries().remove(requester.getId());
        requester.getRivalries().remove(clan.getId());
        saveAlliance(clan.getId(), requester.getId());
    }

    public void declineAllyRequest(Clan clan, Clan requester) {
        clan.getAllyRequestsReceived().remove(requester.getId());
        requester.getAllyRequestsSent().remove(clan.getId());
    }

    public boolean hasPendingAllyRequest(Clan clan, Clan requester) {
        Long time = clan.getAllyRequestsReceived().get(requester.getId());
        if (time == null) return false;
        if (System.currentTimeMillis() - time > allyRequestExpiry) {
            clan.getAllyRequestsReceived().remove(requester.getId());
            requester.getAllyRequestsSent().remove(clan.getId());
            return false;
        }
        return true;
    }

    public ClanWar startWar(Clan attacker, Clan defender) {
        String warId = attacker.getId() + "_vs_" + defender.getId() + "_" + System.currentTimeMillis();
        ClanWar war = new ClanWar(warId, attacker.getId(), defender.getId(), System.currentTimeMillis());
        war.setState(ClanWar.State.ACTIVE);
        attacker.startWar(war);
        defender.startWar(war);
        saveWar(war);
        return war;
    }

    public void endWar(ClanWar war, Clan clan1, Clan clan2) {
        war.setState(ClanWar.State.ENDED);
        war.setEndTime(System.currentTimeMillis());
        if (war.getScore1() > war.getScore2()) {
            war.setWinnerId(war.getClanId1());
        } else if (war.getScore2() > war.getScore1()) {
            war.setWinnerId(war.getClanId2());
        }
        clan1.endWar(war.getEnemyId(clan1));
        clan2.endWar(war.getEnemyId(clan2));
        saveWar(war);
    }

    public List<Clan> getTopClans(int limit) {
        List<Clan> sorted = new ArrayList<>(clansById.values());
        for (Clan clan : sorted) clan.recalculatePower(this);
        sorted.sort((a, b) -> Integer.compare(b.getPower(), a.getPower()));
        if (sorted.size() > limit) sorted = sorted.subList(0, limit);
        return sorted;
    }

    public List<Clan> getTopClansByKills(int limit) {
        List<Clan> sorted = new ArrayList<>(clansById.values());
        sorted.sort((a, b) -> {
            int ka = a.getMembers().stream().mapToInt(u -> { ClanPlayer cp = players.get(u); return cp != null ? cp.getKills() : 0; }).sum();
            int kb = b.getMembers().stream().mapToInt(u -> { ClanPlayer cp = players.get(u); return cp != null ? cp.getKills() : 0; }).sum();
            return Integer.compare(kb, ka);
        });
        if (sorted.size() > limit) sorted = sorted.subList(0, limit);
        return sorted;
    }

    public List<Clan> getTopClansByMembers(int limit) {
        List<Clan> sorted = new ArrayList<>(clansById.values());
        sorted.sort((a, b) -> Integer.compare(b.getMembers().size(), a.getMembers().size()));
        if (sorted.size() > limit) sorted = sorted.subList(0, limit);
        return sorted;
    }

    public void addInvite(Player player, Clan clan) {
        inviteMap.put(player.getUniqueId(), clan.getId());
        clan.addInvite(player.getUniqueId());
    }

    public Clan getInviteClan(UUID uuid) {
        String clanId = inviteMap.get(uuid);
        if (clanId == null) return null;
        return clansById.get(clanId.toLowerCase());
    }

    public void removeInvite(UUID uuid) {
        String clanId = inviteMap.remove(uuid);
        if (clanId != null) {
            Clan clan = clansById.get(clanId.toLowerCase());
            if (clan != null) clan.removeInvite(uuid);
        }
    }

    public Clan getClan(String idOrName) {
        Clan clan = clansById.get(idOrName.toLowerCase());
        if (clan == null) clan = clansByName.get(idOrName.toLowerCase());
        return clan;
    }

    public void joinClan(Player player, Clan clan) {
        UUID uuid = player.getUniqueId();
        ClanPlayer cp = getOrCreatePlayer(uuid);
        cp.setClanId(clan.getId());
        cp.setRole(Role.RECRUIT);
        cp.setJoinDate(System.currentTimeMillis());
        clan.addMember(uuid);
        clan.removeInvite(uuid);
        inviteMap.remove(uuid);
        savePlayer(cp);
        clan.recalculatePower(this);
        saveClan(clan);
        logUpdate(clan, com.usk.clans.update.UpdateType.MEMBER_JOIN, player,
                player.getName() + " entrou no clan.");
    }

    public void kickMember(Clan clan, UUID targetUuid, Player kickedBy) {
        ClanPlayer cp = players.get(targetUuid);
        if (cp == null) return;
        clan.removeMember(targetUuid);
        cp.setClanId(null);
        cp.setRole(Role.RECRUIT);
        savePlayer(cp);
        clan.recalculatePower(this);
        saveClan(clan);
        String name = cp.getUuid().equals(targetUuid) ? targetUuid.toString() : "Desconhecido";
        Player target = org.bukkit.Bukkit.getPlayer(targetUuid);
        if (target != null) name = target.getName();
        logUpdate(clan, com.usk.clans.update.UpdateType.MEMBER_KICK, kickedBy,
                name + " foi expulso do clan por " + (kickedBy != null ? kickedBy.getName() : "desconhecido") + ".");
    }

    public void transferOwnership(Clan clan, UUID newOwnerUuid, Player transferredBy) {
        ClanPlayer oldOwner = players.values().stream()
                .filter(p -> clan.getId().equals(p.getClanId()) && p.getRole() == Role.OWNER).findFirst().orElse(null);
        ClanPlayer newOwner = players.get(newOwnerUuid);
        if (oldOwner != null) { oldOwner.setRole(Role.CO_LEADER); savePlayer(oldOwner); }
        if (newOwner != null) { newOwner.setRole(Role.OWNER); savePlayer(newOwner); }
        String newName = newOwnerUuid.toString();
        Player newP = org.bukkit.Bukkit.getPlayer(newOwnerUuid);
        if (newP != null) newName = newP.getName();
        logUpdate(clan, com.usk.clans.update.UpdateType.LEADER_TRANSFER, transferredBy,
                "Liderança transferida para " + newName + ".");
    }

    public void promoteMember(Clan clan, UUID uuid, Player promotedBy) {
        ClanPlayer cp = players.get(uuid);
        if (cp == null) return;
        Role current = cp.getRole();
        Role newRole = current;
        if (current == Role.RECRUIT) newRole = Role.MEMBER;
        else if (current == Role.MEMBER) newRole = Role.TRUSTED;
        else if (current == Role.TRUSTED) newRole = Role.MODERATOR;
        else if (current == Role.MODERATOR) newRole = Role.CO_LEADER;
        else return;
        cp.setRole(newRole);
        savePlayer(cp);
        String name = getName(uuid);
        logUpdate(clan, com.usk.clans.update.UpdateType.MEMBER_PROMOTE, promotedBy,
                name + " foi promovido para " + newRole.name() + ".");
    }

    public void demoteMember(Clan clan, UUID uuid, Player demotedBy) {
        ClanPlayer cp = players.get(uuid);
        if (cp == null) return;
        Role current = cp.getRole();
        Role newRole = current;
        if (current == Role.CO_LEADER) newRole = Role.MODERATOR;
        else if (current == Role.MODERATOR) newRole = Role.TRUSTED;
        else if (current == Role.TRUSTED) newRole = Role.MEMBER;
        else if (current == Role.MEMBER) newRole = Role.RECRUIT;
        else return;
        cp.setRole(newRole);
        savePlayer(cp);
        String name = getName(uuid);
        logUpdate(clan, com.usk.clans.update.UpdateType.MEMBER_DEMOTE, demotedBy,
                name + " foi rebaixado para " + newRole.name() + ".");
    }

    private String getName(UUID uuid) {
        Player p = org.bukkit.Bukkit.getPlayer(uuid);
        return p != null ? p.getName() : uuid.toString();
    }

    public void deleteClan(Clan clan) {
        clansById.remove(clan.getId().toLowerCase());
        clansByName.remove(clan.getName().toLowerCase());

        for (UUID member : clan.getMembers()) {
            ClanPlayer cp = players.get(member);
            if (cp != null) {
                cp.setClanId(null);
                cp.setRole(Role.RECRUIT);
                savePlayer(cp);
            }
        }

        for (String allyId : clan.getAllies()) {
            Clan ally = clansById.get(allyId.toLowerCase());
            if (ally != null) ally.removeAlly(clan.getId());
        }

        Connection conn = plugin.getDatabaseManager().getConnection();
        try {
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM clans WHERE id=?")) {
                ps.setString(1, clan.getId()); ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM alliances WHERE clan_id_1=? OR clan_id_2=?")) {
                ps.setString(1, clan.getId()); ps.setString(2, clan.getId()); ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM rivalries WHERE clan_id_1=? OR clan_id_2=?")) {
                ps.setString(1, clan.getId()); ps.setString(2, clan.getId()); ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM wars WHERE clan_id_1=? OR clan_id_2=?")) {
                ps.setString(1, clan.getId()); ps.setString(2, clan.getId()); ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM clan_vault WHERE clan_id=?")) {
                ps.setString(1, clan.getId()); ps.executeUpdate();
            }
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public void saveVaultItem(String clanId, int slot, String base64) {
        Connection conn = plugin.getDatabaseManager().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT OR REPLACE INTO clan_vault (clan_id, slot, item) VALUES (?, ?, ?)")) {
            ps.setString(1, clanId); ps.setInt(2, slot); ps.setString(3, base64);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public String getVaultItem(String clanId, int slot) {
        Connection conn = plugin.getDatabaseManager().getConnection();
        try (PreparedStatement ps = conn.prepareStatement("SELECT item FROM clan_vault WHERE clan_id=? AND slot=?")) {
            ps.setString(1, clanId); ps.setInt(2, slot);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getString("item");
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    public void deleteVaultItem(String clanId, int slot) {
        Connection conn = plugin.getDatabaseManager().getConnection();
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM clan_vault WHERE clan_id=? AND slot=?")) {
            ps.setString(1, clanId); ps.setInt(2, slot); ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public void saveAll() {
        Connection conn = plugin.getDatabaseManager().getConnection();
        if (conn == null) return;

        for (Clan clan : clansById.values()) {
            try {
                StringBuilder rolesBuilder = new StringBuilder();
                for (Map.Entry<Integer, String> e : clan.getCustomRoles().entrySet()) {
                    if (rolesBuilder.length() > 0) rolesBuilder.append(";");
                    rolesBuilder.append(e.getKey()).append(":").append(e.getValue());
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT OR REPLACE INTO clans (id, name, tag, description, friendly_fire, bank_balance, level, exp, power, creation_date, has_base, base_world, base_x, base_y, base_z, base_yaw, base_pitch, custom_roles) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
                    ps.setString(1, clan.getId());
                    ps.setString(2, clan.getName());
                    ps.setString(3, clan.getTag());
                    ps.setString(4, clan.getDescription());
                    ps.setBoolean(5, clan.isFriendlyFire());
                    ps.setDouble(6, clan.getBankBalance());
                    ps.setInt(7, clan.getLevel());
                    ps.setInt(8, clan.getExp());
                    ps.setInt(9, clan.getPower());
                    ps.setLong(10, clan.getCreationDate());
                    ps.setBoolean(11, clan.hasBase());
                    ps.setString(12, clan.getBaseWorld());
                    ps.setDouble(13, clan.getBaseX());
                    ps.setDouble(14, clan.getBaseY());
                    ps.setDouble(15, clan.getBaseZ());
                    ps.setFloat(16, clan.getBaseYaw());
                    ps.setFloat(17, clan.getBasePitch());
                    ps.setString(18, rolesBuilder.toString());
                    ps.executeUpdate();
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        for (ClanPlayer cp : players.values()) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT OR REPLACE INTO clan_players (uuid, clan_id, role, custom_role_name, kills, deaths, contributed_exp, join_date) VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
                ps.setString(1, cp.getUuid().toString());
                ps.setString(2, cp.getClanId());
                ps.setString(3, cp.getRole().name());
                ps.setString(4, cp.getCustomRoleName() != null ? cp.getCustomRoleName() : "");
                ps.setInt(5, cp.getKills());
                ps.setInt(6, cp.getDeaths());
                ps.setInt(7, cp.getContributedExp());
                ps.setLong(8, cp.getJoinDate());
                ps.executeUpdate();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    public Collection<Clan> getClans() {
        return clansById.values();
    }

    public long getWarDuration() { return warDuration; }
    public void setWarDuration(long warDuration) { this.warDuration = warDuration; }

    // Clan homes
    public org.bukkit.Location getClanHomeLocation(String clanId, int slot) {
        Clan clan = getClan(clanId);
        if (clan == null) return null;
        return clan.getClanHomeLocation(slot);
    }

    public boolean hasClanHome(String clanId, int slot) {
        Clan clan = getClan(clanId);
        return clan != null && clan.hasClanHome(slot);
    }

    public void setClanHome(String clanId, int slot, org.bukkit.Location location) {
        Clan clan = getClan(clanId);
        if (clan == null) return;
        clan.setClanHome(slot, location.getWorld().getName(), location.getX(), location.getY(), location.getZ(), location.getYaw(), location.getPitch());
        saveClanHome(clan, slot, location);
    }

    public void deleteClanHome(String clanId, int slot) {
        Clan clan = getClan(clanId);
        if (clan == null) return;
        clan.setClanHome(slot, null, 0, 0, 0, 0, 0);
        Connection conn = plugin.getDatabaseManager().getConnection();
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM clan_homes WHERE clan_id=? AND slot=?")) {
            ps.setString(1, clanId);
            ps.setInt(2, slot);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void setUpdateService(com.usk.clans.update.ClanUpdateService updateService) {
        this.updateService = updateService;
    }

    public com.usk.clans.update.ClanUpdateService getUpdateService() {
        return updateService;
    }

    public boolean isUpdateCategoryEnabled(String category) {
        return plugin.getConfig().getBoolean("updates.categories." + category, true);
    }

    public int getMaxUpdateMessages() {
        return plugin.getConfig().getInt("updates.maximum-messages", 8);
    }

    public String getPlayerClanId(UUID uuid) {
        ClanPlayer cp = players.get(uuid);
        return cp != null ? cp.getClanId() : null;
    }

    public boolean isUpdateEnabled() {
        return plugin.getConfig().getBoolean("updates.enabled", true);
    }

    public boolean isShowOnLogin() {
        return plugin.getConfig().getBoolean("updates.show-on-login", true);
    }

    public int getUpdateHistoryCount() {
        return plugin.getConfig().getInt("updates.maximum-messages", 8);
    }

    private void saveClanHome(Clan clan, int slot, org.bukkit.Location location) {
        Connection conn = plugin.getDatabaseManager().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT OR REPLACE INTO clan_homes (clan_id, slot, world, x, y, z, yaw, pitch) VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
            ps.setString(1, clan.getId());
            ps.setInt(2, slot);
            ps.setString(3, location.getWorld().getName());
            ps.setDouble(4, location.getX());
            ps.setDouble(5, location.getY());
            ps.setDouble(6, location.getZ());
            ps.setFloat(7, location.getYaw());
            ps.setFloat(8, location.getPitch());
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}