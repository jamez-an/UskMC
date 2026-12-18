package com.usk.homes;

import com.usk.clans.Clan;
import com.usk.clans.ClanPlayer;
import com.usk.clans.Role;
import com.usk.clans.api.ClanService;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import net.wesjd.anvilgui.AnvilGUI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class HomeGUI implements Listener {

    private final UskHomes plugin;
    private final int[] homeSlots = {10, 11, 12, 13, 14, 15, 16};
    private final int[] clanHomeSlots = {29, 31, 33};

    public HomeGUI(UskHomes plugin) {
        this.plugin = plugin;
    }

    public void openGUI(Player player) {
        int maxHomes = plugin.getHomeManager().getMaxHomes(player);
        boolean hasSecondRow = maxHomes > 7;

        int size = hasSecondRow ? 54 : 45;
        Inventory inv = Bukkit.createInventory(null, size, "Suas Homes");

        ItemStack border = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta borderMeta = border.getItemMeta();
        if (borderMeta != null) { borderMeta.setDisplayName(" "); border.setItemMeta(borderMeta); }

        // Top row borders
        for (int i = 0; i <= 8; i++) inv.setItem(i, border);
        // Left and right borders row 1
        inv.setItem(9, border); inv.setItem(17, border);

        if (hasSecondRow) {
            // Row 2: second home row (homes 8-14)
            inv.setItem(18, border);
            for (int i = 19; i <= 25; i++) inv.setItem(i, border);
            inv.setItem(26, border);
            // Row 3 all border
            for (int i = 27; i <= 35; i++) inv.setItem(i, border);
            // Row 4: clan homes
            inv.setItem(36, createItem(Material.NAME_TAG,
                    ChatColor.AQUA + "Homes do Clan",
                    ChatColor.GRAY + "Bases compartilhadas do clan"));
            inv.setItem(37, border);
            inv.setItem(39, border);
            inv.setItem(41, border);
            inv.setItem(43, border);
            inv.setItem(44, border);
            // Row 5: bottom border
            for (int i = 45; i <= 53; i++) inv.setItem(i, border);
        } else {
            // Row 2 border
            for (int i = 18; i <= 26; i++) inv.setItem(i, border);
            // Row 3 borders
            inv.setItem(27, border); inv.setItem(28, border);
            inv.setItem(30, border); inv.setItem(32, border);
            inv.setItem(34, border); inv.setItem(35, border);
            // Bottom row borders
            for (int i = 36; i <= 44; i++) inv.setItem(i, border);
        }

        // --- Label ---
        ItemStack nameTag = new ItemStack(Material.NAME_TAG);
        ItemMeta ntMeta = nameTag.getItemMeta();
        if (ntMeta != null) { ntMeta.setDisplayName(ChatColor.GOLD + "Suas Homes (" + maxHomes + ")"); nameTag.setItemMeta(ntMeta); }
        inv.setItem(0, nameTag);

        Map<String, Home> homes = plugin.getHomeManager().getPlayerHomes(player.getUniqueId());
        List<Home> homeList = new ArrayList<>();
        if (homes != null) homeList.addAll(homes.values());

        // First row: slots 10-16
        for (int i = 0; i < 7; i++) {
            int slot = homeSlots[i];
            int homeIndex = i;
            if (homeIndex < homeList.size()) {
                inv.setItem(slot, createHomeItem(homeList.get(homeIndex)));
            } else {
                inv.setItem(slot, createEmptyItem(i + 1));
            }
        }

        // Second row: slots 19-25 (only if hasSecondRow)
        if (hasSecondRow) {
            int[] secondRowSlots = {19, 20, 21, 22, 23, 24, 25};
            for (int i = 0; i < 7; i++) {
                int slot = secondRowSlots[i];
                int homeIndex = 7 + i;
                if (homeIndex < homeList.size()) {
                    inv.setItem(slot, createHomeItem(homeList.get(homeIndex)));
                } else if (homeIndex < maxHomes) {
                    inv.setItem(slot, createEmptyItem(homeIndex + 1));
                }
            }
        }

        // --- Clan Homes ---
        int clanLabelSlot = hasSecondRow ? 36 : 18;
        int[] clanSlots = hasSecondRow ? new int[]{38, 40, 42} : clanHomeSlots;

        inv.setItem(clanLabelSlot, createItem(Material.NAME_TAG,
                ChatColor.AQUA + "Homes do Clan",
                ChatColor.GRAY + "Bases compartilhadas do clan"));

        ClanService cs = Bukkit.getServicesManager().load(ClanService.class);
        if (cs != null) {
            ClanPlayer cp = cs.getClanPlayer(player);
            if (cp != null && cp.getClanId() != null) {
                Clan clan = cs.getClan(cp.getClanId());
                if (clan != null) {
                    for (int i = 0; i < 3; i++) {
                        int slot = i + 1;
                        if (clan.hasClanHome(slot)) {
                            inv.setItem(clanSlots[i], createClanHomeItem(slot));
                        } else {
                            inv.setItem(clanSlots[i], createEmptyClanHomeItem(slot));
                        }
                    }
                }
            }
        }

        player.openInventory(inv);
    }

    private void openRenameAnvil(Player player, String currentName) {
        new AnvilGUI.Builder()
            .onClick((slot, stateSnapshot) -> {
                if (slot != AnvilGUI.Slot.OUTPUT) {
                    return Collections.emptyList();
                }
                String text = stateSnapshot.getText();
                Player p = stateSnapshot.getPlayer();
                if (text != null && !text.isEmpty() && !text.equalsIgnoreCase(currentName)) {
                    if (!HomeManager.nomeValido(text)) {
                        p.sendMessage(ChatColor.RED + "Nome inválido. Use até 24 letras, números, espaço, _ ou -.");
                    } else if (plugin.getHomeManager().renameHome(p.getUniqueId(), currentName, text)) {
                        p.sendMessage(ChatColor.GREEN + "Home '" + currentName + "' renomeada para '" + text + "'!");
                    } else {
                        p.sendMessage(ChatColor.RED + "Já existe uma home chamada '" + text + "'.");
                    }
                }
                return Arrays.asList(
                    AnvilGUI.ResponseAction.close(),
                    AnvilGUI.ResponseAction.run(() -> openGUI(p))
                );
            })
            .text(currentName)
            .title("Renomear Home")
            .plugin(plugin)
            .open(player);
    }

    private ItemStack createItem(Material mat, String name, String... lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            if (lore.length > 0) meta.setLore(java.util.Arrays.asList(lore));
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createHomeItem(Home home) {
        ItemStack item = new ItemStack(Material.PURPLE_BED);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.LIGHT_PURPLE + ChatColor.BOLD.toString() + home.getName());
            List<String> lore = new ArrayList<>();
            lore.add("");
            lore.add(ChatColor.GREEN + "► Clique esquerdo para teleportar");
            lore.add(ChatColor.YELLOW + "► Shift+Clique esquerdo para renomear");
            lore.add(ChatColor.RED + "► Clique direito para deletar");
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createEmptyItem(int index) {
        ItemStack item = new ItemStack(Material.WHITE_BED);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.WHITE + ChatColor.BOLD.toString() + "Home " + index + " (Vazia)");
            List<String> lore = new ArrayList<>();
            lore.add("");
            lore.add(ChatColor.GRAY + "Você ainda não definiu esta home.");
            lore.add("");
            lore.add(ChatColor.GREEN + "► Clique esquerdo para definir aqui");
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createClanHomeItem(int num) {
        ItemStack item = new ItemStack(Material.RED_BED);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.RED + ChatColor.BOLD.toString() + "Base do Clan #" + num);
            List<String> lore = new ArrayList<>();
            lore.add("");
            lore.add(ChatColor.GREEN + "► Clique esquerdo para teleportar");
            lore.add(ChatColor.RED + "► Clique direito para deletar (Co-Líder+)");
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createEmptyClanHomeItem(int num) {
        ItemStack item = new ItemStack(Material.GRAY_BED);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.GRAY + ChatColor.BOLD.toString() + "Base do Clan #" + num + " (Vazia)");
            List<String> lore = new ArrayList<>();
            lore.add("");
            lore.add(ChatColor.GRAY + "Nenhuma base definida aqui.");
            lore.add("");
            lore.add(ChatColor.GREEN + "► Clique esquerdo para definir (Co-Líder+)");
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        String title = event.getView().getTitle();

        if (!title.equals("Suas Homes")) return;
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player)) return;
        Player player = (Player) event.getWhoClicked();
        ItemStack clicked = event.getCurrentItem();

        if (clicked == null || !clicked.hasItemMeta()) return;

        Material type = clicked.getType();
        String name = ChatColor.stripColor(clicked.getItemMeta().getDisplayName());

        // Personal homes
        if (type == Material.PURPLE_BED) {
            String homeName = name;
            if (event.getClick().isRightClick()) {
                plugin.getServer().dispatchCommand(player, "delhome " + homeName);
                openGUI(player);
            } else if (event.getClick().isShiftClick()) {
                player.closeInventory();
                openRenameAnvil(player, homeName);
            } else {
                player.closeInventory();
                plugin.getServer().dispatchCommand(player, "home " + homeName);
            }
        } else if (type == Material.WHITE_BED) {
            String homeName = "home " + name.replaceAll("[^0-9]", "");
            player.closeInventory();
            plugin.getServer().dispatchCommand(player, "sethome " + homeName);
        }

        // Clan homes
        if (type == Material.RED_BED) {
            String numStr = name.replaceAll("[^0-9]", "");
            if (event.getClick().isRightClick()) {
                ClanService cs = Bukkit.getServicesManager().load(ClanService.class);
                if (cs != null) {
                    ClanPlayer cp = cs.getClanPlayer(player);
                    if (cp != null && cp.getRole().isAtLeast(Role.CO_LEADER)) {
                        cs.deleteClanHome(cp.getClanId(), Integer.parseInt(numStr));
                        player.sendMessage(ChatColor.GREEN + "Base do clan #" + numStr + " deletada.");
                        openGUI(player);
                    } else {
                        player.sendMessage(ChatColor.RED + "Apenas Co-Líder+ pode deletar bases do clan.");
                    }
                }
            } else {
                player.closeInventory();
                plugin.getServer().dispatchCommand(player, "clanhome " + numStr);
            }
        } else if (type == Material.GRAY_BED) {
            String numStr = name.replaceAll("[^0-9]", "");
            ClanService cs = Bukkit.getServicesManager().load(ClanService.class);
            if (cs != null) {
                ClanPlayer cp = cs.getClanPlayer(player);
                if (cp != null && cp.getRole().isAtLeast(Role.CO_LEADER)) {
                    player.closeInventory();
                    plugin.getServer().dispatchCommand(player, "setclanhome " + numStr);
                } else {
                    player.sendMessage(ChatColor.RED + "Apenas Co-Líder+ pode definir bases do clan.");
                }
            }
        }
    }
}