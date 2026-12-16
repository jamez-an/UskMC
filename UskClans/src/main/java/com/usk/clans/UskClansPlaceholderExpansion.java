package com.usk.clans;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

public class UskClansPlaceholderExpansion extends PlaceholderExpansion {

    private final UskClans plugin;

    public UskClansPlaceholderExpansion(UskClans plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getIdentifier() {
        return "uskclans";
    }

    @Override
    public String getAuthor() {
        return "Usk";
    }

    @Override
    public String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        if (player == null) return "";

        ClanPlayer cp = plugin.getClanManager().getOrCreatePlayer(player.getUniqueId());
        Clan clan = (cp.getClanId() != null) ? plugin.getClanManager().getClan(cp.getClanId()) : null;

        if (clan == null) {
            if (params.equalsIgnoreCase("tag")) return "";
            if (params.equalsIgnoreCase("name")) return "Nenhum";
            if (params.equalsIgnoreCase("role")) return "";
            if (params.equalsIgnoreCase("level")) return "0";
            if (params.equalsIgnoreCase("power")) return "0";
            if (params.equalsIgnoreCase("kills")) return "0";
            if (params.equalsIgnoreCase("deaths")) return "0";
            if (params.equalsIgnoreCase("kdr")) return "0.0";
            return "";
        }

        switch (params.toLowerCase()) {
            case "tag": return UskClans.formatTag(clan.getTag());
            case "clan_tag": {
                String format = plugin.getConfig().getString("tag-format.format", "&8[&b%tag%&8]");
                boolean enabled = plugin.getConfig().getBoolean("tag-format.enabled", true);
                if (!enabled || clan == null) return "";
                return format.replace("%tag%", UskClans.formatTag(clan.getTag())).replace("%name%", clan.getName())
                        .replace("&", "§");
            }
            case "formatted_tag": {
                return UskClans.formatTag(clan.getTag());
            }
            case "name": return clan.getName();
            case "role": return cp.getRole().name();
            case "level": return String.valueOf(clan.getLevel());
            case "exp": return String.valueOf(clan.getExp());
            case "expnext": return String.valueOf(clan.getExpForNextLevel());
            case "power": return String.valueOf(clan.getPower());
            case "bank": return String.format("%.2f", clan.getBankBalance());
            case "members": return String.valueOf(clan.getMembers().size());
            case "allies": return String.valueOf(clan.getAllies().size());
            case "rivals": return String.valueOf(clan.getRivalries().size());
            case "wars": return String.valueOf(clan.getActiveWars().size());
            case "kills": return String.valueOf(cp.getKills());
            case "deaths": return String.valueOf(cp.getDeaths());
            case "kdr": return String.format("%.2f", cp.getKdr());
            case "description": return clan.getDescription();
            default: return null;
        }
    }
}