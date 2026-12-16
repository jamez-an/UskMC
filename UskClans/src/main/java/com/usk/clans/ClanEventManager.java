package com.usk.clans;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;

public class ClanEventManager {

    private final UskClans plugin;
    private final Map<String, ClanEvent> events;
    private final Map<String, String> eventClanMap;

    public ClanEventManager(UskClans plugin) {
        this.plugin = plugin;
        this.events = new HashMap<>();
        this.eventClanMap = new HashMap<>();
    }

    public void loadAll() {
        Connection conn = plugin.getDatabaseManager().getConnection();
        if (conn == null) return;

        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT * FROM clan_events WHERE state != 'ENDED'");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ClanEvent event = new ClanEvent(
                        rs.getString("id"),
                        rs.getString("clan_id"),
                        EventType.valueOf(rs.getString("type")),
                        rs.getString("name")
                );
                event.setDescription(rs.getString("description") != null ? rs.getString("description") : "");
                event.setState(ClanEvent.EventState.valueOf(rs.getString("state")));
                event.setMaxParticipants(rs.getInt("max_participants"));
                event.setRewardExp(rs.getInt("reward_exp"));
                event.setRewardMoney(rs.getDouble("reward_money"));
                event.setStartTime(rs.getLong("start_time"));
                event.setEndTime(rs.getLong("end_time"));
                events.put(event.getId(), event);
                eventClanMap.put(event.getId(), event.getClanId());
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        // Load participants for loaded events
        for (ClanEvent event : events.values()) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT * FROM clan_event_participants WHERE event_id = ?")) {
                ps.setString(1, event.getId());
                ResultSet rs = ps.executeQuery();
                while (rs.next()) {
                    UUID uuid = UUID.fromString(rs.getString("uuid"));
                    int score = rs.getInt("score");
                    event.getParticipants().add(uuid);
                    event.setScore(uuid, score);
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        plugin.getLogger().info("Loaded " + events.size() + " events.");
    }

    public ClanEvent createEvent(Clan clan, EventType type, String name) {
        String id = clan.getId() + "_" + type.name() + "_" + System.currentTimeMillis();
        ClanEvent event = new ClanEvent(id, clan.getId(), type, name);
        events.put(id, event);
        eventClanMap.put(id, clan.getId());
        saveEvent(event);
        return event;
    }

    public boolean startEvent(ClanEvent event) {
        if (event.getState() != ClanEvent.EventState.CREATED) return false;
        if (event.getParticipants().isEmpty()) return false;

        event.setState(ClanEvent.EventState.ACTIVE);
        event.setStartTime(System.currentTimeMillis());
        saveEvent(event);

        Clan clan = plugin.getClanManager().getClan(event.getClanId());
        String clanName = clan != null ? clan.getName() : "Desconhecido";

        for (UUID uuid : event.getParticipants()) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null) {
                p.sendMessage("§a[Evento] O evento '" + event.getName() + "' do clan " + clanName + " começou!");
            }
        }
        return true;
    }

    public boolean endEvent(ClanEvent event) {
        if (event.getState() != ClanEvent.EventState.ACTIVE) return false;

        event.setState(ClanEvent.EventState.ENDED);
        event.setEndTime(System.currentTimeMillis());
        saveEvent(event);

        Clan clan = plugin.getClanManager().getClan(event.getClanId());
        if (clan == null) return true;

        distributeRewards(event, clan);
        return true;
    }

    private void distributeRewards(ClanEvent event, Clan clan) {
        List<Map.Entry<UUID, Integer>> ranking = event.getRanking();
        if (ranking.isEmpty()) {
            for (UUID uuid : event.getParticipants()) {
                notifyParticipant(uuid, "§a[Evento] O evento '" + event.getName() + "' terminou! Nenhum vencedor.");
            }
            return;
        }

        String[] positions = {"1º Lugar", "2º Lugar", "3º Lugar"};
        int[] expRewards = {event.getRewardExp(), event.getRewardExp() / 2, event.getRewardExp() / 3};
        double[] moneyRewards = {event.getRewardMoney(), event.getRewardMoney() / 2, event.getRewardMoney() / 3};

        for (int i = 0; i < Math.min(3, ranking.size()); i++) {
            Map.Entry<UUID, Integer> entry = ranking.get(i);
            UUID uuid = entry.getKey();
            int score = entry.getValue();
            int exp = expRewards[i];
            double money = moneyRewards[i];

            ClanPlayer cp = plugin.getClanManager().getPlayer(uuid);
            if (cp != null) {
                cp.addContributedExp(exp);
                plugin.getClanManager().savePlayer(cp);
            }

            if (plugin.getVaultManager().getEconomy() != null && money > 0) {
                plugin.getVaultManager().getEconomy().depositPlayer(Bukkit.getOfflinePlayer(uuid), money);
            }

            Player p = Bukkit.getPlayer(uuid);
            if (p != null) {
                p.sendMessage("§6[Evento] §aVocê ficou em " + positions[i] + " no evento '" + event.getName() + "'!");
                p.sendMessage("§7Pontos: §f" + score + " §7| EXP: §f+" + exp + " §7| Dinheiro: §f$" + String.format("%.0f", money));
            }
        }

        // Notify other participants
        for (UUID uuid : event.getParticipants()) {
            if (event.getRanking().stream().limit(3).noneMatch(e -> e.getKey().equals(uuid))) {
                Player p = Bukkit.getPlayer(uuid);
                if (p != null) {
                    p.sendMessage("§a[Evento] O evento '" + event.getName() + "' terminou! Você não ficou no top 3.");
                }
            }
        }

        // Add exp to clan for the event
        clan.addExp(event.getRewardExp() / 2);
        clan.recalculatePower(plugin.getClanManager());
        plugin.getClanManager().saveClan(clan);
    }

    public boolean joinEvent(ClanEvent event, UUID uuid) {
        if (event.getState() != ClanEvent.EventState.CREATED) return false;
        if (event.isParticipant(uuid)) return false;
        if (event.getParticipants().size() >= event.getMaxParticipants()) return false;

        event.addParticipant(uuid);
        saveParticipant(event.getId(), uuid, 0);

        Player p = Bukkit.getPlayer(uuid);
        if (p != null) {
            p.sendMessage("§a[Evento] Você entrou no evento '" + event.getName() + "'!");
            p.sendMessage("§7" + event.getParticipantCount() + "/" + event.getMaxParticipants() + " participantes");
        }
        return true;
    }

    public boolean leaveEvent(ClanEvent event, UUID uuid) {
        if (event.getState() != ClanEvent.EventState.CREATED) return false;
        if (!event.isParticipant(uuid)) return false;

        event.removeParticipant(uuid);
        deleteParticipant(event.getId(), uuid);

        Player p = Bukkit.getPlayer(uuid);
        if (p != null) {
            p.sendMessage("§eVocê saiu do evento '" + event.getName() + "'.");
        }
        return true;
    }

    public void addEventScore(ClanEvent event, UUID uuid, int points) {
        if (event.getState() != ClanEvent.EventState.ACTIVE) return;
        event.addScore(uuid, points);
        saveParticipant(event.getId(), uuid, event.getScore(uuid));
    }

    public List<ClanEvent> getEventsByClan(String clanId) {
        List<ClanEvent> result = new ArrayList<>();
        for (ClanEvent event : events.values()) {
            if (event.getClanId().equalsIgnoreCase(clanId)) {
                result.add(event);
            }
        }
        return result;
    }

    public ClanEvent getEvent(String eventId) {
        return events.get(eventId);
    }

    public Collection<ClanEvent> getAllEvents() {
        return events.values();
    }

    public void deleteEvent(ClanEvent event) {
        events.remove(event.getId());
        eventClanMap.remove(event.getId());
        Connection conn = plugin.getDatabaseManager().getConnection();
        try {
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM clan_event_participants WHERE event_id=?")) {
                ps.setString(1, event.getId()); ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM clan_events WHERE id=?")) {
                ps.setString(1, event.getId()); ps.executeUpdate();
            }
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public void saveEvent(ClanEvent event) {
        Connection conn = plugin.getDatabaseManager().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT OR REPLACE INTO clan_events (id, clan_id, type, name, description, state, max_participants, reward_exp, reward_money, created_at, start_time, end_time) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            ps.setString(1, event.getId());
            ps.setString(2, event.getClanId());
            ps.setString(3, event.getType().name());
            ps.setString(4, event.getName());
            ps.setString(5, event.getDescription());
            ps.setString(6, event.getState().name());
            ps.setInt(7, event.getMaxParticipants());
            ps.setInt(8, event.getRewardExp());
            ps.setDouble(9, event.getRewardMoney());
            ps.setLong(10, event.getCreatedAt());
            ps.setLong(11, event.getStartTime());
            ps.setLong(12, event.getEndTime());
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private void saveParticipant(String eventId, UUID uuid, int score) {
        Connection conn = plugin.getDatabaseManager().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT OR REPLACE INTO clan_event_participants (event_id, uuid, score) VALUES (?, ?, ?)")) {
            ps.setString(1, eventId);
            ps.setString(2, uuid.toString());
            ps.setInt(3, score);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private void deleteParticipant(String eventId, UUID uuid) {
        Connection conn = plugin.getDatabaseManager().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(
                "DELETE FROM clan_event_participants WHERE event_id=? AND uuid=?")) {
            ps.setString(1, eventId);
            ps.setString(2, uuid.toString());
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private void notifyParticipant(UUID uuid, String message) {
        Player p = Bukkit.getPlayer(uuid);
        if (p != null) p.sendMessage(message);
    }
}