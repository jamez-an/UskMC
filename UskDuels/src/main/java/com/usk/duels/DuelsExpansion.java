package com.usk.duels;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

/** %uskduels_wins%, _losses%, _draws%, _rating%, _streak%, _best%, _in_match% */
final class DuelsExpansion extends PlaceholderExpansion {
  private final UskDuels plugin;

  DuelsExpansion(UskDuels plugin) {
    this.plugin = plugin;
  }

  @Override
  public String getIdentifier() {
    return "uskduels";
  }

  @Override
  public String getAuthor() {
    return "Usk";
  }

  @Override
  public String getVersion() {
    return plugin.getPluginMeta().getVersion();
  }

  @Override
  public boolean persist() {
    return true;
  }

  @Override
  public String onRequest(OfflinePlayer player, String params) {
    if (player == null) return "";
    if (params.equalsIgnoreCase("in_match")) {
      return String.valueOf(plugin.matches().matchOf(player.getUniqueId()) != null);
    }
    StatsStore.Stats s = plugin.stats().peek(player.getUniqueId());
    int def = plugin.getConfig().getInt("settings.default-rating", 1000);
    return switch (params.toLowerCase(java.util.Locale.ROOT)) {
      case "wins" -> String.valueOf(s == null ? 0 : s.wins);
      case "losses" -> String.valueOf(s == null ? 0 : s.losses);
      case "draws" -> String.valueOf(s == null ? 0 : s.draws);
      case "rating" -> String.valueOf(s == null ? def : s.rating);
      case "streak" -> String.valueOf(s == null ? 0 : s.streak);
      case "best" -> String.valueOf(s == null ? 0 : s.best);
      default -> null;
    };
  }
}
