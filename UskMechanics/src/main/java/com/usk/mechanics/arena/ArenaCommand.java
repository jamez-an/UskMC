package com.usk.mechanics.arena;

import com.usk.mechanics.UskMechanics;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.Material;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

public class ArenaCommand implements CommandExecutor, TabCompleter {

    private static final String WAND_TAG = "usk_arena_wand";

    private final UskMechanics plugin;
    private final ArenaManager arenaManager;
    private final Map<UUID, Location> pos1Map;
    private final Map<UUID, Location> pos2Map;

    public ArenaCommand(UskMechanics plugin, ArenaManager arenaManager) {
        this.plugin = plugin;
        this.arenaManager = arenaManager;
        this.pos1Map = new HashMap<>();
        this.pos2Map = new HashMap<>();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "wand":
                return handleWand(sender);
            case "create":
                return handleCreate(sender, args);
            case "delete":
                return handleDelete(sender, args);
            case "list":
                return handleList(sender);
            case "toggle":
                return handleToggle(sender, args);
            case "info":
                return handleInfo(sender, args);
            case "snapshot":
                return handleSnapshot(sender, args);
            case "regen":
                return handleRegen(sender, args);
            case "setspawn":
                return handleSetSpawn(sender, args);
            case "listspawns":
                return handleListSpawns(sender, args);
            case "delspawn":
                return handleDelSpawn(sender, args);
            default:
                sendHelp(sender);
                return true;
        }
    }

    private boolean handleWand(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Apenas jogadores.");
            return true;
        }
        if (!sender.hasPermission("uskmechanics.arena.admin")) {
            sender.sendMessage(ChatColor.RED + "Sem permissão.");
            return true;
        }

        Player player = (Player) sender;
        ItemStack wand = new ItemStack(Material.BLAZE_ROD);
        ItemMeta meta = wand.getItemMeta();
        meta.setDisplayName(ChatColor.GOLD + "Arena Wand");
        meta.getPersistentDataContainer().set(
            new org.bukkit.NamespacedKey("uskmechanics", WAND_TAG),
            org.bukkit.persistence.PersistentDataType.BOOLEAN, true);
        wand.setItemMeta(meta);
        player.getInventory().addItem(wand);
        player.sendMessage(ChatColor.GREEN + "Use o Blaze Rod para selecionar 2 cantos:");
        player.sendMessage(ChatColor.GREEN + "Clique esquerdo = pos1 | Clique direito = pos2");
        return true;
    }

    private boolean handleCreate(CommandSender sender, String[] args) {
        if (!sender.hasPermission("uskmechanics.arena.admin")) {
            sender.sendMessage(ChatColor.RED + "Sem permissão.");
            return true;
        }
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Apenas jogadores.");
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Uso: /arena create <nome>");
            return true;
        }

        Player player = (Player) sender;
        String name = args[1];
        Location pos1 = pos1Map.get(player.getUniqueId());
        Location pos2 = pos2Map.get(player.getUniqueId());

        if (pos1 == null || pos2 == null) {
            player.sendMessage(ChatColor.RED + "Selecione os 2 cantos com a wand primeiro!");
            return true;
        }
        if (!pos1.getWorld().equals(pos2.getWorld())) {
            player.sendMessage(ChatColor.RED + "Os cantos precisam estar no mesmo mundo!");
            return true;
        }

        if (!arenaManager.createArena(name, pos1.getWorld().getName(),
                pos1.getBlockX(), pos1.getBlockY(), pos1.getBlockZ(),
                pos2.getBlockX(), pos2.getBlockY(), pos2.getBlockZ())) {
            player.sendMessage(ChatColor.RED + "Já existe uma arena com esse nome!");
            return true;
        }

        player.sendMessage(ChatColor.GREEN + "Arena '" + name + "' criada com proteção ativada!");
        pos1Map.remove(player.getUniqueId());
        pos2Map.remove(player.getUniqueId());
        return true;
    }

    private boolean handleDelete(CommandSender sender, String[] args) {
        if (!sender.hasPermission("uskmechanics.arena.admin")) {
            sender.sendMessage(ChatColor.RED + "Sem permissão.");
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Uso: /arena delete <nome>");
            return true;
        }
        if (arenaManager.deleteArena(args[1])) {
            sender.sendMessage(ChatColor.GREEN + "Arena '" + args[1] + "' deletada.");
        } else {
            sender.sendMessage(ChatColor.RED + "Arena não encontrada.");
        }
        return true;
    }

    private boolean handleList(CommandSender sender) {
        if (arenaManager.getArenas().isEmpty()) {
            sender.sendMessage(ChatColor.YELLOW + "Nenhuma arena criada.");
            return true;
        }
        sender.sendMessage(ChatColor.GOLD + "=== Arenas ===");
        for (Arena arena : arenaManager.getArenas()) {
            String status = arena.isProtectionEnabled() ? ChatColor.GREEN + "ON" : ChatColor.RED + "OFF";
            sender.sendMessage(ChatColor.YELLOW + arena.getName() + " " + status
                + ChatColor.GRAY + " [" + arena.getX1() + "," + arena.getY1() + "," + arena.getZ1()
                + "] -> [" + arena.getX2() + "," + arena.getY2() + "," + arena.getZ2() + "]"
                + ChatColor.GRAY + " " + arena.getWorldName());
        }
        return true;
    }

    private boolean handleToggle(CommandSender sender, String[] args) {
        if (!sender.hasPermission("uskmechanics.arena.admin")) {
            sender.sendMessage(ChatColor.RED + "Sem permissão.");
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Uso: /arena toggle <nome>");
            return true;
        }
        boolean newState = arenaManager.toggleProtection(args[1]);
        if (newState == false && arenaManager.getArena(args[1]) == null) {
            sender.sendMessage(ChatColor.RED + "Arena não encontrada.");
            return true;
        }
        sender.sendMessage(ChatColor.GREEN + "Proteção da arena '" + args[1] + "': "
            + (newState ? ChatColor.GREEN + "ATIVADA" : ChatColor.RED + "DESATIVADA"));
        return true;
    }

    private boolean handleInfo(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Uso: /arena info <nome>");
            return true;
        }
        Arena arena = arenaManager.getArena(args[1]);
        if (arena == null) {
            sender.sendMessage(ChatColor.RED + "Arena não encontrada.");
            return true;
        }
        sender.sendMessage(ChatColor.GOLD + "=== Arena: " + arena.getName() + " ===");
        sender.sendMessage(ChatColor.YELLOW + "Mundo: " + ChatColor.WHITE + arena.getWorldName());
        sender.sendMessage(ChatColor.YELLOW + "Canto 1: " + ChatColor.WHITE + arena.getX1() + ", " + arena.getY1() + ", " + arena.getZ1());
        sender.sendMessage(ChatColor.YELLOW + "Canto 2: " + ChatColor.WHITE + arena.getX2() + ", " + arena.getY2() + ", " + arena.getZ2());
        sender.sendMessage(ChatColor.YELLOW + "Proteção: " + (arena.isProtectionEnabled() ? ChatColor.GREEN + "ATIVADA" : ChatColor.RED + "DESATIVADA"));
        return true;
    }

    public boolean isWand(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(
            new org.bukkit.NamespacedKey("uskmechanics", WAND_TAG),
            org.bukkit.persistence.PersistentDataType.BOOLEAN);
    }

    public void setPos1(Player player, Location loc) {
        pos1Map.put(player.getUniqueId(), loc);
        player.sendMessage(ChatColor.GREEN + "Pos1 definida: " + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ());
    }

    public void setPos2(Player player, Location loc) {
        pos2Map.put(player.getUniqueId(), loc);
        player.sendMessage(ChatColor.GREEN + "Pos2 definida: " + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ());
    }

    private boolean handleSnapshot(CommandSender sender, String[] args) {
        if (!sender.hasPermission("uskmechanics.arena.admin")) {
            sender.sendMessage(ChatColor.RED + "Sem permissão.");
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Uso: /arena snapshot <nome>");
            return true;
        }
        if (arenaManager.getArena(args[1]) == null) {
            sender.sendMessage(ChatColor.RED + "Arena '" + args[1] + "' não encontrada.");
            return true;
        }
        arenaManager.captureSnapshot(args[1]);
        sender.sendMessage(ChatColor.GREEN + "Snapshot capturado para '" + args[1] + "'!");
        return true;
    }

    private boolean handleRegen(CommandSender sender, String[] args) {
        if (!sender.hasPermission("uskmechanics.arena.admin")) {
            sender.sendMessage(ChatColor.RED + "Sem permissão.");
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Uso: /arena regen <nome>");
            return true;
        }
        String name = args[1];
        if (arenaManager.hasSnapshot(name)) {
            sender.sendMessage(ChatColor.GREEN + "Restaurando arena '" + name + "'...");
            arenaManager.restoreArena(name, () ->
                sender.sendMessage(ChatColor.GREEN + "Arena '" + name + "' regenerada!"));
        } else {
            sender.sendMessage(ChatColor.RED + "Nenhum snapshot encontrado para '" + name + "'");
            sender.sendMessage(ChatColor.YELLOW + "Capture um snapshot com: /arena snapshot <nome>");
        }
        return true;
    }

    private boolean handleSetSpawn(CommandSender sender, String[] args) {
        if (!sender.hasPermission("uskmechanics.arena.admin")) {
            sender.sendMessage(ChatColor.RED + "Sem permissão.");
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Apenas jogadores.");
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Uso: /arena setspawn <arena>");
            return true;
        }
        Arena arena = arenaManager.getArena(args[1]);
        if (arena == null) {
            sender.sendMessage(ChatColor.RED + "Arena '" + args[1] + "' não encontrada.");
            return true;
        }
        arena.addSpawnPoint(player.getLocation());
        arenaManager.saveSpawnPoints(arena);
        sender.sendMessage(ChatColor.GREEN + "Spawn point #" + arena.getSpawnPoints().size() + " adicionado em '"
            + args[1] + "'!");
        return true;
    }

    private boolean handleListSpawns(CommandSender sender, String[] args) {
        if (!sender.hasPermission("uskmechanics.arena.admin")) {
            sender.sendMessage(ChatColor.RED + "Sem permissão.");
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Uso: /arena listspawns <arena>");
            return true;
        }
        Arena arena = arenaManager.getArena(args[1]);
        if (arena == null) {
            sender.sendMessage(ChatColor.RED + "Arena '" + args[1] + "' não encontrada.");
            return true;
        }
        List<Location> spawns = arena.getSpawnPoints();
        if (spawns.isEmpty()) {
            sender.sendMessage(ChatColor.YELLOW + "Nenhum spawn point definido para '" + args[1] + "'.");
            return true;
        }
        sender.sendMessage(ChatColor.GOLD + "=== Spawns: " + args[1] + " ===");
        for (int i = 0; i < spawns.size(); i++) {
            Location loc = spawns.get(i);
            sender.sendMessage(ChatColor.YELLOW + "#" + i + " " + ChatColor.WHITE
                + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ()
                + ChatColor.GRAY + " (" + String.format("%.1f", loc.getYaw()) + "° yaw)");
        }
        return true;
    }

    private boolean handleDelSpawn(CommandSender sender, String[] args) {
        if (!sender.hasPermission("uskmechanics.arena.admin")) {
            sender.sendMessage(ChatColor.RED + "Sem permissão.");
            return true;
        }
        if (args.length < 3) {
            sender.sendMessage(ChatColor.RED + "Uso: /arena delspawn <arena> <id>");
            return true;
        }
        Arena arena = arenaManager.getArena(args[1]);
        if (arena == null) {
            sender.sendMessage(ChatColor.RED + "Arena '" + args[1] + "' não encontrada.");
            return true;
        }
        try {
            int id = Integer.parseInt(args[2]);
            if (arena.removeSpawnPoint(id)) {
                arenaManager.saveSpawnPoints(arena);
                sender.sendMessage(ChatColor.GREEN + "Spawn #" + id + " removido de '" + args[1] + "'.");
            } else {
                sender.sendMessage(ChatColor.RED + "Spawn #" + id + " não existe.");
            }
        } catch (NumberFormatException e) {
            sender.sendMessage(ChatColor.RED + "ID inválido.");
        }
        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "=== Comandos Arena ===");
        sender.sendMessage(ChatColor.YELLOW + "/arena wand " + ChatColor.GRAY + "- pega a wand de seleção");
        sender.sendMessage(ChatColor.YELLOW + "/arena create <nome> " + ChatColor.GRAY + "- cria arena dos cantos selecionados");
        sender.sendMessage(ChatColor.YELLOW + "/arena delete <nome> " + ChatColor.GRAY + "- deleta arena");
        sender.sendMessage(ChatColor.YELLOW + "/arena list " + ChatColor.GRAY + "- lista arenas");
        sender.sendMessage(ChatColor.YELLOW + "/arena snapshot <nome> " + ChatColor.GRAY + "- captura snapshot manual");
        sender.sendMessage(ChatColor.YELLOW + "/arena regen <nome> " + ChatColor.GRAY + "- restaura arena do snapshot");
        sender.sendMessage(ChatColor.YELLOW + "/arena setspawn <arena> " + ChatColor.GRAY + "- adiciona ponto de spawn");
        sender.sendMessage(ChatColor.YELLOW + "/arena listspawns <arena> " + ChatColor.GRAY + "- lista pontos de spawn");
        sender.sendMessage(ChatColor.YELLOW + "/arena delspawn <arena> <id> " + ChatColor.GRAY + "- remove ponto de spawn");
        sender.sendMessage(ChatColor.YELLOW + "/arena info <nome> " + ChatColor.GRAY + "- info da arena");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return Arrays.asList("wand", "create", "delete", "list", "toggle", "info", "snapshot", "regen", "setspawn", "listspawns", "delspawn").stream()
                .filter(s -> s.startsWith(args[0].toLowerCase()))
                .collect(Collectors.toList());
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("delete") || args[0].equalsIgnoreCase("toggle") || args[0].equalsIgnoreCase("info") || args[0].equalsIgnoreCase("snapshot") || args[0].equalsIgnoreCase("regen") || args[0].equalsIgnoreCase("setspawn") || args[0].equalsIgnoreCase("listspawns") || args[0].equalsIgnoreCase("delspawn"))) {
            return arenaManager.getArenas().stream()
                .map(Arena::getName)
                .filter(s -> s.toLowerCase().startsWith(args[1].toLowerCase()))
                .collect(Collectors.toList());
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("delspawn")) {
            Arena arena = arenaManager.getArena(args[1]);
            if (arena != null) {
                List<String> ids = new java.util.ArrayList<>();
                for (int i = 0; i < arena.getSpawnPoints().size(); i++) {
                    ids.add(String.valueOf(i));
                }
                return ids.stream()
                    .filter(s -> s.startsWith(args[2]))
                    .collect(Collectors.toList());
            }
        }
        return java.util.Collections.emptyList();
    }
}
