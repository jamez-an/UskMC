package com.usk.servercore.gui;

import com.usk.servercore.UskServerCore;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public class MainMenuGUI {

    private final UskServerCore plugin;

    public MainMenuGUI(UskServerCore plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        MenuHolder holder = new MenuHolder(plugin, "main_menu");
        Inventory inv = Bukkit.createInventory(holder, 45, "§8UskServerCore §7- Menu Principal");
        holder.setInventory(inv);

        int online = Bukkit.getOnlinePlayers().size();
        inv.setItem(4, createItem(Material.PLAYER_HEAD, "§a" + online + " jogador(es) online"));

        // Row 1 (slots 18-26)
        inv.setItem(18, createItem(Material.PLAYER_HEAD, "§aJogadores", "§7Lista de jogadores online"));
        inv.setItem(19, createItem(Material.ENDER_PEARL, "§aTP", "§7Teleportar até um jogador"));
        inv.setItem(20, createItem(Material.CHORUS_FRUIT, "§dTPHere", "§7Trazer um jogador até você"));
        inv.setItem(21, createItem(Material.COMPASS, "§aTP Aleatório", "§7Teleportar para um jogador aleatório"));
        inv.setItem(22, createItem(Material.ANVIL, "§cPunições", "§7Kick, Ban, Jail, Mute, Warn"));
        inv.setItem(23, createItem(Material.ENDER_EYE, "§aVanish", "§7Invisibilidade"));
        inv.setItem(24, createItem(Material.COMPARATOR, "§aConfigurações", "§7Configurações do servidor"));

        // Row 2 (slots 27-35)
        inv.setItem(30, createItem(Material.CHEST, "§aVer Inventário", "§7Ver inventário de um jogador"));
        inv.setItem(31, createItem(Material.ENDER_CHEST, "§aVer Ender Chest", "§7Ver ender chest de um jogador"));
        inv.setItem(32, createItem(Material.GRASS_BLOCK, "§aAlterar Gamemode", "§7Mudar seu gamemode"));

        inv.setItem(44, createItem(Material.BARRIER, "§cFechar", "§7Fechar menu"));

        fillEmpty(inv);
        player.openInventory(inv);
        plugin.getGuiManager().registerOpenMenu(player.getUniqueId(), "main_menu");
    }

    static ItemStack createItem(Material material, String name, String... loreLines) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            List<String> lore = new ArrayList<>();
            for (String line : loreLines) {
                lore.add(line);
            }
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    static void fillEmpty(Inventory inv) {
        ItemStack fill = createItem(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < inv.getSize(); i++) {
            if (inv.getItem(i) == null || inv.getItem(i).getType() == Material.AIR) {
                inv.setItem(i, fill);
            }
        }
    }
}
