package com.usk.breakin.gui;

import com.usk.breakin.domain.Beacon;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public class BeaconMenuHolder implements InventoryHolder {
    private final Beacon beacon;
    private Inventory inventory;

    public BeaconMenuHolder(Beacon beacon) {
        this.beacon = beacon;
    }

    public Beacon getBeacon() {
        return beacon;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
