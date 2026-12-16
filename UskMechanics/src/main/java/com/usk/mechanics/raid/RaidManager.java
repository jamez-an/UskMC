package com.usk.mechanics.raid;

import com.usk.mechanics.UskMechanics;
import com.usk.mechanics.arena.Arena;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;
import java.util.stream.Collectors;

public class RaidManager {

    public enum RaidState {
        INACTIVE, COUNTDOWN, ACTIVE, CLEANUP
    }

    private final UskMechanics plugin;
    private final Map<UUID, BossEntity> activeBosses;
    private final Map<String, RaidConfig> raidConfigs;
    private RaidState state;
    private BossType currentBossType;
    private String activeArenaName;
    private Arena activeArena;
    private Location raidSpawnLocation;
    private int countdownSeconds;
    private int nextSpawnIndex;
    private BukkitRunnable tickTask;
    private final Set<UUID> raidPlayers;

    public RaidManager(UskMechanics plugin) {
        this.plugin = plugin;
        this.activeBosses = new HashMap<>();
        this.raidConfigs = new HashMap<>();
        this.raidPlayers = new HashSet<>();
        this.state = RaidState.INACTIVE;
        loadConfigs();
    }

    public void start() {
        tickTask = new BukkitRunnable() {
            @Override
            public void run() { tick(); checkSchedule(); }
        };
        tickTask.runTaskTimer(plugin, 20L, 20L);
    }

    private void checkSchedule() {
        if (state != RaidState.INACTIVE) return;
        if (!plugin.getConfig().getBoolean("raid.schedule.enabled", false)) return;

        long interval = plugin.getConfig().getLong("raid.schedule.interval-minutes", 0);
        if (interval > 0) {
            long lastRaid = plugin.getConfig().getLong("raid.schedule.last-raid-time", 0);
            long now = System.currentTimeMillis();
            if (lastRaid == 0 || (now - lastRaid) >= interval * 60 * 1000L) {
                BossType type = pickScheduledBoss();
                if (startRaid(type)) {
                    plugin.getConfig().set("raid.schedule.last-raid-time", now);
                    plugin.saveConfig();
                }
            }
            return;
        }

        List<String> times = plugin.getConfig().getStringList("raid.schedule.times");
        if (times.isEmpty()) return;

        java.time.LocalTime now = java.time.LocalTime.now();
        String lastTriggered = plugin.getConfig().getString("raid.schedule.last-triggered", "");

        for (String time : times) {
            try {
                java.time.LocalTime scheduled = java.time.LocalTime.parse(time);
                if (isTimeToTrigger(now, scheduled, lastTriggered, time)) {
                    String bossOverride = plugin.getConfig().getString("raid.schedule.boss-override." + time);
                    BossType type = bossOverride != null ? BossType.valueOf(bossOverride) : pickScheduledBoss();
                    if (startRaid(type)) {
                        plugin.getConfig().set("raid.schedule.last-triggered", time);
                        plugin.saveConfig();
                    }
                    return;
                }
            } catch (Exception ignored) {}
        }
    }

    private boolean isTimeToTrigger(java.time.LocalTime now, java.time.LocalTime scheduled, String lastTriggered, String timeStr) {
        if (lastTriggered.equals(timeStr)) return false;
        if (now.isBefore(scheduled)) return false;
        if (lastTriggered.isEmpty()) {
            long diff = java.time.Duration.between(scheduled, now).toMinutes();
            return diff >= 0 && diff <= 2;
        }
        try {
            java.time.LocalTime last = java.time.LocalTime.parse(lastTriggered);
            return last.isBefore(scheduled) && !now.isBefore(scheduled);
        } catch (Exception e) {
            return true;
        }
    }

    private BossType pickScheduledBoss() {
        String override = plugin.getConfig().getString("raid.schedule.boss-override.default");
        if (override != null) {
            try { return BossType.valueOf(override); } catch (Exception ignored) {}
        }
        List<BossType> types = Arrays.asList(BossType.values());
        return types.get(new Random().nextInt(types.size()));
    }

    public void stop() {
        if (tickTask != null) tickTask.cancel();
        endRaid(true);
    }

    private void tick() {
        if (state != RaidState.ACTIVE) return;

        Iterator<Map.Entry<UUID, BossEntity>> it = activeBosses.entrySet().iterator();
        while (it.hasNext()) {
            BossEntity boss = it.next().getValue();
            if (!boss.isActive()) {
                plugin.getLogger().info("Boss " + boss.getType().name() + " removido do mapa de ativos (morreu)");
                boss.removeAllBossBarViewers();
                boss.destroy();
                it.remove();
                continue;
            }
            boss.tick();
            boss.updateBossBar();
            for (UUID uid : raidPlayers) {
                Player p = Bukkit.getPlayer(uid);
                if (p != null) boss.addBossBarViewer(p);
            }
        }

        if (activeBosses.isEmpty() && state == RaidState.ACTIVE) {
            plugin.getLogger().info("Nenhum boss ativo, finalizando raid...");
            endRaid(false);
        }
    }

    public boolean startRaid(BossType bossType) {
        RaidConfig config = raidConfigs.get(bossType.name());
        if (config != null && config.arena != null && !config.arena.isEmpty()) {
            if (plugin.getArenaManager() != null && plugin.getArenaManager().getArena(config.arena) != null) {
                return startRaidInArena(bossType, config.arena);
            }
        }
        return startRaid(bossType, null);
    }

    public boolean spawnBossInstant(BossType bossType) {
        RaidConfig config = raidConfigs.get(bossType.name());
        if (config != null && config.arena != null && !config.arena.isEmpty()) {
            if (plugin.getArenaManager() != null && plugin.getArenaManager().getArena(config.arena) != null) {
                return spawnBossInstantInArena(bossType, config.arena);
            }
        }
        return spawnBossInstant(bossType, null);
    }

    public boolean startRaidInArena(BossType bossType, String arenaName) {
        if (plugin.getArenaManager() == null) return startRaid(bossType);
        Arena arena = plugin.getArenaManager().getArena(arenaName);
        if (arena == null) return false;
        World world = Bukkit.getWorld(arena.getWorldName());
        if (world == null) return false;
        plugin.getArenaManager().captureSnapshot(arenaName);
        activeArenaName = arenaName;
        activeArena = arena;
        return startRaid(bossType, arena.getSpawnCenter(world));
    }

    public boolean spawnBossInstantInArena(BossType bossType, String arenaName) {
        if (plugin.getArenaManager() == null) return spawnBossInstant(bossType, null);
        Arena arena = plugin.getArenaManager().getArena(arenaName);
        if (arena == null) return false;
        World world = Bukkit.getWorld(arena.getWorldName());
        if (world == null) return false;
        plugin.getArenaManager().captureSnapshot(arenaName);
        activeArenaName = arenaName;
        activeArena = arena;
        return spawnBossInstant(bossType, arena.getSpawnCenter(world));
    }

    public boolean spawnBossInstant(BossType bossType, Location customLocation) {
        if (state == RaidState.ACTIVE) return false;

        if (customLocation == null) {
            RaidConfig config = raidConfigs.get(bossType.name());
            if (config != null && config.arena != null && !config.arena.isEmpty()
                && plugin.getArenaManager() != null && plugin.getArenaManager().getArena(config.arena) != null) {
                return spawnBossInstantInArena(bossType, config.arena);
            }
        }

        final Location spawnLoc;
        if (customLocation != null) {
            spawnLoc = customLocation;
        } else {
            RaidConfig config = raidConfigs.get(bossType.name());
            if (config != null && config.spawnWorld != null) {
                World world = Bukkit.getWorld(config.spawnWorld);
                if (world != null) {
                    spawnLoc = new Location(world, config.spawnX, config.spawnY, config.spawnZ);
                } else {
                    spawnLoc = Bukkit.getWorlds().get(0).getSpawnLocation().add(0, 10, 0);
                }
            } else {
                spawnLoc = Bukkit.getWorlds().get(0).getSpawnLocation().add(0, 10, 0);
            }
        }

        this.raidSpawnLocation = spawnLoc;
        state = RaidState.ACTIVE;
        currentBossType = bossType;
        nextSpawnIndex = 0;
        raidPlayers.clear();
        spawnBoss(bossType, spawnLoc);
        Bukkit.broadcastMessage("§c§l⚔ " + bossType.getDisplayName() + " §capareceu!");
        broadcastRaidJoin();
        return true;
    }

    public boolean startRaid(BossType bossType, Location customLocation) {
        if (state != RaidState.INACTIVE) return false;

        if (customLocation == null) {
            RaidConfig config = raidConfigs.get(bossType.name());
            if (config != null && config.arena != null && !config.arena.isEmpty()
                && plugin.getArenaManager() != null && plugin.getArenaManager().getArena(config.arena) != null) {
                return startRaidInArena(bossType, config.arena);
            }
        }

        final Location spawnLoc;
        if (customLocation != null) {
            spawnLoc = customLocation;
        } else {
            RaidConfig config = raidConfigs.get(bossType.name());
            if (config != null && config.spawnWorld != null) {
                World world = Bukkit.getWorld(config.spawnWorld);
                if (world != null) {
                    spawnLoc = new Location(world, config.spawnX, config.spawnY, config.spawnZ);
                } else {
                    spawnLoc = Bukkit.getWorlds().get(0).getSpawnLocation().add(0, 10, 0);
                }
            } else {
                spawnLoc = Bukkit.getWorlds().get(0).getSpawnLocation().add(0, 10, 0);
            }
        }

        this.raidSpawnLocation = spawnLoc;
        state = RaidState.COUNTDOWN;
        currentBossType = bossType;
        countdownSeconds = plugin.getConfig().getInt("raid.countdown-seconds", 30);

        Bukkit.broadcastMessage("");
        Bukkit.broadcastMessage("§c§l⚔ BOSS RAID ⚔");
        Bukkit.broadcastMessage("§7Um §c" + bossType.getDisplayName() + " §7aparecerá em §e" + countdownSeconds + "s§7!");
        Bukkit.broadcastMessage("§7Use §e/raid §7para entrar na arena e enfrentá-lo!");
        Bukkit.broadcastMessage("");

        new BukkitRunnable() {
            int remaining = countdownSeconds;
            @Override
            public void run() {
                if (state != RaidState.COUNTDOWN || remaining <= 0) {
                    if (remaining <= 0) {
                        spawnBoss(bossType, spawnLoc);
                        state = RaidState.ACTIVE;
                        Bukkit.broadcastMessage("");
                        Bukkit.broadcastMessage("§c§l⚔ " + bossType.getDisplayName() + " §capareceu! Enfrente-o!");
                        broadcastRaidJoin();
                        Bukkit.broadcastMessage("");
                    }
                    this.cancel();
                    return;
                }
                if (remaining % 10 == 0 || remaining <= 5) {
                    Bukkit.broadcastMessage("§c§l" + remaining + "s §7para o boss aparecer!");
                }
                remaining--;
            }
        }.runTaskTimer(plugin, 20L, 20L);

        return true;
    }

    private void spawnBoss(BossType bossType, Location location) {
        World world = location.getWorld();
        if (world == null) return;

        Location spawnLoc = location.clone().add(0, 3, 0);
        this.raidSpawnLocation = spawnLoc;

        org.bukkit.entity.EntityType entityType = bossType.getEntityType();

        LivingEntity entity = (LivingEntity) world.spawnEntity(spawnLoc, entityType);
        RaidConfig config = raidConfigs.get(bossType.name());

        if (entity instanceof org.bukkit.entity.Wither wither) {
            wither.setInvulnerableTicks(0);
            org.bukkit.boss.BossBar bar = wither.getBossBar();
            if (bar != null) bar.setVisible(false);
        }

        double targetHealth = (config != null && config.healthOverride > 0)
            ? config.healthOverride : bossType.getBaseHealth();
        org.bukkit.attribute.AttributeInstance maxHpAttr = entity.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH);
        if (maxHpAttr != null) {
            maxHpAttr.setBaseValue(targetHealth);
        }
        entity.setHealth(targetHealth);

        String displayName = (config != null && config.displayNameOverride != null)
            ? config.displayNameOverride
            : bossType.getDisplayName();
        displayName = org.bukkit.ChatColor.translateAlternateColorCodes('&', displayName);
        entity.setCustomName(displayName);
        entity.setCustomNameVisible(true);
        entity.setRemoveWhenFarAway(false);
        entity.setPersistent(true);

        if (entity instanceof org.bukkit.entity.Mob mob) {
            mob.setAware(true);
            mob.setAI(true);
        }

        BossEntity boss = new BossEntity(entity, bossType, plugin);
        activeBosses.put(entity.getUniqueId(), boss);

        for (UUID uid : raidPlayers) {
            Player p = Bukkit.getPlayer(uid);
            if (p != null) boss.addBossBarViewer(p);
        }

        plugin.getLogger().info("Spawned boss " + bossType.name() + " with " + entity.getHealth() + "/" + targetHealth + " HP");
    }

    public void onBossDeath(BossEntity boss) {
        boss.removeAllBossBarViewers();

        List<Map.Entry<UUID, Double>> ranking = boss.getDamageRanking();
        double totalDamage = boss.getTotalDamageDealt();

        plugin.getLogger().info("onBossDeath: " + boss.getType().name() + " totalDamage=" + totalDamage + " rankingSize=" + ranking.size() + " economy=" + (plugin.getEconomy() != null));

        Bukkit.broadcastMessage("");
        Bukkit.broadcastMessage("§c§l⚔ " + boss.getType().getDisplayName() + " §cfoi derrotado!");
        Bukkit.broadcastMessage("§7Ranking de dano:");

        for (int i = 0; i < Math.min(10, ranking.size()); i++) {
            Map.Entry<UUID, Double> entry = ranking.get(i);
            Player p = Bukkit.getPlayer(entry.getKey());
            String name = p != null ? p.getName() : "Desconhecido";
            double pct = totalDamage > 0 ? (entry.getValue() / totalDamage) * 100 : 0;
            Bukkit.broadcastMessage("§6#" + (i + 1) + " §e" + name + " §7- " + String.format("%.1f", pct) + "% do dano");
        }

        double totalReward = boss.getType().getBaseReward();
        RaidConfig config = raidConfigs.get(boss.getType().name());
        if (config != null && config.rewardMultiplier != 1.0) totalReward *= config.rewardMultiplier;

        if (totalDamage > 0 && !ranking.isEmpty() && plugin.getEconomy() != null) {
            for (Map.Entry<UUID, Double> entry : ranking) {
                Player p = Bukkit.getPlayer(entry.getKey());
                if (p == null || !p.isOnline()) continue;
                double share = (entry.getValue() / totalDamage) * totalReward;
                if (share < 0.01) continue;
                plugin.getEconomy().depositPlayer(p, share);
                p.sendMessage("§6Você recebeu §e$" + String.format("%.2f", share) + " §6pelo dano causado ao boss!");
            }
            Bukkit.broadcastMessage("§7Total distribuído: §e$" + String.format("%.0f", totalReward));
        }

        Bukkit.broadcastMessage("");
        boss.destroy();
    }

    public boolean joinRaid(Player player) {
        if (state != RaidState.ACTIVE && state != RaidState.COUNTDOWN) {
            player.sendMessage("§cNão há nenhuma raid ativa no momento.");
            return false;
        }
        if (plugin.getConfig().getBoolean("raid.join-require-permission", false)
            && !player.hasPermission("uskmechanics.raid.join")) {
            player.sendMessage("§cVocê não tem permissão para entrar na raid.");
            return false;
        }
        if (raidSpawnLocation == null || raidSpawnLocation.getWorld() == null) {
            player.sendMessage("§cA localização da raid não está disponível.");
            return false;
        }
        Location spawnLoc = getNextSpawnPoint();
        if (spawnLoc == null) spawnLoc = findSafeLocation(raidSpawnLocation);
        player.teleport(spawnLoc);
        applyKit(player);
        raidPlayers.add(player.getUniqueId());
        player.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.REGENERATION, 200, 0));
        player.sendMessage("§aVocê entrou na raid! Enfrente o boss!");
        return true;
    }

    public void leaveRaid(Player player) {
        Location exitLoc = getRaidExitLocation(player);
        if (exitLoc != null) {
            player.teleport(exitLoc);
        }
        raidPlayers.remove(player.getUniqueId());
        for (BossEntity boss : activeBosses.values()) {
            boss.getBossBar().removePlayer(player);
        }
        player.sendMessage("§7Você saiu da raid.");
    }

    private Location getRaidExitLocation(Player player) {
        World world = Bukkit.getWorld("world");
        if (world != null) return world.getSpawnLocation();
        return player.getWorld().getSpawnLocation();
    }

    private Location getNextSpawnPoint() {
        if (activeArena != null) {
            List<Location> points = activeArena.getSpawnPoints();
            if (!points.isEmpty()) {
                Location loc = points.get(nextSpawnIndex % points.size());
                nextSpawnIndex++;
                return loc.clone();
            }
        }
        if (raidSpawnLocation == null) return null;
        Location fallback = raidSpawnLocation.clone();
        fallback.add(0.5, 1, 0.5);
        return fallback;
    }

    private Location findSafeLocation(Location center) {
        Location loc = center.clone();
        loc.add(0.5, 1, 0.5);
        return loc;
    }

    public void applyKit(Player player) {
        player.getInventory().clear();
        player.getEquipment().clear();
        String path = "raid.kit.items-base64";
        if (!plugin.getConfig().contains(path)) {
            path = "raid.kit.items";
            if (!plugin.getConfig().contains(path)) {
                player.sendMessage("§7Nenhum kit configurado para a raid.");
                return;
            }
        }
        try {
            List<String> encodedItems = plugin.getConfig().getStringList(path);
            for (String b64 : encodedItems) {
                if (b64 == null || b64.isEmpty()) continue;
                java.io.ByteArrayInputStream bais = new java.io.ByteArrayInputStream(java.util.Base64.getDecoder().decode(b64));
                org.bukkit.util.io.BukkitObjectInputStream bois = new org.bukkit.util.io.BukkitObjectInputStream(bais);
                int slot = bois.readInt();
                org.bukkit.inventory.ItemStack item = (org.bukkit.inventory.ItemStack) bois.readObject();
                bois.close();
                if (slot < 0 || slot > 40) continue;
                if (slot == 40) {
                    player.getInventory().setItemInOffHand(item);
                } else {
                    player.getInventory().setItem(slot, item);
                }
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to load raid kit: " + e.getMessage());
        }
        player.updateInventory();
        player.sendMessage("§aKit de raid aplicado!");
    }

    @SuppressWarnings("unchecked")
    public void saveKit(Player player) {
        List<String> encodedItems = new ArrayList<>();
        for (int i = 0; i <= 39; i++) {
            org.bukkit.inventory.ItemStack item = player.getInventory().getItem(i);
            if (item == null || item.getType().isAir()) continue;
            try {
                java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                org.bukkit.util.io.BukkitObjectOutputStream boos = new org.bukkit.util.io.BukkitObjectOutputStream(baos);
                boos.writeInt(i);
                boos.writeObject(item);
                boos.close();
                encodedItems.add(java.util.Base64.getEncoder().encodeToString(baos.toByteArray()));
            } catch (Exception e) {
                plugin.getLogger().warning("Failed to serialize kit item in slot " + i + ": " + e.getMessage());
            }
        }
        org.bukkit.inventory.ItemStack offHand = player.getInventory().getItemInOffHand();
        if (offHand != null && !offHand.getType().isAir()) {
            try {
                java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                org.bukkit.util.io.BukkitObjectOutputStream boos = new org.bukkit.util.io.BukkitObjectOutputStream(baos);
                boos.writeInt(40);
                boos.writeObject(offHand);
                boos.close();
                encodedItems.add(java.util.Base64.getEncoder().encodeToString(baos.toByteArray()));
            } catch (Exception e) {
                plugin.getLogger().warning("Failed to serialize off-hand item: " + e.getMessage());
            }
        }
        plugin.getConfig().set("raid.kit.items-base64", encodedItems);
        plugin.getConfig().set("raid.kit.items", null);
        plugin.saveConfig();
        player.sendMessage("§aKit de raid salvo com " + encodedItems.size() + " itens!");
    }

    private void broadcastRaidJoin() {
        Bukkit.broadcastMessage("§7Digite §e/raid §7para entrar na arena e enfrentar o boss!");
    }

    public void endRaid(boolean force) {
        for (BossEntity boss : activeBosses.values()) {
            boss.destroy();
        }
        activeBosses.clear();
        if (force) {
            Bukkit.broadcastMessage("§c§l⚔ A raid foi encerrada!");
        }
        state = RaidState.INACTIVE;
        currentBossType = null;
        raidSpawnLocation = null;

        Arena arena = activeArena;
        String arenaName = activeArenaName;
        activeArena = null;
        activeArenaName = null;

        plugin.getLogger().info("endRaid(" + force + ") — activeArenaName=" + arenaName);
        restoreActiveArena(arenaName);

        if (arena != null) {
            World world = Bukkit.getWorld(arena.getWorldName());
            if (world != null) {
                plugin.getLogger().info("Limpando itens dropped na arena '" + arena.getName() + "'...");
                int removed = 0;
                for (org.bukkit.entity.Entity e : world.getEntities()) {
                    if (e instanceof org.bukkit.entity.Item && arena.contains(e.getLocation())) {
                        e.remove();
                        removed++;
                    }
                }
                plugin.getLogger().info("Removidos " + removed + " itens dropped da arena.");
            }
        }

        World spawnWorld = Bukkit.getWorld("Spawn");
        Location spawnLoc = spawnWorld != null ? spawnWorld.getSpawnLocation() : Bukkit.getWorlds().get(0).getSpawnLocation();
        new BukkitRunnable() {
            @Override
            public void run() {
                for (UUID uuid : raidPlayers) {
                    Player p = Bukkit.getPlayer(uuid);
                    if (p != null && p.isOnline()) {
                        p.teleport(spawnLoc);
                        p.sendMessage("§aVocê foi teleportado para o spawn.");
                    }
                }
                raidPlayers.clear();
            }
        }.runTaskLater(plugin, 100L);
    }

    private void restoreActiveArena(String arenaName) {
        if (arenaName == null) {
            plugin.getLogger().info("restoreActiveArena: arenaName == null, pulando");
            return;
        }
        if (plugin.getArenaManager() == null) {
            plugin.getLogger().info("restoreActiveArena: ArenaManager == null, pulando");
            return;
        }
        plugin.getLogger().info("Restaurando arena '" + arenaName + "'...");
        plugin.getArenaManager().restoreArena(arenaName, () ->
            plugin.getLogger().info("Arena '" + arenaName + "' totalmente regenerada!")
        );
    }

    private void loadConfigs() {
        raidConfigs.clear();
        for (BossType type : BossType.values()) {
            String path = "raid.bosses." + type.name();
            RaidConfig config = new RaidConfig();
            if (plugin.getConfig().contains(path)) {
                config.spawnWorld = plugin.getConfig().getString(path + ".spawn-world");
                config.spawnX = plugin.getConfig().getDouble(path + ".spawn-x");
                config.spawnY = plugin.getConfig().getDouble(path + ".spawn-y");
                config.spawnZ = plugin.getConfig().getDouble(path + ".spawn-z");
                config.healthOverride = plugin.getConfig().getDouble(path + ".health-override", 0);
                config.displayNameOverride = plugin.getConfig().getString(path + ".display-name");
                double loaded = plugin.getConfig().getDouble(path + ".reward-multiplier", 1.0);
                config.rewardMultiplier = loaded > 0 ? loaded : 1.0;
            }
            config.arena = plugin.getConfig().getString(path + ".arena");
            raidConfigs.put(type.name(), config);
        }
    }

    public void saveConfigFor(BossType type) {
        String path = "raid.bosses." + type.name();
        RaidConfig config = raidConfigs.get(type.name());
        if (config == null) return;
        if (config.spawnWorld != null) plugin.getConfig().set(path + ".spawn-world", config.spawnWorld);
        if (config.arena != null) plugin.getConfig().set(path + ".arena", config.arena);
        else plugin.getConfig().set(path + ".arena", null);
        plugin.getConfig().set(path + ".health-override", config.healthOverride > 0 ? config.healthOverride : null);
        plugin.getConfig().set(path + ".reward-multiplier", config.rewardMultiplier > 0 && config.rewardMultiplier != 1.0 ? config.rewardMultiplier : null);
        plugin.saveConfig();
    }

    public RaidState getState() { return state; }
    public BossType getCurrentBossType() { return currentBossType; }
    public Collection<BossEntity> getActiveBosses() { return activeBosses.values(); }
    public String getActiveArenaName() { return activeArenaName; }
    public Location getRaidSpawnLocation() { return raidSpawnLocation; }

    public boolean isInRaid(Player player) {
        return raidPlayers.contains(player.getUniqueId());
    }

    public Map<UUID, Double> getTotalDamageRanking() {
        Map<UUID, Double> combined = new HashMap<>();
        for (BossEntity boss : activeBosses.values()) {
            for (Map.Entry<UUID, Double> entry : boss.getDamageMap().entrySet()) {
                combined.merge(entry.getKey(), entry.getValue(), Double::sum);
            }
        }
        return combined;
    }

    public RaidConfig getRaidConfig(BossType type) {
        return raidConfigs.get(type.name());
    }

    public boolean bindArena(BossType type, String arenaName) {
        RaidConfig config = raidConfigs.computeIfAbsent(type.name(), k -> new RaidConfig());
        config.arena = arenaName;
        saveConfigFor(type);
        return true;
    }

    public void setBossSpawn(BossType type, Location location) {
        RaidConfig config = raidConfigs.computeIfAbsent(type.name(), k -> new RaidConfig());
        config.spawnWorld = location.getWorld().getName();
        config.spawnX = location.getX();
        config.spawnY = location.getY();
        config.spawnZ = location.getZ();
        saveConfigFor(type);
    }

    public boolean unbindArena(BossType type) {
        RaidConfig config = raidConfigs.get(type.name());
        if (config == null) return false;
        config.arena = null;
        saveConfigFor(type);
        return true;
    }

    public void addScheduledTime(String time, String bossName) {
        List<String> times = plugin.getConfig().getStringList("raid.schedule.times");
        times.add(time);
        plugin.getConfig().set("raid.schedule.times", times);
        if (bossName != null) {
            plugin.getConfig().set("raid.schedule.boss-override." + time, bossName.toUpperCase());
        }
        plugin.saveConfig();
    }

    public void removeScheduledTime(String time) {
        List<String> times = plugin.getConfig().getStringList("raid.schedule.times");
        times.remove(time);
        plugin.getConfig().set("raid.schedule.times", times);
        plugin.getConfig().set("raid.schedule.boss-override." + time, null);
        plugin.saveConfig();
    }

    public List<String> getScheduledTimes() {
        return plugin.getConfig().getStringList("raid.schedule.times");
    }

    private static class RaidConfig {
        String spawnWorld;
        double spawnX, spawnY, spawnZ;
        double healthOverride;
        String displayNameOverride;
        double rewardMultiplier = 1.0;
        String arena;
    }
}
