package com.usk.clans.api;

import com.usk.clans.Clan;
import com.usk.clans.ClanPlayer;
import com.usk.clans.Role;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Public API for UskClans.
 * Obtain via Bukkit.getServicesManager().load(ClanService.class).
 */
public interface ClanService {

    Clan getClan(String clanIdOrName);

    Clan getClanByPlayer(UUID playerUuid);

    Clan getClanByPlayer(Player player);

    ClanPlayer getClanPlayer(UUID playerUuid);

    ClanPlayer getClanPlayer(Player player);

    boolean isInClan(Player player);

    boolean isInClan(UUID playerUuid);

    boolean isSameClan(Player a, Player b);

    boolean areAllies(Player a, Player b);

    boolean areEnemies(Player a, Player b);

    boolean isAtWar(Player a, Player b);

    boolean isAtWar(String clanId1, String clanId2);

    Role getPlayerRole(Player player);

    Clan createClan(String name, String tag, Player owner);

    boolean deleteClan(String clanId);

    boolean addMember(String clanId, Player player);

    boolean removeMember(String clanId, UUID playerUuid);

    boolean transferOwnership(String clanId, UUID newOwnerUuid);

    boolean promoteMember(String clanId, UUID playerUuid);

    boolean demoteMember(String clanId, UUID playerUuid);

    boolean deposit(String clanId, double amount);

    boolean withdraw(String clanId, double amount);

    List<Player> getOnlineMembers(String clanId);

    Collection<Clan> getAllClans();

    boolean hasClanHome(String clanId, int slot);

    Location getClanHomeLocation(String clanId, int slot);

    void setClanHome(String clanId, int slot, Location location);

    void deleteClanHome(String clanId, int slot);

    boolean isAlly(String clanId1, String clanId2);

    boolean isRival(String clanId1, String clanId2);

    List<Clan> getTopClans(int limit);
}
