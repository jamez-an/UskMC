package com.usk.homes;

import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

/** tpa, tpahere, tpaccept, tpdeny, tpcancel e tpatoggle. */
public class TpaCommand implements CommandExecutor, TabCompleter {

    private final UskHomes plugin;

    public TpaCommand(UskHomes plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage(ChatColor.RED + "Só jogadores podem usar este comando.");
            return true;
        }
        TpaManager tpa = plugin.getTpaManager();
        switch (command.getName().toLowerCase()) {
            case "tpa", "tpahere" -> {
                if (args.length != 1) {
                    p.sendMessage(ChatColor.RED + "Use: /" + command.getName() + " <jogador>");
                    return true;
                }
                Player alvo = Bukkit.getPlayerExact(args[0]);
                if (alvo == null) {
                    p.sendMessage(ChatColor.RED + "Jogador '" + args[0] + "' não está online.");
                    return true;
                }
                tpa.enviar(p, alvo, command.getName().equalsIgnoreCase("tpahere"));
            }
            case "tpaccept" -> tpa.aceitar(p, args.length > 0 ? args[0] : null);
            case "tpdeny" -> tpa.negar(p, args.length > 0 ? args[0] : null);
            case "tpcancel" -> tpa.cancelar(p);
            case "tpatoggle" -> tpa.alternar(p);
            default -> { }
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player p) || args.length != 1) return List.of();
        String parte = args[0].toLowerCase();
        String cmd = command.getName().toLowerCase();
        List<String> opcoes = switch (cmd) {
            case "tpa", "tpahere" -> Bukkit.getOnlinePlayers().stream()
                    .filter(o -> !o.equals(p)).map(Player::getName).toList();
            case "tpaccept", "tpdeny" -> plugin.getTpaManager().remetentes(p);
            default -> List.of();
        };
        return opcoes.stream().filter(n -> n.toLowerCase().startsWith(parte)).toList();
    }
}
