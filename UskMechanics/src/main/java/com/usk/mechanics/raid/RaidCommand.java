package com.usk.mechanics.raid;

import com.usk.mechanics.UskMechanics;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class RaidCommand implements CommandExecutor, TabCompleter {

    private final UskMechanics plugin;
    private final RaidManager raidManager;

    public RaidCommand(UskMechanics plugin, RaidManager raidManager) {
        this.plugin = plugin;
        this.raidManager = raidManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (sender instanceof Player && raidManager.getState() != RaidManager.RaidState.INACTIVE) {
                return handleJoin(sender);
            }
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "join":
                return handleJoin(sender);
            case "leave":
                return handleLeave(sender);
            case "start":
                return handleStart(sender, args);
            case "spawn":
                return handleSpawn(sender, args);
            case "stop":
                return handleStop(sender);
            case "status":
                return handleStatus(sender);
            case "list":
                return handleList(sender);
            case "setkit":
                return handleSetKit(sender);
            case "bind":
                return handleBind(sender, args);
            case "unbind":
                return handleUnbind(sender, args);
            case "setinterval":
                return handleSetInterval(sender, args);
            case "setbossspawn":
                return handleSetBossSpawn(sender, args);
            case "schedule":
                return handleSchedule(sender, args);
            default:
                if (sender instanceof Player && raidManager.getState() != RaidManager.RaidState.INACTIVE) {
                    return handleJoin(sender);
                }
                sendHelp(sender);
                return true;
        }
    }

    private boolean handleJoin(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Apenas jogadores podem entrar na raid.");
            return true;
        }
        return raidManager.joinRaid(player);
    }

    private boolean handleStart(CommandSender sender, String[] args) {
        if (!sender.hasPermission("uskmechanics.raid.start")) {
            sender.sendMessage(ChatColor.RED + "Sem permissão.");
            return true;
        }

        if (args.length >= 2 && args[1].equalsIgnoreCase("arena")) {
            sender.sendMessage(ChatColor.RED + "Use: /bossraid start <tipo> arena <nome>");
            return true;
        }

        BossType type;
        if (args.length >= 2) {
            try {
                type = BossType.valueOf(args[1].toUpperCase());
            } catch (IllegalArgumentException e) {
                sender.sendMessage(ChatColor.RED + "Boss inválido. Opções: " +
                    Arrays.stream(BossType.values()).map(BossType::name).collect(Collectors.joining(", ")));
                return true;
            }
        } else {
            List<BossType> types = Arrays.asList(BossType.values());
            type = types.get(new java.util.Random().nextInt(types.size()));
            sender.sendMessage(ChatColor.YELLOW + "Nenhum boss especificado. Selecionado: " + type.getDisplayName());
        }

        if (args.length >= 3 && args[2].equalsIgnoreCase("arena") && args.length >= 4) {
            if (!raidManager.startRaidInArena(type, args[3])) {
                sender.sendMessage(ChatColor.RED + "Arena não encontrada ou raid já ativa!");
                return true;
            }
            sender.sendMessage(ChatColor.GREEN + "Raid iniciada com " + type.getDisplayName() + " na arena " + args[3] + "!");
            return true;
        }

        Location loc = (args.length >= 6 && sender instanceof Player)
            ? parseLocation(sender, args[2], args[3], args[4], args[5])
            : null;

        if (!raidManager.startRaid(type, loc)) {
            sender.sendMessage(ChatColor.RED + "Já existe uma raid ativa!");
            return true;
        }

        sender.sendMessage(ChatColor.GREEN + "Raid iniciada com " + type.getDisplayName() + "!");
        return true;
    }

    private boolean handleSpawn(CommandSender sender, String[] args) {
        if (!sender.hasPermission("uskmechanics.raid.start")) {
            sender.sendMessage(ChatColor.RED + "Sem permissão.");
            return true;
        }
        if (!(sender instanceof Player) && args.length < 6) {
            sender.sendMessage(ChatColor.RED + "Console precisa especificar coordenadas: spawn <tipo> <x> <y> <z> <mundo>");
            return true;
        }

        if (args.length >= 2 && args[1].equalsIgnoreCase("arena")) {
            sender.sendMessage(ChatColor.RED + "Use: /bossraid spawn <tipo> arena <nome>");
            return true;
        }

        BossType type;
        if (args.length >= 2) {
            try {
                type = BossType.valueOf(args[1].toUpperCase());
            } catch (IllegalArgumentException e) {
                sender.sendMessage(ChatColor.RED + "Boss inválido. Opções: " +
                    Arrays.stream(BossType.values()).map(BossType::name).collect(Collectors.joining(", ")));
                return true;
            }
        } else {
            type = BossType.WITHER_COLOSSO;
            sender.sendMessage(ChatColor.YELLOW + "Nenhum boss especificado. Selecionado: " + type.getDisplayName());
        }

        Location loc = null;
        if (args.length >= 3 && args[2].equalsIgnoreCase("arena") && args.length >= 4) {
            if (!raidManager.spawnBossInstantInArena(type, args[3])) {
                sender.sendMessage(ChatColor.RED + "Arena não encontrada ou raid já ativa!");
                return true;
            }
            sender.sendMessage(ChatColor.GREEN + type.getDisplayName() + " invocado na arena " + args[3] + "!");
            return true;
        }
        if (args.length >= 6) {
            loc = parseLocation(sender, args[2], args[3], args[4], args[5]);
        } else if (sender instanceof Player) {
            loc = ((Player) sender).getLocation();
        }

        if (loc == null) {
            sender.sendMessage(ChatColor.RED + "Localização inválida.");
            return true;
        }

        if (!raidManager.spawnBossInstant(type, loc)) {
            sender.sendMessage(ChatColor.RED + "Já existe uma raid ativa!");
            return true;
        }

        sender.sendMessage(ChatColor.GREEN + type.getDisplayName() + " invocado!");
        return true;
    }

    private boolean handleStop(CommandSender sender) {
        if (!sender.hasPermission("uskmechanics.raid.stop")) {
            sender.sendMessage(ChatColor.RED + "Sem permissão.");
            return true;
        }
        raidManager.endRaid(true);
        sender.sendMessage(ChatColor.GREEN + "Raid encerrada.");
        return true;
    }

    private boolean handleStatus(CommandSender sender) {
        sender.sendMessage("§6=== Status da Raid ===");
        sender.sendMessage("§7Estado: §f" + raidManager.getState().name());
        if (raidManager.getCurrentBossType() != null) {
            sender.sendMessage("§7Boss: §f" + raidManager.getCurrentBossType().getDisplayName());
        }
        sender.sendMessage("§7Bosses ativos: §f" + raidManager.getActiveBosses().size());
        if (raidManager.getActiveArenaName() != null) {
            sender.sendMessage("§7Arena: §f" + raidManager.getActiveArenaName());
        }
        return true;
    }

    private boolean handleList(CommandSender sender) {
        sender.sendMessage("§6=== Bosses Disponíveis ===");
        for (BossType type : BossType.values()) {
            sender.sendMessage("§e" + type.name() + " §7- " + type.getDisplayName()
                + " §8| HP: " + String.format("%.0f", type.getBaseHealth())
                + " §8| Recompensa: $5.000");
        }
        return true;
    }

    private boolean handleLeave(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Apenas jogadores podem sair da raid.");
            return true;
        }
        raidManager.leaveRaid(player);
        return true;
    }

    private boolean handleSetKit(CommandSender sender) {
        if (!sender.hasPermission("uskmechanics.raid.setkit")) {
            sender.sendMessage(ChatColor.RED + "Sem permissão.");
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Apenas jogadores podem usar este comando.");
            return true;
        }
        raidManager.saveKit(player);
        return true;
    }

    private Location parseLocation(CommandSender sender, String x, String y, String z, String world) {
        try {
            double dx = Double.parseDouble(x);
            double dy = Double.parseDouble(y);
            double dz = Double.parseDouble(z);
            org.bukkit.World w = org.bukkit.Bukkit.getWorld(world);
            if (w == null && sender instanceof Player) w = ((Player) sender).getWorld();
            return w != null ? new Location(w, dx, dy, dz) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private boolean handleBind(CommandSender sender, String[] args) {
        if (!sender.hasPermission("uskmechanics.raid.start")) {
            sender.sendMessage(ChatColor.RED + "Sem permissão.");
            return true;
        }
        if (args.length < 3) {
            sender.sendMessage(ChatColor.RED + "Uso: /bossraid bind <boss> <arena>");
            return true;
        }
        try {
            BossType type = BossType.valueOf(args[1].toUpperCase());
            if (plugin.getArenaManager() == null || plugin.getArenaManager().getArena(args[2]) == null) {
                sender.sendMessage(ChatColor.RED + "Arena '" + args[2] + "' não encontrada.");
                return true;
            }
            raidManager.bindArena(type, args[2]);
            sender.sendMessage(ChatColor.GREEN + "Boss " + type.getDisplayName() + " vinculado à arena '" + args[2] + "'!");
        } catch (IllegalArgumentException e) {
            sender.sendMessage(ChatColor.RED + "Boss inválido.");
        }
        return true;
    }

    private boolean handleUnbind(CommandSender sender, String[] args) {
        if (!sender.hasPermission("uskmechanics.raid.start")) {
            sender.sendMessage(ChatColor.RED + "Sem permissão.");
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Uso: /bossraid unbind <boss>");
            return true;
        }
        try {
            BossType type = BossType.valueOf(args[1].toUpperCase());
            raidManager.unbindArena(type);
            sender.sendMessage(ChatColor.GREEN + "Vínculo do boss " + type.getDisplayName() + " removido!");
        } catch (IllegalArgumentException e) {
            sender.sendMessage(ChatColor.RED + "Boss inválido.");
        }
        return true;
    }

    private boolean handleSetInterval(CommandSender sender, String[] args) {
        if (!sender.hasPermission("uskmechanics.raid.start")) {
            sender.sendMessage(ChatColor.RED + "Sem permissão.");
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Uso: /bossraid setinterval <minutos>");
            return true;
        }
        try {
            long minutes = Long.parseLong(args[1]);
            plugin.getConfig().set("raid.schedule.interval-minutes", minutes);
            plugin.getConfig().set("raid.schedule.enabled", minutes > 0);
            plugin.saveConfig();
            if (minutes > 0) {
                plugin.getConfig().set("raid.schedule.last-raid-time", 0L);
                plugin.saveConfig();
                sender.sendMessage(ChatColor.GREEN + "Intervalo configurado para " + minutes + " minuto(s).");
            } else {
                sender.sendMessage(ChatColor.GREEN + "Intervalo automático desativado.");
            }
        } catch (NumberFormatException e) {
            sender.sendMessage(ChatColor.RED + "Número inválido.");
        }
        return true;
    }

    private boolean handleSetBossSpawn(CommandSender sender, String[] args) {
        if (!sender.hasPermission("uskmechanics.raid.start")) {
            sender.sendMessage(ChatColor.RED + "Sem permissão.");
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Apenas jogadores podem usar este comando.");
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Uso: /bossraid setbossspawn <boss>");
            return true;
        }
        BossType type;
        try {
            type = BossType.valueOf(args[1].toUpperCase());
        } catch (IllegalArgumentException e) {
            sender.sendMessage(ChatColor.RED + "Boss inválido. Opções: " +
                Arrays.stream(BossType.values()).map(BossType::name).collect(Collectors.joining(", ")));
            return true;
        }
        Location loc = player.getLocation();
        raidManager.setBossSpawn(type, loc);
        sender.sendMessage(ChatColor.GREEN + "Spawn do boss " + type.getDisplayName()
            + " definido para sua localização atual (" + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ() + ").");
        return true;
    }

    private boolean handleSchedule(CommandSender sender, String[] args) {
        if (!sender.hasPermission("uskmechanics.raid.start")) {
            sender.sendMessage(ChatColor.RED + "Sem permissão.");
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Uso: /bossraid schedule add <HH:MM> [boss] ou /bossraid schedule remove <HH:MM> ou /bossraid schedule list");
            return true;
        }
        switch (args[1].toLowerCase()) {
            case "add": {
                if (args.length < 3) {
                    sender.sendMessage(ChatColor.RED + "Uso: /bossraid schedule add <HH:MM> [boss]");
                    return true;
                }
                String bossName = args.length >= 4 ? args[3] : null;
                raidManager.addScheduledTime(args[2], bossName);
                sender.sendMessage(ChatColor.GREEN + "Horário " + args[2] + " adicionado ao agendamento!"
                    + (bossName != null ? " (boss: " + bossName + ")" : ""));
                return true;
            }
            case "remove": {
                if (args.length < 3) {
                    sender.sendMessage(ChatColor.RED + "Uso: /bossraid schedule remove <HH:MM>");
                    return true;
                }
                raidManager.removeScheduledTime(args[2]);
                sender.sendMessage(ChatColor.GREEN + "Horário " + args[2] + " removido.");
                return true;
            }
            case "list": {
                List<String> times = raidManager.getScheduledTimes();
                if (times.isEmpty()) {
                    sender.sendMessage(ChatColor.YELLOW + "Nenhum horário agendado.");
                    return true;
                }
                sender.sendMessage("§6=== Horários Agendados ===");
                for (String t : times) {
                    String boss = plugin.getConfig().getString("raid.schedule.boss-override." + t);
                    sender.sendMessage("§e" + t + (boss != null ? " §7- Boss: §f" + boss : ""));
                }
                return true;
            }
            default:
                sender.sendMessage(ChatColor.RED + "Use: add, remove ou list");
                return true;
        }
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage("§6=== Comandos Boss Raid ===");
        sender.sendMessage("§e/raid §7- Entrar na raid ativa");
        sender.sendMessage("§e/raid leave §7- Sair da raid");
        sender.sendMessage("§e/bossraid start [tipo] [arena <nome>] §7- Inicia raid com countdown");
        sender.sendMessage("§e/bossraid spawn [tipo] [arena <nome>|x y z mundo] §7- Invoca imediatamente");
        sender.sendMessage("§e/bossraid stop §7- Encerra a raid");
        sender.sendMessage("§e/bossraid status §7- Estado atual");
        sender.sendMessage("§e/bossraid list §7- Bosses disponíveis");
        sender.sendMessage("§e/bossraid setkit §7- Salva seu inventário como kit da raid");
        sender.sendMessage("§e/bossraid bind <boss> <arena> §7- Vincula boss a uma arena");
        sender.sendMessage("§e/bossraid unbind <boss> §7- Remove vínculo do boss");
        sender.sendMessage("§e/bossraid setinterval <min> §7- Intervalo automático entre raids");
        sender.sendMessage("§e/bossraid setbossspawn <boss> §7- Define o spawn do boss na sua localização");
        sender.sendMessage("§e/bossraid schedule add <HH:MM> [boss] §7- Agenda horário fixo");
        sender.sendMessage("§e/bossraid schedule remove <HH:MM> §7- Remove horário");
        sender.sendMessage("§e/bossraid schedule list §7- Lista horários agendados");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> subs = new ArrayList<>(Arrays.asList("join", "leave", "start", "spawn", "stop", "status", "list", "setkit", "bind", "unbind", "setinterval", "setbossspawn", "schedule"));
            return subs.stream()
                .filter(s -> s.startsWith(args[0].toLowerCase()))
                .collect(Collectors.toList());
        }
        if (args.length == 2) {
            if (args[0].equalsIgnoreCase("start") || args[0].equalsIgnoreCase("spawn")
                || args[0].equalsIgnoreCase("bind") || args[0].equalsIgnoreCase("unbind")
                || args[0].equalsIgnoreCase("setbossspawn")) {
                return Arrays.stream(BossType.values())
                    .map(BossType::name)
                    .map(String::toLowerCase)
                    .filter(s -> s.startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
            }
            if (args[0].equalsIgnoreCase("schedule")) {
                return Arrays.asList("add", "remove", "list").stream()
                    .filter(s -> s.startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
            }
        }
        if (args.length == 3) {
            if (args[0].equalsIgnoreCase("start") || args[0].equalsIgnoreCase("spawn")) {
                if ("arena".startsWith(args[2].toLowerCase())) {
                    return Arrays.asList("arena");
                }
            }
            if (args[0].equalsIgnoreCase("bind")) {
                return plugin.getArenaManager() != null
                    ? plugin.getArenaManager().getArenas().stream()
                        .map(com.usk.mechanics.arena.Arena::getName)
                        .filter(n -> n.toLowerCase().startsWith(args[2].toLowerCase()))
                        .collect(Collectors.toList())
                    : new ArrayList<>();
            }
            if (args[0].equalsIgnoreCase("schedule") && args[1].equalsIgnoreCase("add")) {
                return new ArrayList<>(); // can't suggest times
            }
        }
        if (args.length == 4 && (args[0].equalsIgnoreCase("start") || args[0].equalsIgnoreCase("spawn"))
            && args[2].equalsIgnoreCase("arena")) {
            return plugin.getArenaManager() != null
                ? plugin.getArenaManager().getArenas().stream()
                    .map(com.usk.mechanics.arena.Arena::getName)
                    .filter(n -> n.toLowerCase().startsWith(args[3].toLowerCase()))
                    .collect(Collectors.toList())
                : new ArrayList<>();
        }
        if (args.length == 4 && args[0].equalsIgnoreCase("schedule") && args[1].equalsIgnoreCase("add")) {
            return Arrays.stream(BossType.values())
                .map(BossType::name)
                .map(String::toLowerCase)
                .filter(s -> s.startsWith(args[3].toLowerCase()))
                .collect(Collectors.toList());
        }
        return new ArrayList<>();
    }
}
