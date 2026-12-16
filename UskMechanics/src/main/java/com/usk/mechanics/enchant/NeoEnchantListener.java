package com.usk.mechanics.enchant;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.*;

public class NeoEnchantListener implements Listener {

    private static final NamespacedKey SPAWNER_ENTITY_KEY = new NamespacedKey("uskmechanics", "spawner_entity");
    private static final String DEFAULT_TRIAL_LOOT_TABLE = "minecraft:chests/trial_chambers/reward";

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreakSpawner(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (block.getType() != Material.SPAWNER) return;

        Player player = event.getPlayer();
        ItemStack tool = player.getInventory().getItemInMainHand();
        if (!hasEnchantment(tool, "enchantplus:spawner_touch")) return;

        CreatureSpawner state = (CreatureSpawner) block.getState();
        EntityType entityType = state.getSpawnedType();
        if (entityType == null) entityType = EntityType.PIG;

        event.setDropItems(false);
        event.setExpToDrop(0);

        ItemStack spawner = new ItemStack(Material.SPAWNER);
        ItemMeta meta = spawner.getItemMeta();
        meta.getPersistentDataContainer().set(SPAWNER_ENTITY_KEY, PersistentDataType.STRING, entityType.name());
        spawner.setItemMeta(meta);

        block.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5), spawner);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlaceSpawner(BlockPlaceEvent event) {
        ItemStack item = event.getItemInHand();
        Block block = event.getBlock();

        if (item.getType() == Material.SPAWNER) {
            ItemMeta meta = item.getItemMeta();
            if (meta == null) return;

            String entityName = meta.getPersistentDataContainer().get(SPAWNER_ENTITY_KEY, PersistentDataType.STRING);
            if (entityName == null) return;

            if (block.getType() != Material.SPAWNER) return;

            CreatureSpawner state = (CreatureSpawner) block.getState();
            try {
                state.setSpawnedType(EntityType.valueOf(entityName));
                state.update(true, false);
            } catch (Exception ignored) {}
            return;
        }

        if (item.getType() == Material.TRIAL_SPAWNER) {
            fixTrialSpawnerLootTable(block);
        }
    }

    private void fixTrialSpawnerLootTable(Block block) {
        Location loc = block.getLocation();
        String cmd = String.format(
            "data merge block %d %d %d {\"loot_table\":\"%s\"}",
            loc.getBlockX(), loc.getBlockY(), loc.getBlockZ(),
            DEFAULT_TRIAL_LOOT_TABLE
        );
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
    }

    public void fixAllLoadedTrialSpawners() {
        for (World world : Bukkit.getWorlds()) {
            for (org.bukkit.Chunk chunk : world.getLoadedChunks()) {
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        for (int y = world.getMinHeight(); y < world.getMaxHeight(); y++) {
                            Block b = chunk.getBlock(x, y, z);
                            if (b.getType() == Material.TRIAL_SPAWNER) {
                                fixTrialSpawnerLootTable(b);
                            }
                        }
                    }
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreakBlock(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (player.isSneaking()) return;

        ItemStack tool = player.getInventory().getItemInMainHand();
        if (!hasEnchantment(tool, "enchantplus:miningplus")) return;

        Block block = event.getBlock();
        if (block.getType().getHardness() < 0) return;

        BlockFace facing = getFacing(player);
        Set<Block> toBreak = get3x3(block, facing);
        toBreak.remove(block);

        for (Block adj : toBreak) {
            if (adj.getType().isAir() || adj.getType().getHardness() < 0) continue;
            adj.breakNaturally(tool);
        }
    }

    private boolean hasEnchantment(ItemStack item, String key) {
        if (item == null || item.getItemMeta() == null) return false;
        Enchantment ench = Enchantment.getByKey(NamespacedKey.fromString(key));
        if (ench == null) return false;
        return item.containsEnchantment(ench);
    }

    private BlockFace getFacing(Player player) {
        float yaw = player.getLocation().getYaw() % 360;
        if (yaw < 0) yaw += 360;
        float pitch = player.getLocation().getPitch();

        if (pitch > 45) return BlockFace.DOWN;
        if (pitch < -45) return BlockFace.UP;
        if (yaw < 45 || yaw >= 315) return BlockFace.SOUTH;
        if (yaw >= 45 && yaw < 135) return BlockFace.WEST;
        if (yaw >= 135 && yaw < 225) return BlockFace.NORTH;
        return BlockFace.EAST;
    }

    private Set<Block> get3x3(Block center, BlockFace facing) {
        Set<Block> blocks = new HashSet<>();
        BlockFace axis1, axis2;

        switch (facing) {
            case UP:
            case DOWN:
                axis1 = BlockFace.NORTH;
                axis2 = BlockFace.EAST;
                break;
            case NORTH:
            case SOUTH:
                axis1 = BlockFace.UP;
                axis2 = BlockFace.EAST;
                break;
            case EAST:
            case WEST:
                axis1 = BlockFace.UP;
                axis2 = BlockFace.NORTH;
                break;
            default:
                return blocks;
        }

        for (int d1 = -1; d1 <= 1; d1++) {
            for (int d2 = -1; d2 <= 1; d2++) {
                blocks.add(center.getRelative(axis1, d1).getRelative(axis2, d2));
            }
        }
        return blocks;
    }
}
