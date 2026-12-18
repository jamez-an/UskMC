package com.usk.homes;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.scheduler.BukkitRunnable;

/** Teleporte com espera parado: serve para /home, /clanhome, /tpa e /rtp. */
public class TeleportManager {

    private final UskHomes plugin;
    private final Map<UUID, TeleportTask> activeTeleports = new HashMap<>();
    private final Combate combate;

    public TeleportManager(UskHomes plugin) {
        this.plugin = plugin;
        this.combate = new Combate(plugin.getLogger());
    }

    public Combate getCombate() {
        return combate;
    }

    /** Compatível com a API antiga: teleporta para um local fixo depois da espera. */
    public void teleportWithDelay(Player player, Location target, int delaySeconds) {
        iniciar(player, () -> target, delaySeconds, null);
    }

    /**
     * Começa um teleporte.
     *
     * @param destino resolvido só no fim da espera (o alvo do /tpa pode ter se mexido); null cancela
     * @param espera segundos parado (0 ou permissão uskhomes.bypass.espera = na hora)
     * @param aoChegar roda depois que o teleporte deu certo (cobrança, recarga); pode ser null
     * @return false se não deu para começar (a mensagem já foi enviada ao jogador)
     */
    public boolean iniciar(Player player, Supplier<Location> destino, int espera, Consumer<Player> aoChegar) {
        UUID uuid = player.getUniqueId();

        if (activeTeleports.containsKey(uuid)) {
            player.sendMessage(ChatColor.RED + "Você já está se teleportando.");
            return false;
        }
        if (bloqueadoEmCombate(player)) {
            player.sendMessage(ChatColor.RED + "Você está em combate! Espere o combate acabar para se teleportar.");
            return false;
        }

        if (espera <= 0 || player.hasPermission("uskhomes.bypass.espera")) {
            executar(player, destino, aoChegar);
            return true;
        }

        player.sendMessage(ChatColor.YELLOW + "Teleportando em " + espera + " segundos... Fique parado!");
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.5f, 1f);
        TeleportTask task = new TeleportTask(player, destino, espera, aoChegar);
        task.runTaskTimer(plugin, 20L, 20L);
        activeTeleports.put(uuid, task);
        return true;
    }

    private boolean bloqueadoEmCombate(Player player) {
        return plugin.getConfig().getBoolean("teleporte.bloquear-em-combate", true)
                && !player.hasPermission("uskhomes.bypass.combate")
                && combate.emCombate(player);
    }

    private void executar(Player player, Supplier<Location> destino, Consumer<Player> aoChegar) {
        Location alvo = destino.get();
        if (alvo == null || alvo.getWorld() == null) {
            player.sendMessage(ChatColor.RED + "O destino não está mais disponível.");
            return;
        }
        player.teleportAsync(alvo, PlayerTeleportEvent.TeleportCause.PLUGIN).thenAccept(ok ->
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (!player.isOnline()) return;
                    if (ok) {
                        player.sendMessage(ChatColor.GREEN + "Teleportado!");
                        player.playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 0.5f, 1f);
                        if (aoChegar != null) aoChegar.accept(player);
                    } else {
                        player.sendMessage(ChatColor.RED + "Não foi possível teleportar.");
                    }
                }));
    }

    public void cancelTeleport(Player player) {
        cancelTeleport(player, "você se mexeu");
    }

    public void cancelTeleport(Player player, String motivo) {
        TeleportTask task = activeTeleports.remove(player.getUniqueId());
        if (task != null) {
            task.cancel();
            player.sendMessage(ChatColor.RED + "Teleporte cancelado: " + motivo + ".");
            player.sendActionBar(net.kyori.adventure.text.Component.empty());
        }
    }

    /** Some em silêncio (jogador saiu do servidor). */
    public void esquecer(Player player) {
        TeleportTask task = activeTeleports.remove(player.getUniqueId());
        if (task != null) task.cancel();
    }

    public boolean isTeleporting(Player player) {
        return activeTeleports.containsKey(player.getUniqueId());
    }

    private class TeleportTask extends BukkitRunnable {
        private final Player player;
        private final Supplier<Location> destino;
        private final Location startLocation;
        private final Consumer<Player> aoChegar;
        private int secondsLeft;

        TeleportTask(Player player, Supplier<Location> destino, int espera, Consumer<Player> aoChegar) {
            this.player = player;
            this.destino = destino;
            this.aoChegar = aoChegar;
            this.startLocation = player.getLocation().clone();
            this.secondsLeft = espera;
        }

        @Override
        public void run() {
            if (!player.isOnline()) {
                activeTeleports.remove(player.getUniqueId());
                cancel();
                return;
            }

            Location agora = player.getLocation();
            if (!agora.getWorld().equals(startLocation.getWorld()) || startLocation.distanceSquared(agora) > 0.5) {
                cancelTeleport(player, "você se mexeu");
                return;
            }
            if (bloqueadoEmCombate(player)) {
                cancelTeleport(player, "você entrou em combate");
                return;
            }

            secondsLeft--;
            if (secondsLeft <= 0) {
                activeTeleports.remove(player.getUniqueId());
                cancel();
                player.sendActionBar(net.kyori.adventure.text.Component.empty());
                executar(player, destino, aoChegar);
            } else {
                player.sendActionBar(net.kyori.adventure.text.Component.text(
                        "Teleportando em " + secondsLeft + "s... fique parado",
                        net.kyori.adventure.text.format.NamedTextColor.YELLOW));
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.4f, 1.5f);
            }
        }
    }
}
