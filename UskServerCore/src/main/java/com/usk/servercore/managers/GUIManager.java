package com.usk.servercore.managers;

import com.usk.servercore.UskServerCore;
import com.usk.servercore.gui.*;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class GUIManager {

    private final UskServerCore plugin;
    private final Map<UUID, String> openMenus = new HashMap<>();

    public GUIManager(UskServerCore plugin) {
        this.plugin = plugin;
    }

    public void openMainMenu(Player player) {
        new MainMenuGUI(plugin).open(player);
    }

    public void openPlayerListMenu(Player player) {
        new PlayerListGUI(plugin).open(player);
    }

    public void openPlayerListTP(Player player) {
        new PlayerListGUI(plugin, "tp").open(player);
    }

    public void openPlayerListTPHere(Player player) {
        new PlayerListGUI(plugin, "tphere").open(player);
    }

    public void openPlayerListPunish(Player player) {
        new PlayerListGUI(plugin, "punish").open(player);
    }

    public void openPlayerListInvSee(Player player) {
        new PlayerListGUI(plugin, "invsee").open(player);
    }

    public void openPlayerListEnderChest(Player player) {
        new PlayerListGUI(plugin, "enderchest").open(player);
    }

    public void openServerSettingsMenu(Player player) {
        new ServerSettingsGUI(plugin).open(player);
    }

    public void openGamemodeMenu(Player player) {
        new GamemodeGUI(plugin).open(player);
    }

    public void openPlayerActionMenu(Player player, UUID targetUuid) {
        new PlayerActionGUI(plugin, targetUuid).open(player);
    }

    public void openVanishMenu(Player player) {
        new VanishGUI(plugin).open(player);
    }

    public void openPunishmentMenu(Player player, UUID targetUuid) {
        new PunishmentGUI(plugin, targetUuid).open(player);
    }

    public void registerOpenMenu(UUID uuid, String menuId) {
        openMenus.put(uuid, menuId);
    }

    public void unregisterOpenMenu(UUID uuid) {
        openMenus.remove(uuid);
    }

    public String getOpenMenu(UUID uuid) {
        return openMenus.get(uuid);
    }
}
