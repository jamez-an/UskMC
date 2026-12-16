package com.usk.clans;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;

import java.util.*;

public class ClanListener implements Listener {

    private final UskClans plugin;
    private final Set<UUID> clanChatToggled = new HashSet<>();

    public ClanListener(UskClans plugin) {
        this.plugin = plugin;
    }

    public void toggleClanChat(Player player) {
        UUID uuid = player.getUniqueId();
        if (clanChatToggled.contains(uuid)) {
            clanChatToggled.remove(uuid);
            player.sendMessage(ChatColor.GREEN + "Chat do clan desativado.");
        } else {
            clanChatToggled.add(uuid);
            player.sendMessage(ChatColor.GREEN + "Chat do clan ativado.");
        }
    }

    @EventHandler
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        if (!clanChatToggled.contains(player.getUniqueId())) return;

        ClanPlayer cp = plugin.getClanManager().getPlayer(player.getUniqueId());
        if (cp == null || cp.getClanId() == null) {
            clanChatToggled.remove(player.getUniqueId());
            return;
        }

        Clan clan = plugin.getClanManager().getClan(cp.getClanId());
        if (clan != null) {
            event.setCancelled(true);
            String role = cp.getRole() == Role.OWNER ? ChatColor.RED + "[Líder] " : cp.getRole() == Role.CO_LEADER ? ChatColor.GOLD + "[Co-Líder] " : "";
            String message = ChatColor.AQUA + "[Clan] " + ChatColor.GRAY + role + player.getName() + ": " + ChatColor.WHITE + event.getMessage();

            for (UUID memberUuid : clan.getMembers()) {
                Player member = plugin.getServer().getPlayer(memberUuid);
                if (member != null && member.isOnline()) {
                    member.sendMessage(message);
                }
            }
        }
    }

    @EventHandler
    public void onEntityDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;

        Player attacker = null;
        if (event.getDamager() instanceof Player) {
            attacker = (Player) event.getDamager();
        } else if (event.getDamager() instanceof org.bukkit.entity.Projectile) {
            org.bukkit.projectiles.ProjectileSource shooter = ((org.bukkit.entity.Projectile) event.getDamager()).getShooter();
            if (shooter instanceof Player) attacker = (Player) shooter;
        }
        if (attacker == null) return;

        ClanPlayer cpVictim = plugin.getClanManager().getOrCreatePlayer(victim.getUniqueId());
        ClanPlayer cpAttacker = plugin.getClanManager().getOrCreatePlayer(attacker.getUniqueId());

        // Same clan - friendly fire
        if (cpVictim.getClanId() != null && cpVictim.getClanId().equals(cpAttacker.getClanId())) {
            Clan clan = plugin.getClanManager().getClan(cpVictim.getClanId());
            if (clan != null && !clan.isFriendlyFire()) {
                event.setCancelled(true);
                attacker.sendMessage(ChatColor.RED + "Friendly fire está desativado no seu clan!");
            }
            return;
        }

        // Ally damage prevention
        if (cpVictim.getClanId() != null && cpAttacker.getClanId() != null) {
            Clan victimClan = plugin.getClanManager().getClan(cpVictim.getClanId());
            Clan attackerClan = plugin.getClanManager().getClan(cpAttacker.getClanId());
            if (victimClan != null && attackerClan != null && victimClan.isAlly(attackerClan.getId())) {
                event.setCancelled(true);
                attacker.sendMessage(ChatColor.RED + "Você não pode atacar um aliado!");
                return;
            }
        }
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();

        // Skip K/D tracking in worlds flagged by UskMechanics (no-kd-worlds)
        if (victim.hasMetadata("usk_nokd")) {
            return;
        }

        Player killer = victim.getKiller();

        ClanPlayer cpVictim = plugin.getClanManager().getOrCreatePlayer(victim.getUniqueId());
        cpVictim.addDeath();
        plugin.getClanManager().savePlayer(cpVictim);

        if (killer != null) {
            ClanPlayer cpKiller = plugin.getClanManager().getOrCreatePlayer(killer.getUniqueId());
            cpKiller.addKill();

            int killExp = plugin.getConfig().getInt("leveling.kill-exp", 5);
            cpKiller.addContributedExp(killExp);
            plugin.getClanManager().savePlayer(cpKiller);

            // Add EXP to killer's clan
            if (cpKiller.getClanId() != null) {
                Clan clan = plugin.getClanManager().getClan(cpKiller.getClanId());
                if (clan != null) {
                    int oldLevel = clan.getLevel();
                    clan.addExp(killExp);
                    clan.recalculatePower(plugin.getClanManager());
                    plugin.getClanManager().saveClan(clan);

                    if (clan.getLevel() > oldLevel) {
                        for (UUID member : clan.getMembers()) {
                            Player m = plugin.getServer().getPlayer(member);
                            if (m != null) {
                                m.sendMessage(ChatColor.GREEN + "[Clan] Seu clan subiu para o nível " + ChatColor.GOLD + clan.getLevel() + ChatColor.GREEN + "!");
                            }
                        }
                    }
                }
            }

            // War tracking
            if (cpKiller.getClanId() != null && cpVictim.getClanId() != null) {
                Clan killerClan = plugin.getClanManager().getClan(cpKiller.getClanId());
                Clan victimClan = plugin.getClanManager().getClan(cpVictim.getClanId());

                if (killerClan != null && victimClan != null && killerClan.isAtWarWith(victimClan.getId())) {
                    ClanWar war = killerClan.getActiveWars().get(victimClan.getId());
                    if (war != null && war.getState() == ClanWar.State.ACTIVE) {
                        war.addScore(killerClan.getId());
                        plugin.getClanManager().saveWar(war);
                        killer.sendMessage(ChatColor.RED + "[Guerra] +1 ponto para " + killerClan.getName() + "!");
                    }
                }
            }

            // Kill rewards
            double killReward = plugin.getConfig().getDouble("economy.kill-reward", 10.0);
            if (plugin.getVaultManager().getEconomy() != null && killReward > 0) {
                plugin.getVaultManager().getEconomy().depositPlayer(killer, killReward);
            }
        }
    }
}