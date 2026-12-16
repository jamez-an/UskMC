package com.usk.breakin.gui;

import com.usk.breakin.domain.Beacon;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public class RaidEntryHolder implements InventoryHolder {

    private final Beacon beacon;
    private Inventory inventory;

    public RaidEntryHolder(Beacon beacon) {
        this.beacon = beacon;
    }

    public Beacon getBeacon() {
        return beacon;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }
}
