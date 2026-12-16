package com.usk.bedrockassist.config;

import com.usk.bedrockassist.UskBedrockAssist;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.*;

public class MenuConfig {

    private final UskBedrockAssist plugin;
    private FileConfiguration menusConfig;
    private final Map<String, List<MenuButton>> menuButtons;
    private final Map<String, ConfigurationSection> menuSections;

    public MenuConfig(UskBedrockAssist plugin) {
        this.plugin = plugin;
        this.menuButtons = new HashMap<>();
        this.menuSections = new HashMap<>();
        load();
    }

    public void load() {
        File file = new File(plugin.getDataFolder(), "menus.yml");
        if (!file.exists()) {
            plugin.saveResource("menus.yml", false);
        }
        menusConfig = YamlConfiguration.loadConfiguration(file);
        menuButtons.clear();
        menuSections.clear();

        ConfigurationSection menusSection = menusConfig.getConfigurationSection("menus");
        if (menusSection == null) return;

        for (String menuId : menusSection.getKeys(false)) {
            ConfigurationSection menuSection = menusSection.getConfigurationSection(menuId);
            if (menuSection == null) continue;

            menuSections.put(menuId, menuSection);

            List<MenuButton> buttons = new ArrayList<>();
            List<?> rawButtons = menuSection.getMapList("buttons");
            for (Object obj : rawButtons) {
                if (obj instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> map = (Map<String, Object>) obj;
                    MenuButton button = new MenuButton();
                    button.id = (String) map.getOrDefault("id", UUID.randomUUID().toString());
                    button.slot = ((Number) map.getOrDefault("slot", 0)).intValue();
                    button.material = (String) map.getOrDefault("material", "STONE");
                    button.name = (String) map.getOrDefault("name", "Button");
                    button.lore = map.containsKey("lore") ? toStringList(map.get("lore")) : Collections.emptyList();
                    button.permission = (String) map.getOrDefault("permission", "");
                    button.visibleIf = (String) map.getOrDefault("visible-if", "");

                    Object actionObj = map.get("action");
                    if (actionObj instanceof Map) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> actionMap = (Map<String, Object>) actionObj;
                        button.actionType = (String) actionMap.getOrDefault("type", "COMMAND");
                        button.action = (String) actionMap.getOrDefault("command", "");
                        button.formTarget = (String) actionMap.getOrDefault("form", "");
                    } else {
                        button.actionType = "COMMAND";
                        button.action = "";
                        button.formTarget = "";
                    }

                    buttons.add(button);
                }
            }

            menuButtons.put(menuId, buttons);
        }
    }

    @SuppressWarnings("unchecked")
    private List<String> toStringList(Object obj) {
        if (obj instanceof List<?> list) {
            List<String> result = new ArrayList<>();
            for (Object item : list) {
                result.add(String.valueOf(item));
            }
            return result;
        }
        return Collections.emptyList();
    }

    public List<MenuButton> getMainButtons() {
        return menuButtons.getOrDefault("main", Collections.emptyList());
    }

    public List<MenuButton> getButtons(String menuId) {
        return menuButtons.getOrDefault(menuId, Collections.emptyList());
    }

    public ConfigurationSection getMenuConfig(String menuId) {
        return menuSections.get(menuId);
    }

    public String getTitle(String menuId) {
        ConfigurationSection section = menuSections.get(menuId);
        if (section == null) return menuId;
        return section.getString("title", menuId);
    }

    public String getBackground(String menuId) {
        ConfigurationSection section = menuSections.get(menuId);
        if (section == null) return "GRAY_STAINED_GLASS_PANE";
        return section.getString("background", "GRAY_STAINED_GLASS_PANE");
    }

    public boolean isDynamic(String menuId) {
        ConfigurationSection section = menuSections.get(menuId);
        if (section == null) return false;
        return section.getBoolean("dynamic", false);
    }

    public Set<String> getMenuIds() {
        return menuSections.keySet();
    }

    public int getFavoritesLimit() {
        return menusConfig.getInt("favorites.max-favorites", 10);
    }

    public boolean isFavoritesEnabled() {
        return menusConfig.getBoolean("favorites.enabled", true);
    }

    public int getItemsPerPage() {
        return menusConfig.getInt("pagination.items-per-page", 45);
    }

    public static class MenuButton {
        private String id;
        private int slot;
        private String material;
        private String name;
        private List<String> lore;
        private String actionType;
        private String action;
        private String formTarget;
        private String permission;
        private String visibleIf;

        public String getId() { return id; }
        public int getSlot() { return slot; }
        public String getMaterial() { return material; }
        public String getName() { return name; }
        public List<String> getLore() { return lore; }
        public String getActionType() { return actionType; }
        public String getAction() { return action; }
        public String getFormTarget() { return formTarget; }
        public String getPermission() { return permission; }
        public String getVisibleIf() { return visibleIf; }
    }
}