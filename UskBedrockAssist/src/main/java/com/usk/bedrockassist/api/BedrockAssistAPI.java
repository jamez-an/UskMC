package com.usk.bedrockassist.api;

import com.usk.bedrockassist.UskBedrockAssist;
import com.usk.bedrockassist.form.BedrockForm;
import org.bukkit.entity.Player;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * Public API for UskBedrockAssist
 * Allows other plugins to register custom forms, menus, and buttons
 */
public class BedrockAssistAPI {

    private final UskBedrockAssist plugin;
    private boolean registered = false;

    public BedrockAssistAPI(UskBedrockAssist plugin) {
        this.plugin = plugin;
    }

    /**
     * Check if a player is Bedrock
     */
    public boolean isBedrockPlayer(Player player) {
        return plugin.getFloodgateUtil().isBedrockPlayer(player);
    }

    /**
     * Check if a player should use forms
     */
    public boolean shouldUseForms(Player player) {
        return plugin.getFloodgateUtil().shouldUseForms(player);
    }

    /**
     * Open a form for a Bedrock player
     */
    public void openForm(Player player, String formId) {
        if (shouldUseForms(player)) {
            plugin.getFormManager().openForm(player, formId);
        }
    }

    /**
     * Register a custom form
     */
    public void registerForm(String formId, BedrockForm form) {
        plugin.getFormManager().cacheForm(formId, form);
    }

    /**
     * Unregister a form
     */
    public void unregisterForm(String formId) {
        plugin.getFormManager().removeForm(formId);
    }

    /**
     * Register a command to be intercepted and converted to a form
     */
    public void registerCommandConversion(String command, String formId) {
        plugin.getConfigManager().logCommands();
        // Implementation for command interception
    }

    /**
     * Get the plugin instance
     */
    public UskBedrockAssist getPlugin() {
        return plugin;
    }

    /**
     * Check if API is available
     */
    public boolean isAvailable() {
        return plugin.isEnabled();
    }

    /**
     * Shutdown the API
     */
    public void shutdown() {
        registered = false;
    }

    /**
     * Send a simple message form
     */
    public void sendMessageForm(Player player, String title, String content, String... buttons) {
        // Quick message form implementation
        openSimpleForm(player, title, content, buttons);
    }

    private void openSimpleForm(Player player, String title, String content, String... buttons) {
        // Simplified form for quick messages
        plugin.getLogger().info("Sending simple form to " + player.getName());
    }

    /**
     * Register a custom menu category
     */
    public void registerMenuCategory(String categoryId, String name, String icon) {
        // Register new category in main menu
    }

    /**
     * Add a button to an existing menu
     */
    public void addMenuButton(String menuId, int slot, String name, String icon, String actionType, String action) {
        // Add button to existing menu
    }

    /**
     * Check if player has permission for a button
     */
    public boolean hasPermission(Player player, String permission) {
        if (permission == null || permission.isEmpty()) return true;
        return player.hasPermission(permission);
    }

    /**
     * Parse placeholders for a player
     */
    public String parsePlaceholders(Player player, String text) {
        return plugin.getPlaceholderUtil().parse(player, text);
    }
}