package com.usk.breakin.integration;

import java.util.UUID;

public class DummyClanProvider implements ClanProvider {

    @Override
    public ClanRelationship getRelation(UUID player1, UUID player2) {
        return ClanRelationship.NO_CLAN;
    }

    @Override
    public boolean hasClan(UUID player) {
        return false;
    }

    @Override
    public String getClanName(UUID player) {
        return "";
    }

    @Override
    public boolean setRivalryOnRaid(UUID attackerUuid, UUID defenderUuid) {
        return false;
    }
}
