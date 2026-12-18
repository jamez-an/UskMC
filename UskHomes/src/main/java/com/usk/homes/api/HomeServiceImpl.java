package com.usk.homes.api;

import com.usk.homes.Home;
import com.usk.homes.HomeManager;
import com.usk.homes.TeleportManager;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.Map;
import java.util.UUID;

public class HomeServiceImpl implements HomeService {

    private final HomeManager homeManager;
    private final TeleportManager teleportManager;

    public HomeServiceImpl(HomeManager homeManager, TeleportManager teleportManager) {
        this.homeManager = homeManager;
        this.teleportManager = teleportManager;
    }

    @Override
    public Map<String, Home> getHomes(Player player) {
        return getHomes(player.getUniqueId());
    }

    @Override
    public Map<String, Home> getHomes(UUID playerUuid) {
        return Collections.unmodifiableMap(homeManager.getPlayerHomes(playerUuid));
    }

    @Override
    public Home getHome(Player player, String name) {
        return homeManager.getHome(player.getUniqueId(), name);
    }

    @Override
    public Home getHome(UUID playerUuid, String name) {
        return homeManager.getHome(playerUuid, name);
    }

    @Override
    public boolean setHome(Player player, String name, Location location) {
        if (!HomeManager.nomeValido(name)) return false;
        boolean existe = homeManager.getHome(player.getUniqueId(), name) != null;
        if (!existe && !canCreateHome(player)) return false;
        homeManager.setHome(player.getUniqueId(), name, location);
        return true;
    }

    @Override
    public boolean deleteHome(Player player, String name) {
        return deleteHome(player.getUniqueId(), name);
    }

    @Override
    public boolean deleteHome(UUID playerUuid, String name) {
        Home home = homeManager.getHome(playerUuid, name);
        if (home == null) return false;
        homeManager.deleteHome(playerUuid, name);
        return true;
    }

    @Override
    public boolean renameHome(Player player, String oldName, String newName) {
        if (!HomeManager.nomeValido(newName)) return false;
        return homeManager.renameHome(player.getUniqueId(), oldName, newName);
    }

    @Override
    public boolean canCreateHome(Player player) {
        return getHomeCount(player) < getHomeLimit(player);
    }

    @Override
    public int getHomeLimit(Player player) {
        return homeManager.getMaxHomes(player);
    }

    @Override
    public int getHomeCount(Player player) {
        return homeManager.getPlayerHomes(player.getUniqueId()).size();
    }

    @Override
    public void teleportHome(Player player, String name, int delaySeconds) {
        Home home = homeManager.getHome(player.getUniqueId(), name);
        if (home == null) return;
        Location loc = home.getLocation();
        if (loc == null) return;
        teleportManager.teleportWithDelay(player, loc, delaySeconds);
    }

    @Override
    public void teleportToLocation(Player player, Location location, int delaySeconds) {
        teleportManager.teleportWithDelay(player, location, delaySeconds);
    }
}
