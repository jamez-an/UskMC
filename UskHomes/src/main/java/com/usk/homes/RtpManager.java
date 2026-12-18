package com.usk.homes;

import java.util.EnumSet;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/** Teleporte aleatório: acha um lugar seguro (carregando o chunk sem travar o servidor) e leva o jogador. */
public class RtpManager {

    private static final String COOLDOWN = "rtp";

    /** Blocos em que ninguém deve nascer em cima. */
    private static final Set<Material> PERIGOSOS = EnumSet.of(
            Material.MAGMA_BLOCK, Material.CACTUS, Material.CAMPFIRE, Material.SOUL_CAMPFIRE,
            Material.FIRE, Material.SOUL_FIRE, Material.POWDER_SNOW, Material.SWEET_BERRY_BUSH,
            Material.WITHER_ROSE, Material.POINTED_DRIPSTONE, Material.LAVA, Material.WATER,
            Material.BUBBLE_COLUMN, Material.COBWEB, Material.TNT, Material.ICE, Material.FROSTED_ICE);

    private final UskHomes plugin;
    private final Protecao protecao;
    private final Random random = new Random();
    private final Set<UUID> procurando = ConcurrentHashMap.newKeySet();

    public RtpManager(UskHomes plugin) {
        this.plugin = plugin;
        this.protecao = new Protecao(plugin.getLogger());
    }

    public void jogadorSaiu(Player p) {
        procurando.remove(p.getUniqueId());
    }

    public void rtp(Player p) {
        World w = p.getWorld();
        boolean permitido = plugin.getConfig().getStringList("rtp.mundos-permitidos").stream()
                .anyMatch(m -> m.equalsIgnoreCase(w.getName()));
        if (!permitido) {
            p.sendMessage(ChatColor.RED + "O /rtp só funciona na sobrevivência.");
            return;
        }
        if (procurando.contains(p.getUniqueId()) || plugin.getTeleportManager().isTeleporting(p)) {
            p.sendMessage(ChatColor.RED + "Você já está usando o /rtp. Espere.");
            return;
        }
        if (plugin.getConfig().getBoolean("teleporte.bloquear-em-combate", true)
                && !p.hasPermission("uskhomes.bypass.combate")
                && plugin.getTeleportManager().getCombate().emCombate(p)) {
            p.sendMessage(ChatColor.RED + "Você está em combate! Espere o combate acabar para usar o /rtp.");
            return;
        }
        if (!p.hasPermission("uskhomes.bypass.cooldown")) {
            int falta = plugin.getCooldowns().faltam(p.getUniqueId(), COOLDOWN);
            if (falta > 0) {
                p.sendMessage(ChatColor.RED + "Espere " + formatar(falta) + " para usar o /rtp de novo.");
                return;
            }
        }
        double custo = p.hasPermission("uskhomes.bypass.custo") ? 0 : plugin.getConfig().getDouble("rtp.custo", 0);
        Economy eco = plugin.getVaultManager().getEconomy();
        if (custo > 0 && eco != null && !eco.has(p, custo)) {
            p.sendMessage(ChatColor.RED + "Você precisa de $" + custo + " para usar o /rtp.");
            return;
        }

        procurando.add(p.getUniqueId());
        p.sendMessage(ChatColor.YELLOW + "Procurando um lugar seguro...");
        int tentativas = Math.max(1, plugin.getConfig().getInt("rtp.tentativas", 15));
        UUID id = p.getUniqueId();
        tentar(w, p, tentativas, destino -> {
            procurando.remove(id);
            if (!p.isOnline()) return;
            if (destino == null) {
                p.sendMessage(ChatColor.RED + "Não achei um lugar seguro. Tente de novo.");
                return;
            }
            int espera = plugin.getConfig().getInt("rtp.espera-segundos", plugin.getConfig().getInt("teleport-delay", 5));
            plugin.getTeleportManager().iniciar(p, () -> destino, espera, chegou -> {
                if (custo > 0 && eco != null) {
                    if (eco.withdrawPlayer(chegou, custo).transactionSuccess()) {
                        chegou.sendMessage(ChatColor.YELLOW + "Foram cobrados $" + custo + ".");
                    }
                }
                plugin.getCooldowns().iniciar(id, COOLDOWN, plugin.getConfig().getInt("rtp.cooldown-segundos", 300));
            });
        });
    }

    /** Sorteia um ponto, carrega o chunk de forma assíncrona e confere; repete até acabar as tentativas. */
    private void tentar(World w, Player p, int restantes, Consumer<Location> fim) {
        if (restantes <= 0 || !p.isOnline()) {
            fim.accept(null);
            return;
        }
        WorldBorder borda = w.getWorldBorder();
        double meiaBorda = borda.getSize() / 2.0 - 16;
        int max = (int) Math.min(plugin.getConfig().getInt("rtp.raio-maximo", 5000), meiaBorda);
        int min = Math.min(plugin.getConfig().getInt("rtp.raio-minimo", 500), max / 2);
        if (max < 16) {
            fim.accept(null);
            return;
        }
        double angulo = random.nextDouble() * Math.PI * 2;
        // raiz da distribuição uniforme na área, para não juntar tudo perto do centro
        double raio = Math.sqrt(random.nextDouble() * ((double) max * max - (double) min * min) + (double) min * min);
        int x = (int) Math.floor(borda.getCenter().getX() + Math.cos(angulo) * raio);
        int z = (int) Math.floor(borda.getCenter().getZ() + Math.sin(angulo) * raio);

        w.getChunkAtAsync(x >> 4, z >> 4, true).thenAccept(chunk ->
                Bukkit.getScheduler().runTask(plugin, () -> {
                    Location l = seguro(w, x, z);
                    if (l != null) fim.accept(l);
                    else tentar(w, p, restantes - 1, fim);
                })).exceptionally(e -> {
            Bukkit.getScheduler().runTask(plugin, () -> tentar(w, p, restantes - 1, fim));
            return null;
        });
    }

    /** Local de pés se for seguro, senão null. Só roda na thread principal, com o chunk carregado. */
    private Location seguro(World w, int x, int z) {
        int y = w.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES);
        if (y <= w.getMinHeight() || y + 2 >= w.getMaxHeight()) return null;
        Block chao = w.getBlockAt(x, y, z);
        Material tipo = chao.getType();
        if (!tipo.isSolid() || chao.isLiquid() || PERIGOSOS.contains(tipo)) return null;
        Block pes = chao.getRelative(0, 1, 0);
        Block cabeca = chao.getRelative(0, 2, 0);
        if (!livre(pes) || !livre(cabeca)) return null;
        // nada perigoso colado nos pés (lava, fogo, cacto)
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Material v = pes.getRelative(dx, 0, dz).getType();
                Material b = pes.getRelative(dx, -1, dz).getType();
                if (v == Material.LAVA || v == Material.FIRE || v == Material.CACTUS
                        || b == Material.LAVA || b == Material.MAGMA_BLOCK) return null;
            }
        }
        Location l = new Location(w, x + 0.5, y + 1, z + 0.5, random.nextFloat() * 360f - 180f, 0f);
        if (!w.getWorldBorder().isInside(l)) return null;
        if (plugin.getConfig().getBoolean("rtp.evitar-worldguard", true) && protecao.emRegiao(l)) return null;
        return l;
    }

    private static boolean livre(Block b) {
        return b.isPassable() && !b.isLiquid() && !PERIGOSOS.contains(b.getType());
    }

    private static String formatar(int segundos) {
        return segundos >= 60 ? (segundos / 60) + "min " + (segundos % 60) + "s" : segundos + "s";
    }
}
