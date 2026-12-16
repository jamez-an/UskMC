package com.usk.mechanics.arena;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.List;

public class ArenaSnapshot {

    private final Arena arena;
    private final List<BlockData> blocks;

    public ArenaSnapshot(Arena arena) {
        this.arena = arena;
        this.blocks = new ArrayList<>();
    }

    public void capture() {
        blocks.clear();
        World world = Bukkit.getWorld(arena.getWorldName());
        if (world == null) return;

        for (int x = arena.getX1(); x <= arena.getX2(); x++) {
            for (int y = arena.getY1(); y <= arena.getY2(); y++) {
                for (int z = arena.getZ1(); z <= arena.getZ2(); z++) {
                    Block block = world.getBlockAt(x, y, z);
                    blocks.add(new BlockData(x, y, z, block.getType(), block.getBlockData().getAsString()));
                }
            }
        }
    }

    public void restore(org.bukkit.plugin.Plugin plugin, int blocksPerTick, Runnable onComplete) {
        World world = Bukkit.getWorld(arena.getWorldName());
        if (world == null) {
            plugin.getLogger().warning("ArenaSnapshot.restore: mundo '" + arena.getWorldName() + "' não encontrado");
            if (onComplete != null) onComplete.run();
            return;
        }

        List<BlockData> snapshotCopy = new ArrayList<>(blocks);
        int totalBlocks = snapshotCopy.size();
        int[] index = {0};

        if (totalBlocks == 0) {
            plugin.getLogger().info("ArenaSnapshot.restore: 0 blocos para restaurar em '" + arena.getName() + "'");
            if (onComplete != null) onComplete.run();
            return;
        }

        plugin.getLogger().info("ArenaSnapshot.restore: restaurando " + totalBlocks + " blocos em '" + arena.getName() + "' (" + blocksPerTick + "/tick)");

        new BukkitRunnable() {
            int restoredCount = 0;
            @Override
            public void run() {
                int processed = 0;
                while (index[0] < totalBlocks && processed < blocksPerTick) {
                    BlockData data = snapshotCopy.get(index[0]);
                    Block block = world.getBlockAt(data.x, data.y, data.z);

                    if (block.getType() != data.material
                        || !block.getBlockData().getAsString().equals(data.data)) {
                        block.setType(data.material, false);
                        try {
                            org.bukkit.block.data.BlockData bd = Bukkit.createBlockData(data.data);
                            block.setBlockData(bd, false);
                        } catch (Exception ignored) {}
                        restoredCount++;
                    }

                    index[0]++;
                    processed++;
                }

                if (index[0] >= totalBlocks) {
                    plugin.getLogger().info("Arena '" + arena.getName() + "' regenerada! " + restoredCount + "/" + totalBlocks + " blocos alterados.");
                    Bukkit.broadcastMessage("§aArena " + arena.getName() + " regenerada!");
                    this.cancel();
                    if (onComplete != null) onComplete.run();
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    public int getBlockCount() { return blocks.size(); }

    private static class BlockData {
        final int x, y, z;
        final Material material;
        final String data;

        BlockData(int x, int y, int z, Material material, String data) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.material = material;
            this.data = data;
        }
    }
}
