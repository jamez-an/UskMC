package com.usk.bedrockassist.listener;

import com.usk.bedrockassist.UskBedrockAssist;
import com.usk.bedrockassist.form.ClanFormHandler;
import com.usk.bedrockassist.form.HomeFormHandler;
import com.usk.bedrockassist.form.PayFormHandler;
import com.usk.bedrockassist.form.TpaFormHandler;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class CommandInterceptor implements Listener {

    private final UskBedrockAssist plugin;
    private final Map<String, String> commandToForm;
    private final Set<UUID> processingCommands;

    public CommandInterceptor(UskBedrockAssist plugin) {
        this.plugin = plugin;
        this.commandToForm = new ConcurrentHashMap<>();
        this.processingCommands = new HashSet<>();
        loadCommandMappings();
    }

    private void loadCommandMappings() {
        commandToForm.clear();

        if (!plugin.getConfig().getBoolean("command-interception.enabled", true)) return;

        List<String> commands = plugin.getConfig().getStringList("command-interception.commands");
        for (String cmd : commands) {
            String formId = mapCommandToForm(cmd);
            if (formId != null) {
                commandToForm.put(cmd.toLowerCase(), formId);
            }
        }

        // Ensure assist is always mapped (universal command from config)
        commandToForm.putIfAbsent("assist", "main");
    }

    private String mapCommandToForm(String command) {
        return switch (command.toLowerCase()) {
            case "shop" -> "economia";
            case "ah", "auction" -> "economia";
            case "warps", "warp" -> "main";
            case "homes", "home" -> "homes";
            case "clan", "clans" -> "main";
            case "kits", "kit" -> "main";
            case "balance", "money", "eco" -> "economia";
            case "pay" -> "economia";
            case "events" -> "main";
            case "menu", "mainmenu", "bedrockmenu", "assist" -> "main";
            default -> command;
        };
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        if (!plugin.getConfig().getBoolean("command-interception.enabled", true)) return;

        Player player = event.getPlayer();

        if (!plugin.getFloodgateUtil().shouldUseForms(player)) return;

        // Re-entry guard: if we're already processing a command for this player,
        // let it pass through to avoid infinite loops
        if (!processingCommands.add(player.getUniqueId())) return;

        try {
            handleCommand(event, player);
        } finally {
            processingCommands.remove(player.getUniqueId());
        }
    }

    private void handleCommand(PlayerCommandPreprocessEvent event, Player player) {
        String message = event.getMessage();
        String[] parts = message.substring(1).split(" ");
        String command = parts[0].toLowerCase();

        // Never intercept /ah or /auction
        if ("ah".equals(command) || "auction".equals(command)) return;

        // Always intercept these commands regardless of config.yml list
        if ("pay".equals(command) || "homes".equals(command) || "home".equals(command)
                || "clan".equals(command) || "clans".equals(command) || "assist".equals(command)
                || "tpa".equals(command) || "tpahere".equals(command)
                || "tpaccept".equals(command) || "back".equals(command)
                || "teleportes".equals(command) || "tpmenu".equals(command)
                || "suporte".equals(command)) {

            if ("pay".equals(command) && parts.length > 1) return;
            if (("homes".equals(command) || "home".equals(command)) && parts.length > 1) return;
            if (("clan".equals(command) || "clans".equals(command)) && parts.length > 1) return;
            if ("tpa".equals(command) && parts.length > 1) return;
            if ("tpahere".equals(command) && parts.length > 1) return;

            event.setCancelled(true);

            if (plugin.getConfigManager().isMenuItemEnabled()) {
                plugin.getBedrockMenuItem().ensureItem(player);
            }

            if ("pay".equals(command)) {
                plugin.getLogger().info("[PayForm] Intercepted /pay from " + player.getName() + " -> opening PayFormHandler");
                new PayFormHandler(plugin).openPayForm(player);
            } else if ("homes".equals(command) || "home".equals(command)) {
                plugin.getLogger().info("[HomeForm] Intercepted /" + command + " from " + player.getName() + " -> opening HomeFormHandler");
                new HomeFormHandler(plugin).openHomeList(player);
            } else if ("clan".equals(command) || "clans".equals(command)) {
                plugin.getLogger().info("[ClanForm] Intercepted /" + command + " from " + player.getName() + " -> opening ClanFormHandler");
                new ClanFormHandler(plugin).openClanMain(player);
            } else if ("tpa".equals(command)) {
                plugin.getLogger().info("[TpaForm] Intercepted /tpa from " + player.getName() + " -> opening TpaFormHandler");
                new TpaFormHandler(plugin).openTpaForm(player);
            } else if ("tpahere".equals(command)) {
                plugin.getLogger().info("[TpaForm] Intercepted /tpahere from " + player.getName() + " -> opening TpaFormHandler");
                new TpaFormHandler(plugin).openTpaHereForm(player);
            } else if ("tpaccept".equals(command)) {
                plugin.getLogger().info("[TpaForm] Intercepted /tpaccept from " + player.getName());
                new TpaFormHandler(plugin).doTpAccept(player);
            } else if ("back".equals(command)) {
                plugin.getLogger().info("[TpaForm] Intercepted /back from " + player.getName());
                new TpaFormHandler(plugin).doBack(player);
            } else if ("teleportes".equals(command) || "tpmenu".equals(command)) {
                plugin.getLogger().info("[TpaForm] Intercepted /" + command + " from " + player.getName() + " -> opening teleport menu");
                new TpaFormHandler(plugin).openTeleportMenu(player);
            } else if ("suporte".equals(command)) {
                plugin.getLogger().info("[Suporte] Intercepted /suporte from " + player.getName());
                player.sendMessage("§a§lSuporte");
                player.sendMessage("§7Para falar com um staff, use o chat ou entre em nosso Discord.");
                player.sendMessage("§7Discord: §fdiscord.gg/seuservidor");
            } else {
                plugin.getFormManager().openForm(player, "main");
            }
            return;
        }

        // Check config-based mappings for other commands
        String formId = commandToForm.get(command);
        if (formId == null) {
            for (Map.Entry<String, String> entry : commandToForm.entrySet()) {
                if (command.equals(entry.getKey())) {
                    formId = entry.getValue();
                    break;
                }
            }
        }

        if (formId != null) {
            event.setCancelled(true);

            if (plugin.getConfigManager().isMenuItemEnabled()) {
                plugin.getBedrockMenuItem().ensureItem(player);
            }

            plugin.getFormManager().openForm(player, formId);

            if (plugin.getConfigManager().logCommands()) {
                plugin.getLogger().info("Intercepted command /" + command + " from " + player.getName() + " -> form " + formId);
            }
        }
    }

    public void addMapping(String command, String formId) {
        commandToForm.put(command.toLowerCase(), formId);
    }

    public void removeMapping(String command) {
        commandToForm.remove(command.toLowerCase());
    }

    public Map<String, String> getMappings() {
        return Map.copyOf(commandToForm);
    }
}