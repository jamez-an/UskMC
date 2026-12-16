package com.usk.clans.update;

import java.util.UUID;

public class ClanUpdate {

    private final long id;
    private final String clanId;
    private final UpdateType type;
    private final UUID playerUuid;
    private final String playerName;
    private final String description;
    private final long timestamp;
    private final String extraData;

    public ClanUpdate(long id, String clanId, UpdateType type, UUID playerUuid, String playerName,
                      String description, long timestamp, String extraData) {
        this.id = id;
        this.clanId = clanId;
        this.type = type;
        this.playerUuid = playerUuid;
        this.playerName = playerName;
        this.description = description;
        this.timestamp = timestamp;
        this.extraData = extraData;
    }

    public long getId() { return id; }
    public String getClanId() { return clanId; }
    public UpdateType getType() { return type; }
    public UUID getPlayerUuid() { return playerUuid; }
    public String getPlayerName() { return playerName; }
    public String getDescription() { return description; }
    public long getTimestamp() { return timestamp; }
    public String getExtraData() { return extraData; }
}
