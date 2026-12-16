package com.usk.assist.config;

import com.usk.assist.UskAssist;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.*;

public class MenuConfig {

    private final UskAssist plugin;
    private FileConfiguration menusConfig;
    private final Map<String, List<MenuItem>> menuItems;
    private final Map<String, ConfigurationSection> menuSections;

    public MenuConfig(UskAssist plugin) {
        this.plugin = plugin;
        this.menuItems = new HashMap<>();
        this.menuSections = new HashMap<>();
        load();
    }

    public void load() {
        File file = new File(plugin.getDataFolder(), "menus.yml");
        menusConfig = YamlConfiguration.loadConfiguration(file);
        menuItems.clear();
        menuSections.clear();

        ConfigurationSection menusSection = menusConfig.getConfigurationSection("menus");
        if (menusSection == null) return;

        for (String menuId : menusSection.getKeys(false)) {
            ConfigurationSection menuSection = menusSection.getConfigurationSection(menuId);
            if (menuSection == null) continue;

            menuSections.put(menuId, menuSection);

            List<MenuItem> items = new ArrayList<>();
            loadItems(menuSection, items);
            menuItems.put(menuId, items);
        }
    }

    private void loadItems(ConfigurationSection menuSection, List<MenuItem> items) {
        ConfigurationSection itemsSection = menuSection.getConfigurationSection("items");
        if (itemsSection != null) {
            for (String itemId : itemsSection.getKeys(false)) {
                ConfigurationSection itemSection = itemsSection.getConfigurationSection(itemId);
                if (itemSection == null) continue;
                items.add(readItem(itemId, itemSection));
            }
            return;
        }

        List<Map<?, ?>> itemsList = menuSection.getMapList("items");
        for (Map<?, ?> map : itemsList) {
            Map<String, Object> itemMap = (Map<String, Object>) map;
            String itemId = (String) itemMap.getOrDefault("id", "unknown");
            items.add(readItem(itemId, itemMap));
        }
    }

    private MenuItem readItem(String itemId, Map<String, Object> itemMap) {
        MenuItem item = new MenuItem();
        item.id = itemId;
        item.slot = getInt(itemMap, "slot", 0);
        item.material = getString(itemMap, "material", "STONE");
        item.name = getString(itemMap, "name", "Item");
        item.lore = getStringList(itemMap, "lore");
        item.permission = getString(itemMap, "permission", "");
        item.visibleIf = getString(itemMap, "visible-if", "");
        item.skullTexture = getString(itemMap, "skull-texture", "");

        Map<String, Object> actionMap = (Map<String, Object>) itemMap.get("action");
        if (actionMap != null) {
            item.actionType = getString(actionMap, "type", "NONE");
            item.action = getString(actionMap, "command", "");
            item.menuTarget = getString(actionMap, "menu", "");
            item.message = getString(actionMap, "message", "");
        }
        return item;
    }

    private MenuItem readItem(String itemId, ConfigurationSection section) {
        MenuItem item = new MenuItem();
        item.id = itemId;
        item.slot = section.getInt("slot", 0);
        item.material = section.getString("material", "STONE");
        item.name = section.getString("name", "Item");
        item.lore = section.getStringList("lore");
        item.permission = section.getString("permission", "");
        item.visibleIf = section.getString("visible-if", "");
        item.skullTexture = section.getString("skull-texture", "");

        ConfigurationSection actionSection = section.getConfigurationSection("action");
        if (actionSection != null) {
            item.actionType = actionSection.getString("type", "NONE");
            item.action = actionSection.getString("command", "");
            item.menuTarget = actionSection.getString("menu", "");
            item.message = actionSection.getString("message", "");
        }
        return item;
    }

    private int getInt(Map<String, Object> map, String key, int def) {
        return map.containsKey(key) ? ((Number) map.get(key)).intValue() : def;
    }

    private String getString(Map<String, Object> map, String key, String def) {
        return map.containsKey(key) ? (String) map.get(key) : def;
    }

    @SuppressWarnings("unchecked")
    private List<String> getStringList(Map<String, Object> map, String key) {
        Object val = map.get(key);
        if (val instanceof List) return (List<String>) val;
        return new ArrayList<>();
    }

    public List<MenuItem> getItems(String menuId) {
        return menuItems.getOrDefault(menuId, Collections.emptyList());
    }

    public ConfigurationSection getMenuSection(String menuId) {
        return menuSections.get(menuId);
    }

    public String getTitle(String menuId) {
        ConfigurationSection section = menuSections.get(menuId);
        if (section == null) return menuId;
        return section.getString("title", menuId);
    }

    public int getSize(String menuId) {
        ConfigurationSection section = menuSections.get(menuId);
        if (section == null) return 54;
        return section.getInt("size", 54);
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

    public static class MenuItem {
        public String id;
        public int slot;
        public String material;
        public String name;
        public List<String> lore;
        public String actionType;
        public String action;
        public String menuTarget;
        public String message;
        public String permission;
        public String visibleIf;
        public String skullTexture;
    }
}