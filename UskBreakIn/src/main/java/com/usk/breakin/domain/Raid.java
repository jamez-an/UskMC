package com.usk.breakin.domain;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class Raid {

    private UUID id;
    private UUID beaconId;
    private RaidState state;
    private RaidType type;
    private long startTime;
    private long endTime;
    
    private Map<UUID, ParticipantRole> participants;

    public Raid(UUID id, UUID beaconId, RaidState state, RaidType type, long startTime) {
        this.id = id;
        this.beaconId = beaconId;
        this.state = state;
        this.type = type;
        this.startTime = startTime;
        this.participants = new HashMap<>();
    }

    public UUID getId() {
        return id;
    }

    public UUID getBeaconId() {
        return beaconId;
    }

    public RaidState getState() {
        return state;
    }

    public void setState(RaidState state) {
        this.state = state;
    }

    public RaidType getType() {
        return type;
    }

    public long getStartTime() {
        return startTime;
    }

    public long getEndTime() {
        return endTime;
    }

    public void setEndTime(long endTime) {
        this.endTime = endTime;
    }

    public Map<UUID, ParticipantRole> getParticipants() {
        return participants;
    }

    public void addParticipant(UUID uuid, ParticipantRole role) {
        this.participants.put(uuid, role);
    }
}
