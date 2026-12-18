package com.usk.homes;

import java.lang.reflect.Method;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Location;

/** Pergunta ao WorldGuard (por reflexão, ele é opcional) se um local está dentro de alguma região. */
public final class Protecao {

    private final Logger log;
    private boolean avisou;

    public Protecao(Logger log) {
        this.log = log;
    }

    public boolean emRegiao(Location l) {
        if (Bukkit.getPluginManager().getPlugin("WorldGuard") == null) return false;
        try {
            Class<?> wg = Class.forName("com.sk89q.worldguard.WorldGuard");
            Object inst = wg.getMethod("getInstance").invoke(null);
            Object platform = wg.getMethod("getPlatform").invoke(inst);
            Object container = Class.forName("com.sk89q.worldguard.internal.platform.WorldGuardPlatform")
                    .getMethod("getRegionContainer").invoke(platform);
            Object query = Class.forName("com.sk89q.worldguard.protection.regions.RegionContainer")
                    .getMethod("createQuery").invoke(container);
            Object loc = Class.forName("com.sk89q.worldedit.bukkit.BukkitAdapter")
                    .getMethod("adapt", Location.class).invoke(null, l);
            Class<?> weLoc = Class.forName("com.sk89q.worldedit.util.Location");
            Method getRegions = Class.forName("com.sk89q.worldguard.protection.regions.RegionQuery")
                    .getMethod("getApplicableRegions", weLoc);
            Object set = getRegions.invoke(query, loc);
            Method size = Class.forName("com.sk89q.worldguard.protection.ApplicableRegionSet").getMethod("size");
            return ((Integer) size.invoke(set)) > 0;
        } catch (ReflectiveOperationException | ClassCastException | LinkageError e) {
            if (!avisou) {
                avisou = true;
                log.warning("Não consegui consultar o WorldGuard; o /rtp não vai evitar regiões: " + e);
            }
            return false;
        }
    }
}
