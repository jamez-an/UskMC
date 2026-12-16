package com.usk.breakin.integration;

import java.util.UUID;

public interface ClanProvider {

    /**
     * Determine the relationship of player2 towards player1's clan.
     * Example: player1 is the beacon owner, player2 is the potential attacker.
     */
    ClanRelationship getRelation(UUID player1, UUID player2);

    boolean hasClan(UUID player);
    
    String getClanName(UUID player);
    
    /**
     * Sets two clans as rivals/enemies when a raid is initiated between neutral clans.
     * @param attackerUuid UUID of the player initiating the raid
     * @param defenderUuid UUID of the beacon owner
     * @return true if rivalry was set, false otherwise
     */
    boolean setRivalryOnRaid(UUID attackerUuid, UUID defenderUuid);
}
