package com.usk.mechanics.listener;

import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.util.Vector;

public class NoSpreadListener implements Listener {

    @EventHandler(priority = EventPriority.LOWEST)
    public void onProjectileLaunch(ProjectileLaunchEvent event) {
        Projectile proj = event.getEntity();
        if (!(proj.getShooter() instanceof Player player)) return;

        Vector exact = player.getEyeLocation().getDirection().normalize();
        double speed = proj.getVelocity().length();
        proj.setVelocity(exact.multiply(speed));
    }
}
