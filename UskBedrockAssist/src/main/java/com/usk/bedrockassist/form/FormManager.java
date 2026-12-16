package com.usk.bedrockassist.form;

import com.usk.bedrockassist.UskBedrockAssist;
import com.usk.bedrockassist.config.MenuConfig;
import com.usk.bedrockassist.form.BedrockForm.FormType;
import com.usk.bedrockassist.form.HomeFormHandler;
import com.usk.bedrockassist.form.PayFormHandler;
import org.bukkit.entity.Player;
import org.geysermc.cumulus.form.SimpleForm;
import org.geysermc.cumulus.response.SimpleFormResponse;
import org.geysermc.floodgate.api.FloodgateApi;
import org.geysermc.floodgate.api.player.FloodgatePlayer;

import java.util.*;

public class FormManager {

    private final UskBedrockAssist plugin;
    private final Map<String, BedrockForm> cachedForms;

    public FormManager(UskBedrockAssist plugin) {
        this.plugin = plugin;
        this.cachedForms = new HashMap<>();
        loadForms();
    }

    private void loadForms() {
        var menuConfig = plugin.getMenuConfig();
        for (String menuId : menuConfig.getMenuIds()) {
            BedrockForm form = buildFormFromConfig(menuId, null);
            if (form != null) {
                cachedForms.put(menuId, form);
            }
        }
    }

    private BedrockForm buildFormFromConfig(String menuId, Player player) {
        var menuConfig = plugin.getMenuConfig();
        String title = menuConfig.getTitle(menuId);
        if (player != null) {
            title = plugin.getPlaceholderUtil().parse(player, title);
        }

        BedrockForm form = new BedrockForm(menuId, title, FormType.SIMPLE);

        List<MenuConfig.MenuButton> buttons = menuConfig.getButtons(menuId);
        for (MenuConfig.MenuButton btn : buttons) {
            if (btn.getPermission() != null && !btn.getPermission().isEmpty()) {
                if (player != null && !player.hasPermission(btn.getPermission())) continue;
            }

            String name = btn.getName();
            if (player != null) {
                name = plugin.getPlaceholderUtil().parse(player, name);
            }

            String iconPath = materialToIcon(btn.getMaterial());
            String actionType = btn.getActionType();
            String action = "FORM".equalsIgnoreCase(actionType) && btn.getFormTarget() != null
                    ? btn.getFormTarget()
                    : btn.getAction();

            form.addButton(name, iconPath, actionType, action);
        }

        return form;
    }

    public void openForm(Player player, String formId) {
        if (!plugin.getFloodgateUtil().shouldUseForms(player)) {
            player.sendMessage("§cApenas jogadores Bedrock podem usar este menu!");
            return;
        }

        BedrockForm form = getForm(formId, player);
        if (form == null) {
            player.sendMessage("§cFormulário não encontrado!");
            return;
        }

        sendCumulusForm(player, form);
    }

    private void sendCumulusForm(Player player, BedrockForm form) {
        try {
            FloodgateApi floodgateApi = FloodgateApi.getInstance();
            FloodgatePlayer floodgatePlayer = floodgateApi.getPlayer(player.getUniqueId());
            if (floodgatePlayer == null) {
                plugin.getLogger().warning("Could not get FloodgatePlayer for " + player.getName());
                return;
            }

            var builder = SimpleForm.builder()
                .title(form.getTitle())
                .content("");

            for (var button : form.getButtons()) {
                builder.button(button.getText());
            }

            builder.validResultHandler((f, response) -> {
                int clicked = response.clickedButtonId();
                handleButtonClick(player, form, clicked);
            });

            floodgatePlayer.sendForm(builder.build());

            if (plugin.getConfigManager().logCommands()) {
                plugin.getLogger().info("Sent form " + form.getFormId() + " to " + player.getName());
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to send form to " + player.getName() + ": " + e.getMessage());
            player.sendMessage("§cErro ao abrir formulário. Tente novamente.");
        }
    }

    private void handleButtonClick(Player player, BedrockForm form, int buttonIndex) {
        List<BedrockForm.BedrockFormButton> buttons = form.getButtons();
        if (buttonIndex < 0 || buttonIndex >= buttons.size()) return;

        BedrockForm.BedrockFormButton button = buttons.get(buttonIndex);
        String actionType = button.getActionType();
        String action = button.getAction();

        switch (actionType.toUpperCase()) {
            case "COMMAND":
                if (action != null && !action.isEmpty()) {
                    if ("homes".equalsIgnoreCase(action) || "home".equalsIgnoreCase(action)) {
                        plugin.getServer().getScheduler().runTask(plugin,
                            () -> new HomeFormHandler(plugin).openHomeList(player));
                    } else {
                        player.performCommand(action);
                    }
                }
                break;
            case "FORM":
                if (action != null && !action.isEmpty()) {
                    plugin.getServer().getScheduler().runTaskLater(plugin, 
                        () -> openForm(player, action), 5L);
                }
                break;
            case "HOMES":
                plugin.getServer().getScheduler().runTask(plugin,
                    () -> new HomeFormHandler(plugin).openHomeList(player));
                break;
            case "PAY":
                plugin.getServer().getScheduler().runTask(plugin,
                    () -> new PayFormHandler(plugin).openPayForm(player));
                break;
            case "DUEL":
                plugin.getServer().getScheduler().runTask(plugin,
                    () -> new DuelFormHandler(plugin).openDuelMenu(player));
                break;
            case "BALANCE":
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    String balance = "§cIndisponível";
                    try {
                        var vault = plugin.getServer().getServicesManager();
                        var econ = vault.getRegistration(net.milkbowl.vault.economy.Economy.class);
                        if (econ != null) {
                            balance = "§e$" + String.format("%.2f", econ.getProvider().getBalance(player));
                        }
                    } catch (Exception e) {
                        plugin.getLogger().warning("Vault error: " + e.getMessage());
                    }
                    FloodgatePlayer fp = FloodgateApi.getInstance().getPlayer(player.getUniqueId());
                    if (fp != null) {
                        fp.sendForm(SimpleForm.builder()
                            .title("§e§lSeu Saldo")
                            .content("§7Saldo atual:\n\n" + balance)
                            .button("§c§lVoltar")
                            .validResultHandler((f, r) -> openForm(player, "economia"))
                            .build());
                    }
                });
                break;
            case "CLOSE":
                break;
            case "NONE":
            default:
                break;
        }
    }

    public BedrockForm getForm(String formId, Player player) {
        BedrockForm cached = cachedForms.get(formId);
        if (cached != null && player != null) {
            return buildFormFromConfig(formId, player);
        }
        if (cached != null) return cached;

        return buildFormFromConfig(formId, player);
    }

    private String materialToIcon(String material) {
        if (material == null || material.isEmpty()) return "";
        return "textures/items/" + material.toLowerCase().replace("_", "") + ".png";
    }

    public void removeForm(String formId) {
        cachedForms.remove(formId);
    }

    public void cacheForm(String formId, BedrockForm form) {
        cachedForms.put(formId, form);
    }

    public void clearCache() {
        cachedForms.clear();
    }

    public void reload() {
        clearCache();
        loadForms();
    }
}