package com.usk.mechanics.listener;

import com.usk.mechanics.UskMechanics;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.AnimalTamer;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTameEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

public class PetNametagFixListener implements Listener {

    private static final String PET_TEAM = "usk_pets_nopfx";

    private final UskMechanics plugin;
    private final Set<UUID> trackedPets = new HashSet<>();

    private final Pattern bracketPrefix = Pattern.compile("^(§[0-9a-fklmnor])*\\[.*?\\](§[0-9a-fklmnor])*\\s*");
    private final Pattern bracketSuffix = Pattern.compile("\\s*(§[0-9a-fklmnor])*\\[.*?\\](§[0-9a-fklmnor])*$");
    private final Pattern rolePrefix = Pattern.compile("^(OWNER|LEADER|CO-LEADER|MEMBER|RECRUIT|VIP|MVP|ELITE|MOD|ADMIN|STAFF)\\s+", Pattern.CASE_INSENSITIVE);

    public PetNametagFixListener(UskMechanics plugin) {
        this.plugin = plugin;
    }

    public void start() {
        if (!plugin.getConfig().getBoolean("fix-pet-nametags.enabled", true)) return;
        scanExistingEntities();
        int interval = Math.max(5, plugin.getConfig().getInt("fix-pet-nametags.interval", 10));
        new BukkitRunnable() {
            @Override
            public void run() {
                fixPetNametags();
            }
        }.runTaskTimer(plugin, interval, interval);
    }

    private void scanExistingEntities() {
        for (org.bukkit.World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (entity instanceof Tameable && ((Tameable) entity).isTamed()) {
                    trackedPets.add(entity.getUniqueId());
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntityTame(EntityTameEvent event) {
        if (event.getEntity() instanceof Tameable) {
            trackedPets.add(event.getEntity().getUniqueId());
            fixPet(event.getEntity());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntityDeath(EntityDeathEvent event) {
        trackedPets.remove(event.getEntity().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChunkLoad(ChunkLoadEvent event) {
        for (Entity entity : event.getChunk().getEntities()) {
            if (entity instanceof Tameable && ((Tameable) entity).isTamed()) {
                trackedPets.add(entity.getUniqueId());
                fixPet(entity);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
        if (!(event.getRightClicked() instanceof Tameable)) return;
        Tameable pet = (Tameable) event.getRightClicked();
        if (!pet.isTamed()) return;
        trackedPets.add(pet.getUniqueId());
        fixPet((Entity) pet);
    }

    private void fixPetNametags() {
        Set<UUID> toRemove = new HashSet<>();
        for (UUID uuid : trackedPets) {
            Entity entity = Bukkit.getEntity(uuid);
            if (entity == null || !entity.isValid() || !(entity instanceof Tameable)) {
                toRemove.add(uuid); continue;
            }
            Tameable pet = (Tameable) entity;
            if (!pet.isTamed()) { toRemove.add(uuid); continue; }
            fixPet(entity);
        }
        trackedPets.removeAll(toRemove);
    }

    private void fixPet(Entity entity) {
        Tameable pet = (Tameable) entity;
        AnimalTamer owner = pet.getOwner();
        if (!(owner instanceof Player)) return;
        Player ownerPlayer = (Player) owner;

        org.bukkit.scoreboard.Scoreboard board = Bukkit.getScoreboardManager().getMainScoreboard();
        String uuidKey = entity.getUniqueId().toString();
        String typeName = entity.getType().name();
        String nameStrip = entity.getCustomName() != null ? ChatColor.stripColor(entity.getCustomName()) : null;

        // 1) Remove pet from EVERY team (all possible entry identifiers)
        for (org.bukkit.scoreboard.Team team : board.getTeams()) {
            if (team.hasEntry(uuidKey)) team.removeEntry(uuidKey);
            if (nameStrip != null && team.hasEntry(nameStrip)) team.removeEntry(nameStrip);
            if (team.hasEntry(typeName)) team.removeEntry(typeName);
        }

        // 2) Add pet to our dedicated clean team (overrides any TAB team)
        org.bukkit.scoreboard.Team clean = board.getTeam(PET_TEAM);
        if (clean == null) {
            clean = board.registerNewTeam(PET_TEAM);
            clean.setPrefix("");
            clean.setSuffix("");
            clean.setOption(org.bukkit.scoreboard.Team.Option.NAME_TAG_VISIBILITY, org.bukkit.scoreboard.Team.OptionStatus.ALWAYS);
            clean.setOption(org.bukkit.scoreboard.Team.Option.DEATH_MESSAGE_VISIBILITY, org.bukkit.scoreboard.Team.OptionStatus.NEVER);
            clean.setOption(org.bukkit.scoreboard.Team.Option.COLLISION_RULE, org.bukkit.scoreboard.Team.OptionStatus.NEVER);
        }
        clean.addEntry(uuidKey);

        // 3) Strip baked-in prefix/suffix from custom name
        String customName = entity.getCustomName();
        if (customName != null && !customName.isEmpty()) {
            String cleaned = stripAffixes(customName, ownerPlayer);
            if (!cleaned.equals(customName)) {
                entity.setCustomName(cleaned);
            }
        }
    }

    private String stripAffixes(String name, Player owner) {
        // Strip known prefix (owner's DeluxeTags tag or team prefix)
        String prefix = resolveOwnerPrefix(owner);
        if (prefix != null && !prefix.isEmpty()) {
            for (String sep : new String[]{"", "§r", "§f", " "}) {
                if (name.startsWith(prefix + sep)) {
                    name = name.substring((prefix + sep).length()).trim();
                    break;
                }
            }
        }

        // Strip known suffix (owner's team suffix, e.g. clan tag)
        String suffix = resolveOwnerSuffix(owner);
        if (suffix != null && !suffix.isEmpty()) {
            for (String sep : new String[]{"", "§r", "§f", " "}) {
                if (name.endsWith(sep + suffix)) {
                    name = name.substring(0, name.length() - (sep + suffix).length()).trim();
                    break;
                }
            }
        }

        // Strip any colored bracket prefix like "§c[OWNER] " or "§8[BRA] "
        String newName = bracketPrefix.matcher(name).replaceFirst("").trim();
        if (!newName.equals(name)) {
            name = stripAffixes(newName, owner);
        }

        // Strip any colored bracket suffix like " §8[BRA]" or " §c[OWNER]"
        newName = bracketSuffix.matcher(name).replaceFirst("").trim();
        if (!newName.equals(name)) {
            name = stripAffixes(newName, owner);
        }

        // Strip role prefix like "OWNER " or "MEMBER "
        newName = rolePrefix.matcher(name).replaceFirst("").trim();
        if (!newName.equals(name)) {
            name = stripAffixes(newName, owner);
        }

        return name;
    }

    private String resolveOwnerPrefix(Player owner) {
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null && Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            try {
                String tag = me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(owner, "%deluxetags_tag%");
                if (tag != null && !tag.isEmpty() && !tag.equals("%deluxetags_tag%")) {
                    return ChatColor.translateAlternateColorCodes('&', tag);
                }
            } catch (Exception ignored) {}
        }
        org.bukkit.scoreboard.Scoreboard main = Bukkit.getScoreboardManager().getMainScoreboard();
        org.bukkit.scoreboard.Team t = main.getEntryTeam(owner.getName());
        if (t != null) {
            String p = t.getPrefix();
            if (p != null && !p.isEmpty()) return p;
        }
        return null;
    }

    private String resolveOwnerSuffix(Player owner) {
        org.bukkit.scoreboard.Scoreboard main = Bukkit.getScoreboardManager().getMainScoreboard();
        org.bukkit.scoreboard.Team t = main.getEntryTeam(owner.getName());
        if (t != null) {
            String s = t.getSuffix();
            if (s != null && !s.isEmpty()) return s;
        }
        return null;
    }
}
