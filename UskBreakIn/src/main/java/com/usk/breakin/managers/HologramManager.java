package com.usk.breakin.managers;

import com.usk.breakin.domain.Beacon;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.TextDisplay;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class HologramManager {

    private final Map<UUID, TextDisplay> beaconHolograms = new HashMap<>();

    public void createOrUpdateHologram(Beacon beacon) {
        TextDisplay display = beaconHolograms.get(beacon.getId());

        if (display == null || !display.isValid()) {
            Location loc = beacon.getLocation().clone().add(0.5, 2.0, 0.5);
            if (!loc.isChunkLoaded()) return;

            display = (TextDisplay) loc.getWorld().spawnEntity(loc, EntityType.TEXT_DISPLAY);
            display.setBillboard(Display.Billboard.CENTER);
            display.setDefaultBackground(false);
            display.setShadowed(true);
            
            beaconHolograms.put(beacon.getId(), display);
        }

        String text = "§b§lProtection Beacon\n" +
                "§7Level: §e" + beacon.getLevel();
        
        display.setText(text);
    }

    public void removeHologram(UUID beaconId) {
        TextDisplay display = beaconHolograms.remove(beaconId);
        if (display != null && display.isValid()) {
            display.remove();
        }
    }

    public void clearAll() {
        for (TextDisplay display : beaconHolograms.values()) {
            if (display != null && display.isValid()) {
                display.remove();
            }
        }
        beaconHolograms.clear();
    }
}
