package com.usk.clans.update;

import com.usk.clans.Clan;
import com.usk.clans.ClanManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

public class ClanUpdatesGUI {

    private final ClanManager clanManager;
    private final ClanUpdateService updateService;

    public ClanUpdatesGUI(ClanManager clanManager, ClanUpdateService updateService) {
        this.clanManager = clanManager;
        this.updateService = updateService;
    }

    public void open(Player player, int page) {
        String clanId = clanManager.getPlayerClanId(player.getUniqueId());
        if (clanId == null) {
            player.sendMessage("§cVocê não está em um clan.");
            return;
        }

        List<String> enabledCats = new ArrayList<>();
        for (String cat : Arrays.asList("members", "bank", "beacon", "wars", "raids", "administration")) {
            if (clanManager.isUpdateCategoryEnabled(cat)) enabledCats.add(cat);
        }

        int totalUpdates = clanManager.getUpdateHistoryCount();
        int perPage = 36;
        int maxPage = Math.max(0, (totalUpdates - 1) / perPage);
        if (page > maxPage) page = maxPage;
        if (page < 0) page = 0;

        List<ClanUpdate> updates = updateService.getRecentUpdatesByCategory(clanId, enabledCats, (page + 1) * perPage);
        int startIdx = page * perPage;
        if (startIdx >= updates.size()) {
            player.sendMessage("§cNenhuma atualização encontrada.");
            return;
        }

        Inventory inv = Bukkit.createInventory(null, 54, "§8Histórico de Atualizações");

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm");

        int slot = 0;
        for (int i = startIdx; i < updates.size() && slot < perPage; i++, slot++) {
            ClanUpdate update = updates.get(i);
            String icon = getIcon(update.getType());
            ItemStack item = new ItemStack(Material.PAPER);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setDisplayName("§e" + icon + " " + sdf.format(new Date(update.getTimestamp())));
                List<String> lore = new ArrayList<>();
                lore.add("§7" + update.getDescription());
                if (!update.getPlayerName().isEmpty()) {
                    lore.add("§7Por: §f" + update.getPlayerName());
                }
                meta.setLore(lore);
                item.setItemMeta(meta);
            }
            inv.setItem(slot, item);
        }

        if (page > 0) {
            inv.setItem(45, createItem(Material.ARROW, "§aPágina Anterior"));
        }
        if (page < maxPage) {
            inv.setItem(53, createItem(Material.ARROW, "§aPróxima Página"));
        }

        inv.setItem(49, createItem(Material.OAK_DOOR, "§cFechar"));

        ItemStack fill = createItem(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 45; i < 54; i++) {
            if (inv.getItem(i) == null) inv.setItem(i, fill);
        }

        player.openInventory(inv);
    }

    private String getIcon(UpdateType type) {
        switch (type.getCategory()) {
            case "members": return "§b👤";
            case "bank": return "§6💰";
            case "beacon": return "§d🛡";
            case "wars": return "§c⚔";
            case "raids": return "§4⚔";
            case "administration": return "§e⚙";
            default: return "§7•";
        }
    }

    private ItemStack createItem(Material mat, String name, String... loreLines) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            List<String> lore = new ArrayList<>();
            for (String line : loreLines) lore.add(line);
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }
}
