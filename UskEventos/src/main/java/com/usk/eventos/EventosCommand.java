package com.usk.eventos;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public class EventosCommand implements CommandExecutor, TabCompleter {

    private final UskEventos plugin;

    public EventosCommand(UskEventos plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length < 1) {
            sender.sendMessage("§cUse: /uskeventos give <jogador> | /uskeventos reload | /uskeventos list");
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "give" -> {
                if (!sender.hasPermission("uskeventos.admin")) {
                    sender.sendMessage("§cSem permissão.");
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage("§cUse: /uskeventos give <jogador>");
                    return true;
                }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage("§cJogador não encontrado.");
                    return true;
                }

                if (plugin.getSkinManager().isEmpty()) {
                    sender.sendMessage("§cNenhuma skin configurada em skins.yml.");
                    return true;
                }

                Material mat = Material.getMaterial(plugin.getConfig().getString("item.material", "PLAYER_HEAD"));
                String itemName = plugin.getConfig().getString("item.name", "&6Skin Aleatória");
                List<String> lore = plugin.getConfig().getStringList("item.lore");

                ItemStack item = EventosListener.createSkinItem(itemName, lore, mat);
                target.getInventory().addItem(item);
                sender.sendMessage("§aItem de skin aleatória enviado para " + target.getName() + ".");
                return true;
            }

            case "reload" -> {
                if (!sender.hasPermission("uskeventos.admin")) {
                    sender.sendMessage("§cSem permissão.");
                    return true;
                }
                plugin.reloadConfig();
                plugin.getSkinManager().loadSkins();
                sender.sendMessage("§aConfig recarregada.");
                return true;
            }

            case "list" -> {
                if (plugin.getSkinManager().isEmpty()) {
                    sender.sendMessage("§cNenhuma skin configurada.");
                    return true;
                }
                sender.sendMessage("§6Skins disponíveis:");
                for (SkinManager.SkinData skin : plugin.getSkinManager().getAll()) {
                    sender.sendMessage(" §e- " + skin.name());
                }
                return true;
            }

            default -> sender.sendMessage("§cUse: /uskeventos give <jogador> | /uskeventos reload | /uskeventos list");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("uskeventos.admin")) return List.of();
        if (args.length == 1) return List.of("give", "reload", "list");
        if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
        }
        return List.of();
    }
}
