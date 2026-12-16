package com.usk.homes.api;

import com.usk.homes.Home;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;

/**
 * Public API for UskHomes.
 * Obtain via Bukkit.getServicesManager().load(HomeService.class).
 */
public interface HomeService {

    Map<String, Home> getHomes(Player player);

    Map<String, Home> getHomes(UUID playerUuid);

    Home getHome(Player player, String name);

    Home getHome(UUID playerUuid, String name);

    boolean setHome(Player player, String name, Location location);

    boolean deleteHome(Player player, String name);

    boolean deleteHome(UUID playerUuid, String name);

    boolean renameHome(Player player, String oldName, String newName);

    boolean canCreateHome(Player player);

    int getHomeLimit(Player player);

    int getHomeCount(Player player);

    void teleportHome(Player player, String name, int delaySeconds);

    void teleportToLocation(Player player, Location location, int delaySeconds);
}
