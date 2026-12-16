package com.usk.clans;

public class ClanWar {

    public enum State { PENDING, ACTIVE, ENDED }

    private final String id;
    private final String clanId1;
    private final String clanId2;
    private State state;
    private int score1;
    private int score2;
    private final long startTime;
    private long endTime;
    private String winnerId;

    public ClanWar(String id, String clanId1, String clanId2, long startTime) {
        this.id = id;
        this.clanId1 = clanId1;
        this.clanId2 = clanId2;
        this.state = State.PENDING;
        this.score1 = 0;
        this.score2 = 0;
        this.startTime = startTime;
    }

    public String getId() { return id; }
    public String getClanId1() { return clanId1; }
    public String getClanId2() { return clanId2; }
    public State getState() { return state; }
    public void setState(State state) { this.state = state; }
    public int getScore1() { return score1; }
    public int getScore2() { return score2; }
    public void addScore(String clanId) {
        if (clanId.equalsIgnoreCase(clanId1)) score1++;
        else if (clanId.equalsIgnoreCase(clanId2)) score2++;
    }
    public long getStartTime() { return startTime; }
    public long getEndTime() { return endTime; }
    public void setEndTime(long endTime) { this.endTime = endTime; }
    public String getWinnerId() { return winnerId; }
    public void setWinnerId(String winnerId) { this.winnerId = winnerId; }

    public String getEnemyId(Clan clan) {
        if (clan.getId().equalsIgnoreCase(clanId1)) return clanId2;
        return clanId1;
    }

    public int getScore(Clan clan) {
        if (clan.getId().equalsIgnoreCase(clanId1)) return score1;
        return score2;
    }

    public String getStatus() {
        if (state == State.PENDING) return "PENDENTE";
        if (state == State.ACTIVE) return "ATIVA";
        return "ENCERRADA";
    }
}