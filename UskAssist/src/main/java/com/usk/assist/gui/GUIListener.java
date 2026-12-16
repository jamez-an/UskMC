package com.usk.assist.gui;

import com.usk.assist.UskAssist;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.inventory.ItemStack;

public class GUIListener implements Listener {

    private final UskAssist plugin;

    public GUIListener(UskAssist plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        var holder = event.getInventory().getHolder();

        if (holder instanceof MenuHolder menuHolder) {
            handleMenuClick(event, player, menuHolder);
        } else if (holder instanceof PlayerListHolder playerListHolder) {
            handlePlayerListClick(event, player, playerListHolder);
        }
    }

    private void handleMenuClick(InventoryClickEvent event, Player player, MenuHolder holder) {
        event.setCancelled(true);

        int slot = event.getRawSlot();
        if (slot < 0 || slot >= event.getInventory().getSize()) return;
        if (event.getClick() == ClickType.NUMBER_KEY) return;

        String menuId = holder.getMenuId();
        var menuConfig = plugin.getMenuConfig();
        var items = menuConfig.getItems(menuId);

        for (var item : items) {
            if (item.slot == slot) {
                if (!item.permission.isEmpty() && !player.hasPermission(item.permission)) {
                    return;
                }

                switch (item.actionType.toUpperCase()) {
                    case "COMMAND":
                        if (item.action != null && !item.action.isEmpty()) {
                            player.closeInventory();
                            player.performCommand(item.action);
                        }
                        break;
                    case "MENU":
                        if (item.menuTarget != null && !item.menuTarget.isEmpty()) {
                            MenuHolder.openMenu(plugin, player, item.menuTarget);
                        }
                        break;
                    case "MESSAGE":
                        player.closeInventory();
                        if (item.message != null && !item.message.isEmpty()) {
                            player.sendMessage(item.message);
                        }
                        break;
                    case "CHAT_PAY":
                        player.closeInventory();
                        new com.usk.assist.util.PayAnvilFlow(plugin, player);
                        break;
                    case "TPA":
                    case "TPAHERE":
                        player.closeInventory();
                        String cmdType = item.actionType.equalsIgnoreCase("TPAHERE") ? "tpahere" : "tpa";
                        player.openInventory(new PlayerListHolder(plugin, player, cmdType).getInventory());
                        break;
                    case "DUEL":
                        player.closeInventory();
                        player.openInventory(new PlayerListHolder(plugin, player, "duel").getInventory());
                        break;
                    case "CLOSE":
                        player.closeInventory();
                        break;
                    case "NONE":
                    default:
                        break;
                }
                break;
            }
        }
    }

    private void handlePlayerListClick(InventoryClickEvent event, Player player, PlayerListHolder holder) {
        event.setCancelled(true);

        int slot = event.getRawSlot();
        if (slot < 0 || slot >= event.getInventory().getSize()) return;
        if (event.getClick() == ClickType.NUMBER_KEY) return;

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) return;

        String displayName = ChatColor.stripColor(clicked.getItemMeta().getDisplayName());

        if (displayName.equals("Voltar") || displayName.equals("Back")) {
            MenuHolder.openMenu(plugin, player, "main");
            return;
        }

        if (clicked.getType() == Material.PLAYER_HEAD) {
            player.closeInventory();
            player.performCommand(holder.getCommandType() + " " + displayName);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
    }

    @EventHandler
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        String msg = event.getMessage().toLowerCase(java.util.Locale.ROOT).trim();
        plugin.getLogger().info("[UskAssist] command: " + msg);
        if (msg.equals("/duel") || msg.equals("/duel ")) {
            Player player = event.getPlayer();
            if (!player.hasPermission("uskassist.use")) return;
            event.setCancelled(true);
            player.openInventory(new PlayerListHolder(plugin, player, "duel").getInventory());
        }
    }
}
