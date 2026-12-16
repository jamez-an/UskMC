package com.usk.breakin.integration;

import com.usk.clans.Clan;
import com.usk.clans.api.ClanService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;

public class UskClansProvider implements ClanProvider {

    private final ClanService clanService;

    public UskClansProvider() {
        this.clanService = Bukkit.getServicesManager().load(ClanService.class);
    }

    @Override
    public ClanRelationship getRelation(UUID player1, UUID player2) {
        if (clanService == null) return ClanRelationship.NO_CLAN;
        Clan c1 = clanService.getClanByPlayer(player1);
        Clan c2 = clanService.getClanByPlayer(player2);
        if (c1 == null || c2 == null) return ClanRelationship.NO_CLAN;
        if (c1.getId().equals(c2.getId())) {
            Player p1 = Bukkit.getPlayer(player1);
            if (p1 != null && clanService.getPlayerRole(p1) == com.usk.clans.Role.OWNER) {
                return ClanRelationship.OWNER;
            }
            return ClanRelationship.MEMBER;
        }
        if (clanService.isAlly(c1.getId(), c2.getId())) return ClanRelationship.ALLY;
        if (clanService.isRival(c1.getId(), c2.getId())) return ClanRelationship.ENEMY;
        return ClanRelationship.NEUTRAL;
    }

    @Override
    public boolean hasClan(UUID player) {
        return clanService != null && clanService.getClanByPlayer(player) != null;
    }

    @Override
    public String getClanName(UUID player) {
        if (clanService == null) return "";
        Clan c = clanService.getClanByPlayer(player);
        if (c == null) return "";
        return c.getName();
    }

    @Override
    public boolean setRivalryOnRaid(UUID attackerUuid, UUID defenderUuid) {
        if (clanService == null) return false;
        Clan c1 = clanService.getClanByPlayer(attackerUuid);
        Clan c2 = clanService.getClanByPlayer(defenderUuid);
        if (c1 == null || c2 == null || c1.getId().equals(c2.getId())) return false;
        if (clanService.isRival(c1.getId(), c2.getId())) return false;
        if (clanService.isAlly(c1.getId(), c2.getId())) return false;
        c1.addRivalry(c2.getId());
        c2.addRivalry(c1.getId());
        return true;
    }
}
