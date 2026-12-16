package com.usk.clans.api;

import com.usk.clans.*;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

public class ClanServiceImpl implements ClanService {

    private final ClanManager manager;

    public ClanServiceImpl(ClanManager manager) {
        this.manager = manager;
    }

    @Override
    public Clan getClan(String clanIdOrName) {
        return manager.getClan(clanIdOrName);
    }

    @Override
    public Clan getClanByPlayer(UUID playerUuid) {
        ClanPlayer cp = manager.getPlayer(playerUuid);
        if (cp == null || cp.getClanId() == null) return null;
        return manager.getClan(cp.getClanId());
    }

    @Override
    public Clan getClanByPlayer(Player player) {
        return getClanByPlayer(player.getUniqueId());
    }

    @Override
    public ClanPlayer getClanPlayer(UUID playerUuid) {
        return manager.getOrCreatePlayer(playerUuid);
    }

    @Override
    public ClanPlayer getClanPlayer(Player player) {
        return getClanPlayer(player.getUniqueId());
    }

    @Override
    public boolean isInClan(Player player) {
        return isInClan(player.getUniqueId());
    }

    @Override
    public boolean isInClan(UUID playerUuid) {
        ClanPlayer cp = manager.getPlayer(playerUuid);
        return cp != null && cp.getClanId() != null;
    }

    @Override
    public boolean isSameClan(Player a, Player b) {
        ClanPlayer ca = manager.getPlayer(a.getUniqueId());
        ClanPlayer cb = manager.getPlayer(b.getUniqueId());
        if (ca == null || cb == null) return false;
        return ca.getClanId() != null && ca.getClanId().equals(cb.getClanId());
    }

    @Override
    public boolean areAllies(Player a, Player b) {
        Clan ca = getClanByPlayer(a);
        Clan cb = getClanByPlayer(b);
        if (ca == null || cb == null) return false;
        return ca.isAlly(cb.getId());
    }

    @Override
    public boolean areEnemies(Player a, Player b) {
        Clan ca = getClanByPlayer(a);
        Clan cb = getClanByPlayer(b);
        if (ca == null || cb == null) return false;
        return ca.isRival(cb.getId());
    }

    @Override
    public boolean isAtWar(Player a, Player b) {
        Clan ca = getClanByPlayer(a);
        Clan cb = getClanByPlayer(b);
        if (ca == null || cb == null) return false;
        return ca.isAtWarWith(cb.getId());
    }

    @Override
    public boolean isAtWar(String clanId1, String clanId2) {
        Clan c1 = manager.getClan(clanId1);
        Clan c2 = manager.getClan(clanId2);
        if (c1 == null || c2 == null) return false;
        return c1.isAtWarWith(c2.getId());
    }

    @Override
    public Role getPlayerRole(Player player) {
        ClanPlayer cp = manager.getPlayer(player.getUniqueId());
        return cp != null ? cp.getRole() : null;
    }

    @Override
    public Clan createClan(String name, String tag, Player owner) {
        return manager.createClan(name, tag, owner.getUniqueId());
    }

    @Override
    public boolean deleteClan(String clanId) {
        Clan clan = manager.getClan(clanId);
        if (clan == null) return false;
        manager.deleteClan(clan);
        return true;
    }

    @Override
    public boolean addMember(String clanId, Player player) {
        Clan clan = manager.getClan(clanId);
        if (clan == null) return false;
        ClanPlayer cp = manager.getOrCreatePlayer(player.getUniqueId());
        if (cp.getClanId() != null) return false;
        cp.setClanId(clanId);
        cp.setRole(Role.RECRUIT);
        clan.addMember(player.getUniqueId());
        manager.savePlayer(cp);
        manager.saveClan(clan);
        return true;
    }

    @Override
    public boolean removeMember(String clanId, UUID playerUuid) {
        manager.kickMember(manager.getClan(clanId), playerUuid, null);
        return true;
    }

    @Override
    public boolean transferOwnership(String clanId, UUID newOwnerUuid) {
        manager.transferOwnership(manager.getClan(clanId), newOwnerUuid, null);
        return true;
    }

    @Override
    public boolean promoteMember(String clanId, UUID playerUuid) {
        manager.promoteMember(manager.getClan(clanId), playerUuid, null);
        return true;
    }

    @Override
    public boolean demoteMember(String clanId, UUID playerUuid) {
        manager.demoteMember(manager.getClan(clanId), playerUuid, null);
        return true;
    }

    @Override
    public boolean deposit(String clanId, double amount) {
        Clan clan = manager.getClan(clanId);
        if (clan == null) return false;
        clan.deposit(amount);
        manager.saveClan(clan);
        return true;
    }

    @Override
    public boolean withdraw(String clanId, double amount) {
        Clan clan = manager.getClan(clanId);
        if (clan == null) return false;
        boolean ok = clan.withdraw(amount);
        if (ok) manager.saveClan(clan);
        return ok;
    }

    @Override
    public List<Player> getOnlineMembers(String clanId) {
        Clan clan = manager.getClan(clanId);
        if (clan == null) return List.of();
        return clan.getOnlineMembers(manager);
    }

    @Override
    public Collection<Clan> getAllClans() {
        return List.copyOf(manager.getClans());
    }

    @Override
    public boolean hasClanHome(String clanId, int slot) {
        return manager.hasClanHome(clanId, slot);
    }

    @Override
    public Location getClanHomeLocation(String clanId, int slot) {
        return manager.getClanHomeLocation(clanId, slot);
    }

    @Override
    public void setClanHome(String clanId, int slot, Location location) {
        manager.setClanHome(clanId, slot, location);
    }

    @Override
    public void deleteClanHome(String clanId, int slot) {
        manager.deleteClanHome(clanId, slot);
    }

    @Override
    public boolean isAlly(String clanId1, String clanId2) {
        Clan c1 = manager.getClan(clanId1);
        return c1 != null && c1.isAlly(clanId2);
    }

    @Override
    public boolean isRival(String clanId1, String clanId2) {
        Clan c1 = manager.getClan(clanId1);
        return c1 != null && c1.isRival(clanId2);
    }

    @Override
    public List<Clan> getTopClans(int limit) {
        return manager.getTopClans(limit);
    }
}
