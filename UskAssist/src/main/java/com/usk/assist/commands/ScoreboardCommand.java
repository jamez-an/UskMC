package com.usk.assist.commands;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Scoreboard;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class ScoreboardCommand implements CommandExecutor {

    private final Set<UUID> hidden = new HashSet<>();

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cApenas jogadores podem usar este comando.");
            return true;
        }

        UUID uuid = player.getUniqueId();
        if (hidden.contains(uuid)) {
            hidden.remove(uuid);
            player.setScoreboard(Bukkit.getScoreboardManager().getNewScoreboard());
            player.sendMessage("§aScoreboard ativada.");
        } else {
            hidden.add(uuid);
            Scoreboard blank = Bukkit.getScoreboardManager().getNewScoreboard();
            player.setScoreboard(blank);
            player.sendMessage("§7Scoreboard desativada.");
        }
        return true;
    }

    public boolean isHidden(Player player) {
        return hidden.contains(player.getUniqueId());
    }
}
