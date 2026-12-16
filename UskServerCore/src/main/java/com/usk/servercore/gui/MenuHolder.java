package com.usk.servercore.gui;

import com.usk.servercore.UskServerCore;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public class MenuHolder implements InventoryHolder {

    private final UskServerCore plugin;
    private final String menuId;
    private final UUID targetUuid;
    private Inventory inventory;

    public MenuHolder(UskServerCore plugin, String menuId) {
        this(plugin, menuId, null);
    }

    public MenuHolder(UskServerCore plugin, String menuId, UUID targetUuid) {
        this.plugin = plugin;
        this.menuId = menuId;
        this.targetUuid = targetUuid;
    }

    @Override
    @NotNull
    public Inventory getInventory() {
        return inventory;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    public String getMenuId() {
        return menuId;
    }

    public UUID getTargetUuid() {
        return targetUuid;
    }

    public UskServerCore getPlugin() {
        return plugin;
    }
}