package com.usk.servercore.gui;

import com.usk.servercore.UskServerCore;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.InventoryHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class GUIListener implements Listener {

    private final UskServerCore plugin;

    public GUIListener(UskServerCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        InventoryHolder holder = event.getInventory().getHolder();
        if (!(holder instanceof MenuHolder)) return;

        event.setCancelled(true);

        MenuHolder menuHolder = (MenuHolder) holder;
        Player player = (Player) event.getWhoClicked();
        int slot = event.getRawSlot();

        if (slot < 0 || slot >= event.getInventory().getSize()) return;

        String menuId = menuHolder.getMenuId();
        if (menuId.startsWith("player_list")) {
            handlePlayerList(player, slot, event);
            return;
        }
        switch (menuId) {
            case "main_menu":
                handleMainMenu(player, slot);
                break;
            case "player_action":
                handlePlayerAction(player, slot, menuHolder.getTargetUuid());
                break;
            case "gamemode":
                handleGamemode(player, slot);
                break;
            case "vanish":
                handleVanish(player, slot);
                break;
            case "server_settings":
                handleServerSettings(player, slot);
                break;
            case "punishment":
                handlePunishment(player, slot, menuHolder.getTargetUuid());
                break;
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof MenuHolder) {
            plugin.getGuiManager().unregisterOpenMenu(event.getPlayer().getUniqueId());
        }
    }

    private void handleMainMenu(Player player, int slot) {
        switch (slot) {
            case 18:
                plugin.getGuiManager().openPlayerListMenu(player);
                break;
            case 19:
                plugin.getGuiManager().openPlayerListTP(player);
                break;
            case 20:
                plugin.getGuiManager().openPlayerListTPHere(player);
                break;
            case 21:
                List<Player> online = new ArrayList<>(plugin.getServer().getOnlinePlayers());
                online.remove(player);
                if (online.isEmpty()) {
                    player.sendMessage("§cNenhum outro jogador online.");
                } else {
                    Player target = online.get(ThreadLocalRandom.current().nextInt(online.size()));
                    player.teleport(target);
                    player.sendMessage("§aTeleportado aleatoriamente para §e" + target.getName());
                }
                player.closeInventory();
                break;
            case 22:
                plugin.getGuiManager().openPlayerListPunish(player);
                break;
            case 23:
                plugin.getGuiManager().openVanishMenu(player);
                break;
            case 24:
                plugin.getGuiManager().openServerSettingsMenu(player);
                break;
            case 30:
                plugin.getGuiManager().openPlayerListInvSee(player);
                break;
            case 31:
                plugin.getGuiManager().openPlayerListEnderChest(player);
                break;
            case 32:
                plugin.getGuiManager().openGamemodeMenu(player);
                break;
            case 44:
                player.closeInventory();
                break;
        }
    }

    private void handlePlayerList(Player player, int slot, InventoryClickEvent event) {
        MenuHolder menuHolder = (MenuHolder) event.getInventory().getHolder();
        String menuId = menuHolder != null ? menuHolder.getMenuId() : "player_list";
        String mode = menuId.startsWith("player_list:") ? menuId.substring("player_list:".length()) : "";

        if (slot == 49) {
            plugin.getGuiManager().openMainMenu(player);
            return;
        }

        if (slot >= 0 && slot < 45) {
            org.bukkit.inventory.ItemStack item = event.getCurrentItem();
            if (item == null || item.getType() == org.bukkit.Material.AIR) return;
            if (!item.hasItemMeta() || !item.getItemMeta().hasLore()) return;

            String lore = item.getItemMeta().getLore().get(0);
            if (lore != null && lore.startsWith("§7UUID: ")) {
                String uuidStr = lore.replace("§7UUID: ", "");
                try {
                    UUID targetUuid = UUID.fromString(uuidStr);
                    Player target = plugin.getServer().getPlayer(targetUuid);

                    switch (mode) {
                        case "tp":
                            if (target != null && target.isOnline()) {
                                player.teleport(target);
                                player.sendMessage("§aTeleportado até §e" + target.getName());
                            } else {
                                player.sendMessage("§cJogador offline.");
                            }
                            player.closeInventory();
                            break;
                        case "tphere":
                            if (target != null && target.isOnline()) {
                                target.teleport(player);
                                player.sendMessage("§aTeleportado §e" + target.getName() + "§a até você.");
                            } else {
                                player.sendMessage("§cJogador offline.");
                            }
                            player.closeInventory();
                            break;
                        case "punish":
                            plugin.getGuiManager().openPunishmentMenu(player, targetUuid);
                            break;
                        case "invsee":
                            player.closeInventory();
                            if (target != null && target.isOnline()) {
                                player.performCommand("invsee " + target.getName());
                            } else {
                                player.sendMessage("§cJogador offline.");
                            }
                            break;
                        case "enderchest":
                            player.closeInventory();
                            if (target != null && target.isOnline()) {
                                player.performCommand("ec " + target.getName());
                            } else {
                                player.sendMessage("§cJogador offline.");
                            }
                            break;
                        default:
                            plugin.getGuiManager().openPlayerActionMenu(player, targetUuid);
                            break;
                    }
                } catch (IllegalArgumentException ignored) {}
            }
        }
    }

    private void handlePlayerAction(Player player, int slot, UUID targetUuid) {
        if (slot == 22) {
            plugin.getGuiManager().openPlayerListMenu(player);
            return;
        }

        Player target = plugin.getServer().getPlayer(targetUuid);

        switch (slot) {
            case 10:
                if (target != null && target.isOnline()) {
                    player.teleport(target);
                    player.sendMessage("§aTeleportado até §e" + target.getName());
                } else {
                    player.sendMessage("§cJogador offline.");
                }
                player.closeInventory();
                break;
            case 12:
                if (target != null && target.isOnline()) {
                    target.teleport(player);
                    player.sendMessage("§aTeleportado §e" + target.getName() + "§a até você.");
                } else {
                    player.sendMessage("§cJogador offline.");
                }
                player.closeInventory();
                break;
            case 14:
                player.closeInventory();
                if (target != null && target.isOnline()) {
                    player.performCommand("invsee " + target.getName());
                } else {
                    player.sendMessage("§cJogador offline.");
                }
                break;
            case 15:
                player.closeInventory();
                if (target != null && target.isOnline()) {
                    player.performCommand("ec " + target.getName());
                } else {
                    player.sendMessage("§cJogador offline.");
                }
                break;
            case 16:
                if (target != null && target.isOnline()) {
                    plugin.getGuiManager().openGamemodeMenu(player);
                }
                break;
            case 19:
                plugin.getGuiManager().openPunishmentMenu(player, targetUuid);
                break;
            case 20:
                if (target != null && target.isOnline()) {
                    plugin.getVanishBridge().vanishOther(player, target);
                }
                player.closeInventory();
                break;
        }
    }

    private void handleGamemode(Player player, int slot) {
        switch (slot) {
            case 10:
                player.setGameMode(org.bukkit.GameMode.SURVIVAL);
                player.sendMessage("§aGamemode alterado para §eSurvival");
                player.closeInventory();
                break;
            case 12:
                player.setGameMode(org.bukkit.GameMode.CREATIVE);
                player.sendMessage("§aGamemode alterado para §eCreative");
                player.closeInventory();
                break;
            case 14:
                player.setGameMode(org.bukkit.GameMode.ADVENTURE);
                player.sendMessage("§aGamemode alterado para §eAdventure");
                player.closeInventory();
                break;
            case 16:
                player.setGameMode(org.bukkit.GameMode.SPECTATOR);
                player.sendMessage("§aGamemode alterado para §eSpectator");
                player.closeInventory();
                break;
            case 22:
                plugin.getGuiManager().openMainMenu(player);
                break;
        }
    }

    private void handleVanish(Player player, int slot) {
        switch (slot) {
            case 13:
                plugin.getVanishBridge().toggleVanish(player);
                break;
            case 22:
                plugin.getGuiManager().openMainMenu(player);
                break;
        }
    }

    private void handlePunishment(Player player, int slot, UUID targetUuid) {
        Player target = plugin.getServer().getPlayer(targetUuid);
        String targetName = target != null ? target.getName() : plugin.getPlayerManager().getPlayerName(targetUuid);
        String operator = player.getName();

        switch (slot) {
            case 10:
                player.closeInventory();
                if (target != null && target.isOnline()) {
                    player.performCommand("kick " + targetName);
                } else {
                    player.sendMessage("§cJogador offline.");
                }
                break;
            case 12:
                player.closeInventory();
                player.performCommand("ban " + targetName);
                break;
            case 14:
                player.closeInventory();
                player.performCommand("tempban " + targetName + " 1h");
                break;
            case 16:
                player.closeInventory();
                player.performCommand("tempban " + targetName + " 1d");
                break;
            case 19:
                player.closeInventory();
                player.performCommand("jail " + targetName);
                break;
            case 21:
                player.closeInventory();
                player.sendMessage("§eDigite no chat o motivo do warn:");
                plugin.getServer().getPluginManager().registerEvents(
                    new WarnChatListener(plugin, player, targetName), plugin);
                break;
            case 23:
                player.closeInventory();
                player.performCommand("mute " + targetName + " 30m");
                break;
            case 25:
                player.closeInventory();
                player.performCommand("tempmute " + targetName + " 30m");
                break;
            case 28:
                player.closeInventory();
                player.performCommand("tempban " + targetName + " 7d");
                break;
            case 30:
                player.closeInventory();
                player.performCommand("tempmute " + targetName + " 1d");
                break;
            case 32:
                player.closeInventory();
                player.performCommand("unban " + targetName);
                break;
            case 34:
                player.closeInventory();
                player.performCommand("unmute " + targetName);
                break;
            case 40:
                plugin.getGuiManager().openPlayerActionMenu(player, targetUuid);
                break;
        }
    }

    private void handleServerSettings(Player player, int slot) {
        switch (slot) {
            case 10:
                player.closeInventory();
                player.sendMessage("§eDigite no chat a porcentagem de sono (1-100):");
                plugin.getServer().getPluginManager().registerEvents(new SleepSettingsChatListener(plugin, player), plugin);
                break;
            case 12:
                player.getWorld().setTime(0);
                player.sendMessage("§aHorário definido para §edia§a.");
                player.closeInventory();
                break;
            case 14:
                player.getWorld().setTime(13000);
                player.sendMessage("§aHorário definido para §enoite§a.");
                player.closeInventory();
                break;
            case 16:
                player.getWorld().setStorm(false);
                player.getWorld().setThundering(false);
                player.sendMessage("§aClima definido para §eensolarado§a.");
                player.closeInventory();
                break;
            case 28:
                player.getWorld().setStorm(true);
                player.getWorld().setThundering(true);
                player.sendMessage("§aClima definido para §echuvoso§a.");
                player.closeInventory();
                break;
            case 49:
                plugin.getGuiManager().openMainMenu(player);
                break;
        }
    }
}
