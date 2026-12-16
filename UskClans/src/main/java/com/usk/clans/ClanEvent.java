package com.usk.clans;

import java.util.*;

public class ClanEvent {

    private final String id;
    private final String clanId;
    private EventType type;
    private String name;
    private String description;
    private EventState state;
    private int maxParticipants;
    private int rewardExp;
    private double rewardMoney;
    private final long createdAt;
    private long startTime;
    private long endTime;
    private final Set<UUID> participants;
    private final Map<UUID, Integer> scores;
    private final Map<UUID, Long> joinTimes;

    public enum EventState {
        CREATED, ACTIVE, ENDED
    }

    public ClanEvent(String id, String clanId, EventType type, String name) {
        this.id = id;
        this.clanId = clanId;
        this.type = type;
        this.name = name;
        this.description = "";
        this.state = EventState.CREATED;
        this.maxParticipants = 50;
        this.rewardExp = 100;
        this.rewardMoney = 0;
        this.createdAt = System.currentTimeMillis();
        this.participants = new HashSet<>();
        this.scores = new HashMap<>();
        this.joinTimes = new HashMap<>();
    }

    public String getId() { return id; }
    public String getClanId() { return clanId; }
    public EventType getType() { return type; }
    public void setType(EventType type) { this.type = type; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public EventState getState() { return state; }
    public void setState(EventState state) { this.state = state; }
    public int getMaxParticipants() { return maxParticipants; }
    public void setMaxParticipants(int maxParticipants) { this.maxParticipants = maxParticipants; }
    public int getRewardExp() { return rewardExp; }
    public void setRewardExp(int rewardExp) { this.rewardExp = rewardExp; }
    public double getRewardMoney() { return rewardMoney; }
    public void setRewardMoney(double rewardMoney) { this.rewardMoney = rewardMoney; }
    public long getCreatedAt() { return createdAt; }
    public long getStartTime() { return startTime; }
    public void setStartTime(long startTime) { this.startTime = startTime; }
    public long getEndTime() { return endTime; }
    public void setEndTime(long endTime) { this.endTime = endTime; }

    public Set<UUID> getParticipants() { return participants; }
    public void addParticipant(UUID uuid) {
        participants.add(uuid);
        scores.put(uuid, 0);
        joinTimes.put(uuid, System.currentTimeMillis());
    }
    public void removeParticipant(UUID uuid) {
        participants.remove(uuid);
        scores.remove(uuid);
        joinTimes.remove(uuid);
    }
    public boolean isParticipant(UUID uuid) { return participants.contains(uuid); }
    public int getParticipantCount() { return participants.size(); }

    public Map<UUID, Integer> getScores() { return scores; }
    public int getScore(UUID uuid) { return scores.getOrDefault(uuid, 0); }
    public void addScore(UUID uuid, int points) {
        scores.merge(uuid, points, Integer::sum);
    }
    public void setScore(UUID uuid, int score) { scores.put(uuid, score); }

    public Map<UUID, Long> getJoinTimes() { return joinTimes; }

    public List<Map.Entry<UUID, Integer>> getRanking() {
        List<Map.Entry<UUID, Integer>> ranking = new ArrayList<>(scores.entrySet());
        ranking.sort(Map.Entry.<UUID, Integer>comparingByValue().reversed());
        return ranking;
    }

    public UUID getWinner() {
        List<Map.Entry<UUID, Integer>> ranking = getRanking();
        return ranking.isEmpty() ? null : ranking.get(0).getKey();
    }

    public String getDuration() {
        if (startTime == 0) return "Não iniciado";
        long end = endTime > 0 ? endTime : System.currentTimeMillis();
        long diff = end - startTime;
        long mins = diff / 60000;
        long secs = (diff % 60000) / 1000;
        return mins + "m " + secs + "s";
    }

    public String getStateDisplay() {
        switch (state) {
            case CREATED: return "CRIADO";
            case ACTIVE: return "ATIVO";
            case ENDED: return "ENCERRADO";
            default: return state.name();
        }
    }
}