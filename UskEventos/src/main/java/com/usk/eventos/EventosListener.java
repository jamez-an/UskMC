package com.usk.eventos;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.Base64;
import java.util.List;
import java.util.Random;

public class EventosListener implements Listener {

    private static final NamespacedKey SKIN_ITEM_KEY = new NamespacedKey("uskeventos", "skin_item");
    private static final Random RANDOM = new Random();
    private static final String MINECRAFT_TEXTURES = "textures.minecraft.net";

    private final UskEventos plugin;
    private final MineSkinService mineSkin;

    public EventosListener(UskEventos plugin) {
        this.plugin = plugin;
        this.mineSkin = new MineSkinService();
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getItem() == null || event.getItem().getType() == Material.AIR) return;
        if (event.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_AIR &&
            event.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) return;

        ItemStack item = event.getItem();
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;

        if (!meta.getPersistentDataContainer().has(SKIN_ITEM_KEY, PersistentDataType.BOOLEAN)) return;

        event.setCancelled(true);
        item.setAmount(item.getAmount() - 1);

        List<SkinManager.SkinData> skins = plugin.getSkinManager().getAll();
        if (skins.isEmpty()) {
            event.getPlayer().sendMessage("§cNenhuma skin configurada.");
            return;
        }

        SkinManager.SkinData skin = skins.get(RANDOM.nextInt(skins.size()));
        Player player = event.getPlayer();
        String url = skin.url();
        if (url == null || url.isEmpty()) {
            player.sendMessage("§cURL da skin vazia.");
            return;
        }

        if (url.contains(MINECRAFT_TEXTURES)) {
            applyTextureUrl(player, url, skin.name());
        } else {
            player.sendMessage("§eConvertendo skin...");
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
                MineSkinService.SkinTexture tex = mineSkin.getTexture(url);
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (tex == null) {
                        player.sendMessage("§cFalha ao converter skin. Verifique a URL.");
                        return;
                    }
                    applyProperty(player, tex.value(), tex.signature(), skin.name());
                });
            });
        }
    }

    private void applyTextureUrl(Player player, String url, String skinName) {
        String json = "{\"textures\":{\"SKIN\":{\"url\":\"" + url + "\"}}}";
        String value = Base64.getEncoder().encodeToString(json.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        applyProperty(player, value, null, skinName);
    }

    private void applyProperty(Player player, String value, String signature, String skinName) {
        PlayerProfile profile = Bukkit.createProfile(player.getUniqueId(), player.getName());
        profile.getProperties().add(new ProfileProperty("textures", value, signature));
        player.setPlayerProfile(profile);

        String currentName = player.getPlayerListName();
        player.setPlayerListName(ChatColor.RESET + player.getName());
        if (currentName != null) {
            String finalName = currentName;
            Bukkit.getScheduler().runTaskLater(plugin, () -> player.setPlayerListName(finalName), 2L);
        }

        for (Player online : Bukkit.getOnlinePlayers()) {
            if (!online.equals(player)) {
                online.hidePlayer(plugin, player);
                Bukkit.getScheduler().runTaskLater(plugin, () -> online.showPlayer(plugin, player), 1L);
            }
        }

        player.sendMessage("§aSkin aplicada: " + skinName);
    }

    public static ItemStack createSkinItem(String itemName, List<String> lore, Material material) {
        ItemStack item = new ItemStack(material != null ? material : Material.PLAYER_HEAD);
        ItemMeta meta = item.getItemMeta();
        if (itemName != null) meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', itemName));
        if (lore != null && !lore.isEmpty()) {
            meta.setLore(lore.stream().map(l -> ChatColor.translateAlternateColorCodes('&', l)).toList());
        }
        meta.getPersistentDataContainer().set(SKIN_ITEM_KEY, PersistentDataType.BOOLEAN, true);
        item.setItemMeta(meta);
        return item;
    }
}
