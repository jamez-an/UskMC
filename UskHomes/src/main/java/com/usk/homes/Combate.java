package com.usk.homes;

import java.lang.reflect.Method;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/** Pergunta ao CombatLogX (se estiver no servidor) se o jogador está em combate. Sem ele, ninguém está. */
public final class Combate {

    private final Logger log;
    private Plugin daVez;
    private Object gerente;
    private Method emCombate;
    private boolean avisou;

    public Combate(Logger log) {
        this.log = log;
    }

    public boolean emCombate(Player jogador) {
        try {
            Plugin p = Bukkit.getPluginManager().getPlugin("CombatLogX");
            if (p == null || !p.isEnabled()) return false;
            if (p != daVez) { // primeira vez, ou o CombatLogX recarregou
                ClassLoader cl = p.getClass().getClassLoader();
                Class<?> api = Class.forName("com.github.sirblobman.combatlogx.api.ICombatLogX", false, cl);
                Class<?> gerenteApi = Class.forName("com.github.sirblobman.combatlogx.api.manager.ICombatManager", false, cl);
                gerente = api.getMethod("getCombatManager").invoke(p);
                emCombate = gerenteApi.getMethod("isInCombat", Player.class);
                daVez = p;
            }
            return (Boolean) emCombate.invoke(gerente, jogador);
        } catch (ReflectiveOperationException | ClassCastException | LinkageError e) {
            if (!avisou) {
                avisou = true;
                log.warning("Não consegui consultar o CombatLogX; teleportes não serão bloqueados em combate: " + e);
            }
            return false;
        }
    }
}
