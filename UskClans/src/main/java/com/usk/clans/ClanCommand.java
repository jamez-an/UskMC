package com.usk.clans;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

public class ClanCommand implements CommandExecutor, TabCompleter {

    private final UskClans plugin;
    private final ClanListener clanListener;

    private static final List<String> SUBCOMMANDS = Arrays.asList(
            "create", "criar", "disband", "dissolver", "invite", "convidar",
            "accept", "aceitar", "deny", "recusar", "leave", "sair",
            "kick", "expulsar", "promote", "promover", "demote", "rebaixar",
            "transfer", "transferir", "ally", "aliar", "allyaccept", "allydecline", "unally",
            "rival", "rivalizar", "unrival", "war", "guerra", "surrender", "render",
            "chat", "c", "setdesc", "desc", "setname", "deposit", "depositar", "withdraw", "sacar",
            "pull", "puxar", "coords", "coordenadas", "setbase", "base", "tpbase",
            "setrole", "delrole", "event", "evento", "top", "ranking", "info", "hud",
            "updates", "help", "ajuda", "admin"
    );

    private static final List<String> ADMIN_SUBS = Arrays.asList(
            "accept", "aceitar", "deny", "recusar", "leave", "sair",
            "chat", "c", "deposit", "depositar", "coords", "coordenadas", "base", "tpbase",
            "event", "evento", "top", "ranking", "info", "hud", "updates", "help", "ajuda",
            "setname"
    );

    private static final List<String> NO_CLAN_SUBS = Arrays.asList(
            "create", "criar", "accept", "aceitar", "deny", "recusar", "event", "evento", "top", "ranking", "help", "ajuda"
    );

    private static final List<String> EVENT_SUBS = Arrays.asList(
            "create", "criar", "join", "entrar", "leave", "sair", "start", "iniciar", "end", "encerrar", "list", "info"
    );

    public ClanCommand(UskClans plugin, ClanListener clanListener) {
        this.plugin = plugin;
        this.clanListener = clanListener;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) return Collections.emptyList();

        Player player = (Player) sender;
        ClanPlayer cp = plugin.getClanManager().getOrCreatePlayer(player.getUniqueId());
        boolean isAdmin = player.hasPermission("uskclans.admin");

        if (args.length == 1) {
            String input = args[0].toLowerCase();
            List<String> options;

            if (cp.getClanId() == null) {
                options = new ArrayList<>(NO_CLAN_SUBS);
            } else if (cp.getRole().isAtLeast(Role.CO_LEADER)) {
                options = new ArrayList<>(SUBCOMMANDS);
            } else {
                options = new ArrayList<>(ADMIN_SUBS);
            }

            if (isAdmin) {
                options.add("admin");
            }

            return options.stream()
                    .filter(s -> s.startsWith(input))
                    .sorted()
                    .collect(Collectors.toList());
        }

        if (args.length == 2) {
            String sub = args[0].toLowerCase();
            String input = args[1].toLowerCase();

            if (sub.equals("admin") && isAdmin) {
                List<String> adminSubs = Arrays.asList("create", "criar", "disband", "dissolver",
                        "add", "adicionar", "remove", "remover", "setrole", "setname", "settag", "setcolor");
                return adminSubs.stream()
                        .filter(s -> s.startsWith(input))
                        .collect(Collectors.toList());
            }

            // Subcommands that need player names
            if (sub.equals("invite") || sub.equals("convidar") ||
                    sub.equals("kick") || sub.equals("expulsar") ||
                    sub.equals("promote") || sub.equals("promover") ||
                    sub.equals("demote") || sub.equals("rebaixar") ||
                    sub.equals("transfer") || sub.equals("transferir")) {

                return Bukkit.getOnlinePlayers().stream()
                        .map(Player::getName)
                        .filter(n -> n.toLowerCase().startsWith(input) && !n.equals(player.getName()))
                        .collect(Collectors.toList());
            }

            // Subcommands that need clan names
            if (sub.equals("ally") || sub.equals("aliar") ||
                    sub.equals("allyaccept") || sub.equals("allydecline") ||
                    sub.equals("unally") || sub.equals("rival") || sub.equals("rivalizar") ||
                    sub.equals("unrival") || sub.equals("war") || sub.equals("guerra") ||
                    sub.equals("surrender") || sub.equals("render") ||
                    sub.equals("accept") || sub.equals("aceitar") ||
                    sub.equals("deny") || sub.equals("recusar")) {

                return plugin.getClanManager().getClans().stream()
                        .map(Clan::getName)
                        .filter(n -> n.toLowerCase().startsWith(input) &&
                                (cp.getClanId() == null || !n.equalsIgnoreCase(
                                        plugin.getClanManager().getClan(cp.getClanId()).getName())))
                        .collect(Collectors.toList());
            }

            // Event subcommands
            if (sub.equals("event") || sub.equals("evento")) {
                return EVENT_SUBS.stream()
                        .filter(s -> s.startsWith(input))
                        .collect(Collectors.toList());
            }
        }

        if (args.length == 3) {
            String sub0 = args[0].toLowerCase();
            String sub1 = args[1].toLowerCase();
            String input = args[2].toLowerCase();

            if (sub0.equals("admin") && isAdmin) {
                if (sub1.equals("create") || sub1.equals("criar")) {
                    return Collections.emptyList();
                }
                if (sub1.equals("disband") || sub1.equals("dissolver") ||
                        sub1.equals("add") || sub1.equals("adicionar") ||
                        sub1.equals("setname") || sub1.equals("settag") || sub1.equals("setcolor")) {
                    return plugin.getClanManager().getClans().stream()
                            .map(Clan::getName)
                            .filter(n -> n.toLowerCase().startsWith(input))
                            .collect(Collectors.toList());
                }
                if (sub1.equals("remove") || sub1.equals("remover") || sub1.equals("setrole")) {
                    return Collections.emptyList();
                }
            }

            if ((sub0.equals("event") || sub0.equals("evento")) &&
                    (sub1.equals("join") || sub1.equals("entrar") || sub1.equals("leave") || sub1.equals("sair"))) {
                return plugin.getClanManager().getClans().stream()
                        .map(Clan::getName)
                        .filter(n -> n.toLowerCase().startsWith(input))
                        .collect(Collectors.toList());
            }
        }

        if (args.length == 4) {
            String sub0 = args[0].toLowerCase();
            String sub1 = args[1].toLowerCase();
            String input = args[3].toLowerCase();
            if (sub0.equals("admin") && sub1.equals("setrole") && isAdmin) {
                return Arrays.stream(Role.values())
                        .map(Enum::name)
                        .filter(r -> r.toLowerCase().startsWith(input))
                        .collect(Collectors.toList());
            }
        }

        if (args.length == 5) {
            String sub0 = args[0].toLowerCase();
            String sub1 = args[1].toLowerCase();
            if (sub0.equals("admin") && (sub1.equals("create") || sub1.equals("criar"))) {
                return Bukkit.getOnlinePlayers().stream()
                        .map(Player::getName)
                        .filter(n -> !n.equals(sender.getName()))
                        .collect(Collectors.toList());
            }
        }

        return Collections.emptyList();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Apenas jogadores podem usar este comando.");
            return true;
        }

        Player player = (Player) sender;
        UUID uuid = player.getUniqueId();
        ClanPlayer cp = plugin.getClanManager().getOrCreatePlayer(uuid);

        if (args.length == 0) {
            if (cp.getClanId() != null) {
                plugin.getClanGUI().openMainGUI(player);
            } else {
                sendHelp(player, 1);
            }
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "create":
            case "criar":
                handleCreate(player, args); break;
            case "disband":
            case "dissolver":
                handleDisband(player, cp); break;
            case "invite":
            case "convidar":
                handleInvite(player, cp, args); break;
            case "accept":
            case "aceitar":
                handleAccept(player, cp, args); break;
            case "deny":
            case "recusar":
                handleDeny(player, cp, args); break;
            case "leave":
            case "sair":
                handleLeave(player, cp); break;
            case "kick":
            case "expulsar":
                handleKick(player, cp, args); break;
            case "promote":
            case "promover":
                handlePromote(player, cp, args); break;
            case "demote":
            case "rebaixar":
                handleDemote(player, cp, args); break;
            case "transfer":
            case "transferir":
                handleTransfer(player, cp, args); break;
            case "ally":
            case "aliar":
                handleAlly(player, cp, args); break;
            case "allyaccept":
                handleAllyAccept(player, cp, args); break;
            case "allydecline":
                handleAllyDecline(player, cp, args); break;
            case "unally":
                handleUnally(player, cp, args); break;
            case "rival":
            case "rivalizar":
                handleRival(player, cp, args); break;
            case "unrival":
                handleUnrival(player, cp, args); break;
            case "war":
            case "guerra":
                handleWar(player, cp, args); break;
            case "surrender":
            case "render":
                handleSurrender(player, cp, args); break;
            case "chat":
            case "c":
                clanListener.toggleClanChat(player); break;
            case "setdesc":
            case "desc":
                handleSetDesc(player, cp, args); break;
            case "setname":
                handleSetName(player, cp, args); break;
            case "deposit":
            case "depositar":
                handleDeposit(player, cp, args); break;
            case "withdraw":
            case "sacar":
                handleWithdraw(player, cp, args); break;
            case "event":
            case "evento":
                handleEvent(player, cp, args); break;
            case "updates":
                handleUpdates(player, cp, args); break;
            case "top":
            case "ranking":
                plugin.getClanGUI().openRankingGUI(player, 0); break;
            case "info":
            case "hud":
                if (cp.getClanId() != null) plugin.getClanGUI().openMainGUI(player);
                else player.sendMessage(ChatColor.RED + "Você não está em um clan.");
                break;
            case "pull":
            case "puxar":
                handlePull(player, cp); break;
            case "coords":
            case "coordenadas":
                handleCoords(player, cp); break;
            case "setbase":
            case "base":
                handleSetBase(player, cp); break;
            case "tpbase":
                handleTpBase(player, cp); break;
            case "setrole":
                handleSetRole(player, cp, args); break;
            case "delrole":
                handleDelRole(player, cp, args); break;
            case "help":
            case "ajuda":
                int page = args.length > 1 ? Integer.parseInt(args[1]) : 1;
                sendHelp(player, page); break;
            case "admin":
                handleAdmin(player, args); break;
            default:
                sendHelp(player, 1); break;
        }

        return true;
    }

    private void handleCreate(Player player, String[] args) {
        if (args.length < 3) {
            player.sendMessage(ChatColor.RED + "Uso: /clan create <nome> <tag>");
            return;
        }

        ClanPlayer cp = plugin.getClanManager().getOrCreatePlayer(player.getUniqueId());
        if (cp.getClanId() != null) {
            player.sendMessage(ChatColor.RED + "Você já está em um clan.");
            return;
        }

        if (args[1].length() < 3 || args[1].length() > 16) {
            player.sendMessage(ChatColor.RED + "O nome do clan deve ter entre 3 e 16 caracteres.");
            return;
        }
        String tagVisual = args[2].replaceAll("<[^>]*>", "")
                                  .replaceAll("&[0-9a-fk-or]|&#[0-9a-fA-F]{6}|(&x(&[0-9a-fA-F]){6})", "");
        if (tagVisual.length() < 2 || tagVisual.length() > 6) {
            player.sendMessage(ChatColor.RED + "A tag do clan deve ter entre 2 e 6 caracteres visíveis.");
            return;
        }

        double cost = plugin.getConfig().getDouble("clans.create-cost", 1000.0);
        if (plugin.getVaultManager().getEconomy() != null) {
            if (!plugin.getVaultManager().getEconomy().has(player, cost)) {
                player.sendMessage(ChatColor.RED + "Você precisa de $" + cost + " para criar um clan.");
                return;
            }
            plugin.getVaultManager().getEconomy().withdrawPlayer(player, cost);
        }

        Clan clan = plugin.getClanManager().createClan(args[1], args[2], player.getUniqueId());
        if (clan == null) {
            player.sendMessage(ChatColor.RED + "Já existe um clan com este nome.");
            if (plugin.getVaultManager().getEconomy() != null) {
                plugin.getVaultManager().getEconomy().depositPlayer(player, cost);
            }
            return;
        }

        player.sendMessage(ChatColor.GREEN + "Clan '" + ChatColor.GOLD + args[1] + ChatColor.GREEN + "' criado com sucesso!");
        plugin.getClanGUI().openMainGUI(player);
    }

    private void handleDisband(Player player, ClanPlayer cp) {
        if (cp.getClanId() == null) {
            player.sendMessage(ChatColor.RED + "Você não está em um clan.");
            return;
        }
        if (cp.getRole() != Role.OWNER) {
            player.sendMessage(ChatColor.RED + "Apenas o dono pode dissolver o clan.");
            return;
        }
        Clan clan = plugin.getClanManager().getClan(cp.getClanId());
        String clanName = clan.getName();
        plugin.getClanManager().deleteClan(clan);
        player.sendMessage(ChatColor.GREEN + "Clan '" + ChatColor.GOLD + clanName + ChatColor.GREEN + "' dissolvido.");
    }

    private void handleInvite(Player player, ClanPlayer cp, String[] args) {
        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "Uso: /clan invite <jogador>");
            return;
        }
        if (cp.getClanId() == null) {
            player.sendMessage(ChatColor.RED + "Você não está em um clan.");
            return;
        }
        if (!cp.getRole().isAtLeast(Role.MODERATOR)) {
            player.sendMessage(ChatColor.RED + "Você não tem permissão para convidar.");
            return;
        }

        Clan clan = plugin.getClanManager().getClan(cp.getClanId());
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            player.sendMessage(ChatColor.RED + "Jogador não encontrado ou offline.");
            return;
        }

        ClanPlayer targetCp = plugin.getClanManager().getOrCreatePlayer(target.getUniqueId());
        if (targetCp.getClanId() != null) {
            player.sendMessage(ChatColor.RED + "Este jogador já está em um clan.");
            return;
        }
        if (clan.getMembers().size() >= plugin.getConfig().getInt("clans.max-members", 50)) {
            player.sendMessage(ChatColor.RED + "O clan está cheio.");
            return;
        }

        plugin.getClanManager().addInvite(target, clan);
        player.sendMessage(ChatColor.GREEN + "Convite enviado para " + target.getName() + ".");
        target.sendMessage(ChatColor.GOLD + player.getName() + ChatColor.GREEN + " te convidou para o clan '" +
                ChatColor.GOLD + clan.getName() + ChatColor.GREEN + "'!");
        target.sendMessage(ChatColor.GRAY + "Use /clan aceitar <clan> para aceitar.");
    }

    private void handleAccept(Player player, ClanPlayer cp, String[] args) {
        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "Uso: /clan accept <clan>");
            return;
        }
        if (cp.getClanId() != null) {
            player.sendMessage(ChatColor.RED + "Você já está em um clan.");
            return;
        }

        Clan clan = plugin.getClanManager().getClan(args[1]);
        if (clan == null) {
            player.sendMessage(ChatColor.RED + "Clan não encontrado.");
            return;
        }
        if (!clan.isInvited(player.getUniqueId())) {
            player.sendMessage(ChatColor.RED + "Você não foi convidado para este clan.");
            return;
        }

        plugin.getClanManager().joinClan(player, clan);
        player.sendMessage(ChatColor.GREEN + "Você entrou no clan '" + ChatColor.GOLD + clan.getName() + ChatColor.GREEN + "'!");

        for (UUID member : clan.getMembers()) {
            Player m = Bukkit.getPlayer(member);
            if (m != null && !m.equals(player)) {
                m.sendMessage(ChatColor.GREEN + player.getName() + " entrou no clan!");
            }
        }
    }

    private void handleDeny(Player player, ClanPlayer cp, String[] args) {
        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "Uso: /clan deny <clan>");
            return;
        }
        Clan clan = plugin.getClanManager().getClan(args[1]);
        if (clan == null) {
            player.sendMessage(ChatColor.RED + "Clan não encontrado.");
            return;
        }
        plugin.getClanManager().removeInvite(player.getUniqueId());
        player.sendMessage(ChatColor.YELLOW + "Convite do clan '" + clan.getName() + "' recusado.");
    }

    private void handleLeave(Player player, ClanPlayer cp) {
        if (cp.getClanId() == null) {
            player.sendMessage(ChatColor.RED + "Você não está em um clan.");
            return;
        }
        if (cp.getRole() == Role.OWNER) {
            player.sendMessage(ChatColor.RED + "Você é dono. Use /clan transferir <jogador> primeiro ou /clan dissolver.");
            return;
        }
        Clan clan = plugin.getClanManager().getClan(cp.getClanId());
        String clanName = clan.getName();
        clan.removeMember(player.getUniqueId());
        cp.setClanId(null);
        cp.setRole(Role.RECRUIT);
        plugin.getClanManager().savePlayer(cp);
        clan.recalculatePower(plugin.getClanManager());
        plugin.getClanManager().saveClan(clan);
        player.sendMessage(ChatColor.GREEN + "Você saiu do clan.");
        for (UUID member : clan.getMembers()) {
            Player m = Bukkit.getPlayer(member);
            if (m != null) m.sendMessage(ChatColor.YELLOW + player.getName() + " saiu do clan.");
        }
    }

    private void handleKick(Player player, ClanPlayer cp, String[] args) {
        if (args.length < 2) { player.sendMessage(ChatColor.RED + "Uso: /clan kick <jogador>"); return; }
        if (cp.getClanId() == null) { player.sendMessage(ChatColor.RED + "Você não está em um clan."); return; }
        if (!cp.getRole().isAtLeast(Role.CO_LEADER)) { player.sendMessage(ChatColor.RED + "Você não tem permissão para expulsar."); return; }
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) { player.sendMessage(ChatColor.RED + "Jogador não encontrado."); return; }
        ClanPlayer targetCp = plugin.getClanManager().getPlayer(target.getUniqueId());
        if (targetCp == null || !cp.getClanId().equals(targetCp.getClanId())) { player.sendMessage(ChatColor.RED + "Este jogador não está no seu clan."); return; }
        if (targetCp.getRole().getWeight() >= cp.getRole().getWeight()) { player.sendMessage(ChatColor.RED + "Você não pode expulsar este jogador."); return; }
        Clan clan = plugin.getClanManager().getClan(cp.getClanId());
        plugin.getClanManager().kickMember(clan, target.getUniqueId(), player);
        player.sendMessage(ChatColor.GREEN + target.getName() + " foi expulso do clan.");
        if (target.isOnline()) target.sendMessage(ChatColor.RED + "Você foi expulso do clan '" + clan.getName() + "'.");
    }

    private void handlePromote(Player player, ClanPlayer cp, String[] args) {
        if (args.length < 2) { player.sendMessage(ChatColor.RED + "Uso: /clan promote <jogador>"); return; }
        if (cp.getClanId() == null) { player.sendMessage(ChatColor.RED + "Você não está em um clan."); return; }
        if (!cp.getRole().isAtLeast(Role.CO_LEADER)) { player.sendMessage(ChatColor.RED + "Você não tem permissão para promover."); return; }
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) { player.sendMessage(ChatColor.RED + "Jogador não encontrado."); return; }
        ClanPlayer targetCp = plugin.getClanManager().getPlayer(target.getUniqueId());
        if (targetCp == null || !cp.getClanId().equals(targetCp.getClanId())) { player.sendMessage(ChatColor.RED + "Este jogador não está no seu clan."); return; }
        if (targetCp.getRole().getWeight() >= Role.CO_LEADER.getWeight()) { player.sendMessage(ChatColor.RED + "Este jogador já está no cargo máximo."); return; }
        Clan clan = plugin.getClanManager().getClan(cp.getClanId());
        plugin.getClanManager().promoteMember(clan, target.getUniqueId(), player);
        player.sendMessage(ChatColor.GREEN + target.getName() + " foi promovido.");
        if (target.isOnline()) target.sendMessage(ChatColor.GREEN + "Você foi promovido no clan!");
    }

    private void handleDemote(Player player, ClanPlayer cp, String[] args) {
        if (args.length < 2) { player.sendMessage(ChatColor.RED + "Uso: /clan demote <jogador>"); return; }
        if (cp.getClanId() == null) { player.sendMessage(ChatColor.RED + "Você não está em um clan."); return; }
        if (!cp.getRole().isAtLeast(Role.CO_LEADER)) { player.sendMessage(ChatColor.RED + "Você não tem permissão para rebaixar."); return; }
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) { player.sendMessage(ChatColor.RED + "Jogador não encontrado."); return; }
        ClanPlayer targetCp = plugin.getClanManager().getPlayer(target.getUniqueId());
        if (targetCp == null || !cp.getClanId().equals(targetCp.getClanId())) { player.sendMessage(ChatColor.RED + "Este jogador não está no seu clan."); return; }
        if (targetCp.getRole().getWeight() >= cp.getRole().getWeight()) { player.sendMessage(ChatColor.RED + "Você não pode rebaixar este jogador."); return; }
        Clan clan = plugin.getClanManager().getClan(cp.getClanId());
        plugin.getClanManager().demoteMember(clan, target.getUniqueId(), player);
        player.sendMessage(ChatColor.YELLOW + target.getName() + " foi rebaixado.");
        if (target.isOnline()) target.sendMessage(ChatColor.YELLOW + "Você foi rebaixado no clan.");
    }

    private void handleTransfer(Player player, ClanPlayer cp, String[] args) {
        if (args.length < 2) { player.sendMessage(ChatColor.RED + "Uso: /clan transfer <jogador>"); return; }
        if (cp.getClanId() == null) { player.sendMessage(ChatColor.RED + "Você não está em um clan."); return; }
        if (cp.getRole() != Role.OWNER) { player.sendMessage(ChatColor.RED + "Apenas o dono pode transferir o clan."); return; }
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) { player.sendMessage(ChatColor.RED + "Jogador não encontrado."); return; }
        ClanPlayer targetCp = plugin.getClanManager().getPlayer(target.getUniqueId());
        if (targetCp == null || !cp.getClanId().equals(targetCp.getClanId())) { player.sendMessage(ChatColor.RED + "Este jogador não está no seu clan."); return; }
        Clan clan = plugin.getClanManager().getClan(cp.getClanId());
        plugin.getClanManager().transferOwnership(clan, target.getUniqueId(), player);
        player.sendMessage(ChatColor.GREEN + "Liderança transferida para " + target.getName() + "!");
        if (target.isOnline()) target.sendMessage(ChatColor.GOLD + player.getName() + ChatColor.GREEN + " transferiu a liderança do clan para você!");
    }

    private void handleAlly(Player player, ClanPlayer cp, String[] args) {
        if (args.length < 2) { player.sendMessage(ChatColor.RED + "Uso: /clan ally <clan>"); return; }
        if (cp.getClanId() == null) { player.sendMessage(ChatColor.RED + "Você não está em um clan."); return; }
        if (!cp.getRole().isAtLeast(Role.CO_LEADER)) { player.sendMessage(ChatColor.RED + "Você não tem permissão para gerenciar alianças."); return; }
        Clan clan = plugin.getClanManager().getClan(cp.getClanId());
        Clan targetClan = plugin.getClanManager().getClan(args[1]);
        if (targetClan == null) { player.sendMessage(ChatColor.RED + "Clan não encontrado."); return; }
        if (clan.getId().equals(targetClan.getId())) { player.sendMessage(ChatColor.RED + "Você não pode se aliar ao próprio clan."); return; }
        if (clan.isAlly(targetClan.getId())) { player.sendMessage(ChatColor.RED + "Vocês já são aliados."); return; }
        if (clan.getAllyRequestsSent().containsKey(targetClan.getId())) { player.sendMessage(ChatColor.RED + "Você já enviou uma solicitação."); return; }
        plugin.getClanManager().sendAllyRequest(clan, targetClan);
        player.sendMessage(ChatColor.GREEN + "Pedido de aliança enviado para " + targetClan.getName() + ".");
        for (UUID member : targetClan.getMembers()) {
            Player m = Bukkit.getPlayer(member);
            if (m != null) {
                ClanPlayer mCp = plugin.getClanManager().getPlayer(m.getUniqueId());
                if (mCp != null && mCp.getRole().isAtLeast(Role.CO_LEADER)) {
                    m.sendMessage(ChatColor.GREEN + "O clan '" + clan.getName() + "' pediu aliança!");
                    m.sendMessage(ChatColor.GRAY + "Use /clan allyaccept " + clan.getName());
                }
            }
        }
    }

    private void handleAllyAccept(Player player, ClanPlayer cp, String[] args) {
        if (args.length < 2) { player.sendMessage(ChatColor.RED + "Uso: /clan allyaccept <clan>"); return; }
        if (cp.getClanId() == null) { player.sendMessage(ChatColor.RED + "Você não está em um clan."); return; }
        if (!cp.getRole().isAtLeast(Role.CO_LEADER)) { player.sendMessage(ChatColor.RED + "Você não tem permissão."); return; }
        Clan clan = plugin.getClanManager().getClan(cp.getClanId());
        Clan requester = plugin.getClanManager().getClan(args[1]);
        if (requester == null) { player.sendMessage(ChatColor.RED + "Clan não encontrado."); return; }
        if (!plugin.getClanManager().hasPendingAllyRequest(clan, requester)) { player.sendMessage(ChatColor.RED + "Você não tem um pedido deste clan."); return; }
        plugin.getClanManager().acceptAllyRequest(clan, requester);
        player.sendMessage(ChatColor.GREEN + "Aliança aceita com " + requester.getName() + "!");
        for (UUID member : requester.getMembers()) {
            Player m = Bukkit.getPlayer(member);
            if (m != null) m.sendMessage(ChatColor.GREEN + "O clan '" + clan.getName() + "' aceitou a aliança!");
        }
    }

    private void handleAllyDecline(Player player, ClanPlayer cp, String[] args) {
        if (args.length < 2) { player.sendMessage(ChatColor.RED + "Uso: /clan allydecline <clan>"); return; }
        if (cp.getClanId() == null) { player.sendMessage(ChatColor.RED + "Você não está em um clan."); return; }
        if (!cp.getRole().isAtLeast(Role.CO_LEADER)) { player.sendMessage(ChatColor.RED + "Você não tem permissão."); return; }
        Clan clan = plugin.getClanManager().getClan(cp.getClanId());
        Clan requester = plugin.getClanManager().getClan(args[1]);
        if (requester == null) { player.sendMessage(ChatColor.RED + "Clan não encontrado."); return; }
        plugin.getClanManager().declineAllyRequest(clan, requester);
        player.sendMessage(ChatColor.YELLOW + "Pedido de aliança de " + requester.getName() + " recusado.");
    }

    private void handleUnally(Player player, ClanPlayer cp, String[] args) {
        if (args.length < 2) { player.sendMessage(ChatColor.RED + "Uso: /clan unally <clan>"); return; }
        if (cp.getClanId() == null) { player.sendMessage(ChatColor.RED + "Você não está em um clan."); return; }
        if (!cp.getRole().isAtLeast(Role.CO_LEADER)) { player.sendMessage(ChatColor.RED + "Você não tem permissão."); return; }
        Clan clan = plugin.getClanManager().getClan(cp.getClanId());
        Clan ally = plugin.getClanManager().getClan(args[1]);
        if (ally == null) { player.sendMessage(ChatColor.RED + "Clan não encontrado."); return; }
        if (!clan.isAlly(ally.getId())) { player.sendMessage(ChatColor.RED + "Você não é aliado deste clan."); return; }
        clan.removeAlly(ally.getId()); ally.removeAlly(clan.getId());
        plugin.getClanManager().deleteAlliance(clan.getId(), ally.getId());
        player.sendMessage(ChatColor.GREEN + "Aliança removida com " + ally.getName() + ".");
    }

    private void handleRival(Player player, ClanPlayer cp, String[] args) {
        if (args.length < 2) { player.sendMessage(ChatColor.RED + "Uso: /clan rival <clan>"); return; }
        if (cp.getClanId() == null) { player.sendMessage(ChatColor.RED + "Você não está em um clan."); return; }
        if (!cp.getRole().isAtLeast(Role.CO_LEADER)) { player.sendMessage(ChatColor.RED + "Você não tem permissão."); return; }
        Clan clan = plugin.getClanManager().getClan(cp.getClanId());
        Clan targetClan = plugin.getClanManager().getClan(args[1]);
        if (targetClan == null) { player.sendMessage(ChatColor.RED + "Clan não encontrado."); return; }
        if (clan.getId().equals(targetClan.getId())) { player.sendMessage(ChatColor.RED + "Você não pode rivalizar o próprio clan."); return; }
        if (clan.isRival(targetClan.getId())) { player.sendMessage(ChatColor.RED + "Vocês já são rivais."); return; }
        if (clan.isAlly(targetClan.getId())) { player.sendMessage(ChatColor.RED + "Você não pode rivalizar um aliado."); return; }
        clan.addRivalry(targetClan.getId()); targetClan.addRivalry(clan.getId());
        plugin.getClanManager().saveRivalry(clan.getId(), targetClan.getId());
        player.sendMessage(ChatColor.GREEN + "Agora vocês são rivais de " + targetClan.getName() + "!");
    }

    private void handleUnrival(Player player, ClanPlayer cp, String[] args) {
        if (args.length < 2) { player.sendMessage(ChatColor.RED + "Uso: /clan unrival <clan>"); return; }
        if (cp.getClanId() == null) { player.sendMessage(ChatColor.RED + "Você não está em um clan."); return; }
        if (!cp.getRole().isAtLeast(Role.CO_LEADER)) { player.sendMessage(ChatColor.RED + "Você não tem permissão."); return; }
        Clan clan = plugin.getClanManager().getClan(cp.getClanId());
        Clan rival = plugin.getClanManager().getClan(args[1]);
        if (rival == null) { player.sendMessage(ChatColor.RED + "Clan não encontrado."); return; }
        if (!clan.isRival(rival.getId())) { player.sendMessage(ChatColor.RED + "Você não é rival deste clan."); return; }
        clan.removeRivalry(rival.getId()); rival.removeRivalry(clan.getId());
        plugin.getClanManager().deleteRivalry(clan.getId(), rival.getId());
        player.sendMessage(ChatColor.GREEN + "Rivalidade removida com " + rival.getName() + ".");
    }

    private void handleWar(Player player, ClanPlayer cp, String[] args) {
        if (args.length < 2) { player.sendMessage(ChatColor.RED + "Uso: /clan war <clan>"); return; }
        if (cp.getClanId() == null) { player.sendMessage(ChatColor.RED + "Você não está em um clan."); return; }
        if (!cp.getRole().isAtLeast(Role.CO_LEADER)) { player.sendMessage(ChatColor.RED + "Apenas Co-Líder+ pode declarar guerra."); return; }
        Clan clan = plugin.getClanManager().getClan(cp.getClanId());
        Clan enemy = plugin.getClanManager().getClan(args[1]);
        if (enemy == null) { player.sendMessage(ChatColor.RED + "Clan não encontrado."); return; }
        if (clan.getId().equals(enemy.getId())) { player.sendMessage(ChatColor.RED + "Guerra civil? Não."); return; }
        if (clan.isAlly(enemy.getId())) { player.sendMessage(ChatColor.RED + "Você não pode declarar guerra contra um aliado."); return; }
        if (clan.isAtWarWith(enemy.getId())) { player.sendMessage(ChatColor.RED + "Você já está em guerra com este clan."); return; }
        double warCost = plugin.getConfig().getDouble("wars.declare-cost", 500.0);
        if (plugin.getVaultManager().getEconomy() != null) {
            if (!plugin.getVaultManager().getEconomy().has(player, warCost)) { player.sendMessage(ChatColor.RED + "Você precisa de $" + warCost); return; }
            plugin.getVaultManager().getEconomy().withdrawPlayer(player, warCost);
        }
        ClanWar war = plugin.getClanManager().startWar(clan, enemy);
        clan.addRivalry(enemy.getId()); enemy.addRivalry(clan.getId());
        plugin.getClanManager().saveRivalry(clan.getId(), enemy.getId());
        Bukkit.broadcastMessage(ChatColor.RED + "[GUERRA] " + ChatColor.GOLD + clan.getName() + ChatColor.RED + " declarou guerra contra " + ChatColor.GOLD + enemy.getName() + ChatColor.RED + "!");
        Bukkit.broadcastMessage(ChatColor.GRAY + "Duração: " + (plugin.getClanManager().getWarDuration() / 60000) + " minutos");
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (war.getState() == ClanWar.State.ACTIVE) {
                plugin.getClanManager().endWar(war, clan, enemy);
                Bukkit.broadcastMessage(ChatColor.YELLOW + "[GUERRA] A guerra entre " + clan.getName() + " e " + enemy.getName() + " terminou!");
                String winner = war.getWinnerId();
                if (winner != null) Bukkit.broadcastMessage(ChatColor.GOLD + "Vencedor: " + (winner.equals(clan.getId()) ? clan.getName() : enemy.getName()) + "!");
                else Bukkit.broadcastMessage(ChatColor.GRAY + "Resultado: Empate!");
                Bukkit.broadcastMessage(ChatColor.GRAY + "Placar: " + war.getScore1() + " x " + war.getScore2());
            }
        }, plugin.getClanManager().getWarDuration() / 50);
        plugin.getClanGUI().openMainGUI(player);
    }

    private void handleSurrender(Player player, ClanPlayer cp, String[] args) {
        if (args.length < 2) { player.sendMessage(ChatColor.RED + "Uso: /clan surrender <clan>"); return; }
        if (cp.getClanId() == null) { player.sendMessage(ChatColor.RED + "Você não está em um clan."); return; }
        if (!cp.getRole().isAtLeast(Role.CO_LEADER)) { player.sendMessage(ChatColor.RED + "Você não tem permissão para se render."); return; }
        Clan clan = plugin.getClanManager().getClan(cp.getClanId());
        Clan enemy = plugin.getClanManager().getClan(args[1]);
        if (enemy == null) { player.sendMessage(ChatColor.RED + "Clan não encontrado."); return; }
        if (!clan.isAtWarWith(enemy.getId())) { player.sendMessage(ChatColor.RED + "Você não está em guerra com este clan."); return; }
        ClanWar war = clan.getActiveWars().get(enemy.getId());
        if (war != null) {
            war.setWinnerId(enemy.getId());
            plugin.getClanManager().endWar(war, clan, enemy);
            Bukkit.broadcastMessage(ChatColor.YELLOW + "[GUERRA] " + ChatColor.GOLD + clan.getName() + ChatColor.YELLOW + " se rendeu para " + ChatColor.GOLD + enemy.getName() + ChatColor.YELLOW + "!");
        }
    }

    private void handleSetDesc(Player player, ClanPlayer cp, String[] args) {
        if (args.length < 2) { player.sendMessage(ChatColor.RED + "Uso: /clan setdesc <descrição>"); return; }
        if (cp.getClanId() == null) { player.sendMessage(ChatColor.RED + "Você não está em um clan."); return; }
        if (!cp.getRole().isAtLeast(Role.CO_LEADER)) { player.sendMessage(ChatColor.RED + "Você não tem permissão."); return; }
        StringBuilder desc = new StringBuilder();
        for (int i = 1; i < args.length; i++) { if (i > 1) desc.append(" "); desc.append(args[i]); }
        Clan clan = plugin.getClanManager().getClan(cp.getClanId());
        clan.setDescription(desc.toString());
        plugin.getClanManager().saveClan(clan);
        player.sendMessage(ChatColor.GREEN + "Descrição do clan atualizada!");
    }

    private void handleSetName(Player player, ClanPlayer cp, String[] args) {
        if (cp.getClanId() == null) { player.sendMessage(ChatColor.RED + "Você não está em um clan."); return; }
        if (!cp.getRole().isAtLeast(Role.CO_LEADER)) { player.sendMessage(ChatColor.RED + "Apenas Co-Líder+ pode alterar o nome."); return; }
        if (args.length < 2) { player.sendMessage(ChatColor.RED + "Uso: /clan setname <nome>"); return; }
        String newName = args[1];
        if (newName.length() < 3 || newName.length() > 16) {
            player.sendMessage(ChatColor.RED + "O nome deve ter entre 3 e 16 caracteres.");
            return;
        }
        Clan clan = plugin.getClanManager().getClan(cp.getClanId());
        Clan existing = plugin.getClanManager().getClan(newName);
        if (existing != null && !existing.getId().equals(clan.getId())) {
            player.sendMessage(ChatColor.RED + "Já existe um clan com este nome.");
            return;
        }
        plugin.getClanManager().updateClanName(clan, newName);
        player.sendMessage(ChatColor.GREEN + "Nome do clan alterado para: " + ChatColor.WHITE + newName);
    }

    private void handlePull(Player player, ClanPlayer cp) {
        if (cp.getClanId() == null) { player.sendMessage(ChatColor.RED + "Você não está em um clan."); return; }
        if (!cp.getRole().isAtLeast(Role.CO_LEADER)) { player.sendMessage(ChatColor.RED + "Apenas Co-Líder+ pode puxar membros."); return; }
        Clan clan = plugin.getClanManager().getClan(cp.getClanId());
        Location loc = player.getLocation();
        int pulled = 0;
        for (UUID memberUuid : clan.getMembers()) {
            if (memberUuid.equals(player.getUniqueId())) continue;
            Player member = Bukkit.getPlayer(memberUuid);
            if (member != null && member.isOnline()) {
                member.teleport(loc);
                member.sendMessage(ChatColor.AQUA + player.getName() + " te puxou para a localização dele!");
                pulled++;
            }
        }
        player.sendMessage(ChatColor.GREEN + "Puxados " + pulled + " membros para sua localização.");
        if (pulled > 0) {
            for (UUID memberUuid : clan.getMembers()) {
                Player member = Bukkit.getPlayer(memberUuid);
                if (member != null && !member.equals(player)) {
                    member.sendMessage(ChatColor.YELLOW + player.getName() + " puxou todos os membros online!");
                }
            }
        }
    }

    private void handleCoords(Player player, ClanPlayer cp) {
        if (cp.getClanId() == null) { player.sendMessage(ChatColor.RED + "Você não está em um clan."); return; }
        Clan clan = plugin.getClanManager().getClan(cp.getClanId());
        player.sendMessage(ChatColor.GOLD + "=== Coordenadas do Clan: " + clan.getName() + " ===");
        boolean any = false;
        for (UUID memberUuid : clan.getMembers()) {
            ClanPlayer mCp = plugin.getClanManager().getPlayer(memberUuid);
            if (mCp == null) continue;
            Player member = Bukkit.getPlayer(memberUuid);
            if (member != null && member.isOnline()) {
                any = true;
                Location l = member.getLocation();
                player.sendMessage(ChatColor.GREEN + "● " + ChatColor.YELLOW + member.getName() +
                        ChatColor.GRAY + " [" + ChatColor.WHITE + l.getWorld().getName() +
                        ChatColor.GRAY + "] " + ChatColor.WHITE + (int)l.getX() + ", " + (int)l.getY() + ", " + (int)l.getZ());
            }
        }
        if (!any) player.sendMessage(ChatColor.GRAY + "Nenhum membro online.");
    }

    private void handleUpdates(Player player, ClanPlayer cp, String[] args) {
        if (cp.getClanId() == null) { player.sendMessage(ChatColor.RED + "Você não está em um clan."); return; }
        int page = args.length > 1 ? Integer.parseInt(args[1]) : 0;
        if (plugin.getClanManager().getUpdateService() != null) {
            com.usk.clans.update.ClanUpdatesGUI gui = new com.usk.clans.update.ClanUpdatesGUI(
                    plugin.getClanManager(), plugin.getClanManager().getUpdateService());
            gui.open(player, page);
        }
    }

    private void handleSetBase(Player player, ClanPlayer cp) {
        if (cp.getClanId() == null) { player.sendMessage(ChatColor.RED + "Você não está em um clan."); return; }
        if (!cp.getRole().isAtLeast(Role.CO_LEADER)) { player.sendMessage(ChatColor.RED + "Apenas Co-Líder+ pode definir a base."); return; }
        Clan clan = plugin.getClanManager().getClan(cp.getClanId());
        clan.setBase(player.getLocation());
        plugin.getClanManager().saveClan(clan);
        player.sendMessage(ChatColor.GREEN + "Base do clan definida na sua localização!");
    }

    private void handleTpBase(Player player, ClanPlayer cp) {
        if (cp.getClanId() == null) { player.sendMessage(ChatColor.RED + "Você não está em um clan."); return; }
        Clan clan = plugin.getClanManager().getClan(cp.getClanId());
        if (!clan.hasBase()) { player.sendMessage(ChatColor.RED + "O clan não tem uma base definida. Use /clan setbase."); return; }
        Location base = clan.getBase();
        if (base.getWorld() == null) { player.sendMessage(ChatColor.RED + "Mundo da base não encontrado."); return; }
        player.teleport(base);
        player.sendMessage(ChatColor.GREEN + "Teleportado para a base do clan!");
    }

    private void handleSetRole(Player player, ClanPlayer cp, String[] args) {
        if (args.length < 3) { player.sendMessage(ChatColor.RED + "Uso: /clan setrole <jogador> <nome do cargo>"); return; }
        if (cp.getClanId() == null) { player.sendMessage(ChatColor.RED + "Você não está em um clan."); return; }
        if (!cp.getRole().isAtLeast(Role.CO_LEADER)) { player.sendMessage(ChatColor.RED + "Apenas Co-Líder+ pode definir cargos."); return; }
        Clan clan = plugin.getClanManager().getClan(cp.getClanId());
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) { player.sendMessage(ChatColor.RED + "Jogador não encontrado."); return; }
        ClanPlayer targetCp = plugin.getClanManager().getPlayer(target.getUniqueId());
        if (targetCp == null || !cp.getClanId().equals(targetCp.getClanId())) { player.sendMessage(ChatColor.RED + "Jogador não está no seu clan."); return; }

        StringBuilder roleName = new StringBuilder();
        for (int i = 2; i < args.length; i++) { if (i > 2) roleName.append(" "); roleName.append(args[i]); }
        String name = roleName.toString();
        targetCp.setCustomRoleName(name);
        plugin.getClanManager().savePlayer(targetCp);
        player.sendMessage(ChatColor.GREEN + "Cargo de " + target.getName() + " definido como: " + ChatColor.GOLD + name);
        if (target.isOnline()) target.sendMessage(ChatColor.GREEN + "Seu cargo foi definido como: " + ChatColor.GOLD + name);
    }

    private void handleDelRole(Player player, ClanPlayer cp, String[] args) {
        if (args.length < 2) { player.sendMessage(ChatColor.RED + "Uso: /clan delrole <jogador>"); return; }
        if (cp.getClanId() == null) { player.sendMessage(ChatColor.RED + "Você não está em um clan."); return; }
        if (!cp.getRole().isAtLeast(Role.CO_LEADER)) { player.sendMessage(ChatColor.RED + "Apenas Co-Líder+."); return; }
        Clan clan = plugin.getClanManager().getClan(cp.getClanId());
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) { player.sendMessage(ChatColor.RED + "Jogador não encontrado."); return; }
        ClanPlayer targetCp = plugin.getClanManager().getPlayer(target.getUniqueId());
        if (targetCp == null || !cp.getClanId().equals(targetCp.getClanId())) { player.sendMessage(ChatColor.RED + "Jogador não está no seu clan."); return; }
        targetCp.setCustomRoleName("");
        plugin.getClanManager().savePlayer(targetCp);
        player.sendMessage(ChatColor.GREEN + "Cargo customizado de " + target.getName() + " removido. Voltou para: " + targetCp.getRole().name());
        if (target.isOnline()) target.sendMessage(ChatColor.YELLOW + "Seu cargo foi resetado para: " + targetCp.getRole().name());
    }

    private void handleEvent(Player player, ClanPlayer cp, String[] args) {
        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "Uso: /clan event <create|join|leave|start|end|list>");
            return;
        }

        switch (args[1].toLowerCase()) {
            case "create":
            case "criar":
                if (args.length < 3) { player.sendMessage(ChatColor.RED + "Uso: /clan event create <tipo> (pvp|parkour|corrida)"); return; }
                if (cp.getClanId() == null) { player.sendMessage(ChatColor.RED + "Você não está em um clan."); return; }
                if (!cp.getRole().isAtLeast(Role.CO_LEADER)) { player.sendMessage(ChatColor.RED + "Apenas Co-Líder+ pode criar eventos."); return; }
                Clan clan = plugin.getClanManager().getClan(cp.getClanId());
                EventType type;
                switch (args[2].toLowerCase()) {
                    case "pvp": case "pvp_tournament": type = EventType.PVP_TOURNAMENT; break;
                    case "parkour": type = EventType.PARKOUR; break;
                    case "corrida": case "race": type = EventType.RACE; break;
                    default: player.sendMessage(ChatColor.RED + "Tipos: pvp, parkour, corrida"); return;
                }
                String name = args.length > 3 ? String.join(" ", Arrays.copyOfRange(args, 3, args.length)) : type.getDisplayName() + " #" + (plugin.getEventManager().getEventsByClan(clan.getId()).size() + 1);
                ClanEvent event = plugin.getEventManager().createEvent(clan, type, name);
                player.sendMessage(ChatColor.GREEN + "Evento '" + name + "' criado!");
                Bukkit.broadcastMessage(ChatColor.AQUA + "[Evento] " + ChatColor.GOLD + clan.getName() + ChatColor.AQUA + " criou: " + ChatColor.YELLOW + name);
                break;

            case "join":
            case "entrar":
                if (args.length < 3) { player.sendMessage(ChatColor.RED + "Uso: /clan event join <clan>"); return; }
                Clan targetClan = plugin.getClanManager().getClan(args[2]);
                if (targetClan == null) { player.sendMessage(ChatColor.RED + "Clan não encontrado."); return; }
                List<ClanEvent> events = plugin.getEventManager().getEventsByClan(targetClan.getId());
                ClanEvent joinEvent = null;
                for (ClanEvent e : events) {
                    if (e.getState() == ClanEvent.EventState.CREATED) { joinEvent = e; break; }
                }
                if (joinEvent == null) { player.sendMessage(ChatColor.RED + "Nenhum evento disponível neste clan."); return; }
                if (!joinEvent.isParticipant(player.getUniqueId()) && targetClan.getMembers().contains(player.getUniqueId())) {
                    plugin.getEventManager().joinEvent(joinEvent, player.getUniqueId());
                } else {
                    player.sendMessage(ChatColor.RED + "Você precisa ser membro do clan para participar.");
                }
                break;

            case "leave":
            case "sair":
                if (args.length < 3) { player.sendMessage(ChatColor.RED + "Uso: /clan event leave <clan>"); return; }
                Clan leaveTarget = plugin.getClanManager().getClan(args[2]);
                if (leaveTarget == null) { player.sendMessage(ChatColor.RED + "Clan não encontrado."); return; }
                List<ClanEvent> leaveEvents = plugin.getEventManager().getEventsByClan(leaveTarget.getId());
                for (ClanEvent e : leaveEvents) {
                    if (e.isParticipant(player.getUniqueId()) && e.getState() == ClanEvent.EventState.CREATED) {
                        plugin.getEventManager().leaveEvent(e, player.getUniqueId());
                        return;
                    }
                }
                player.sendMessage(ChatColor.RED + "Você não está em nenhum evento deste clan.");
                break;

            case "start":
            case "iniciar":
                if (cp.getClanId() == null) { player.sendMessage(ChatColor.RED + "Você não está em um clan."); return; }
                if (!cp.getRole().isAtLeast(Role.CO_LEADER)) { player.sendMessage(ChatColor.RED + "Apenas Co-Líder+."); return; }
                Clan startClan = plugin.getClanManager().getClan(cp.getClanId());
                List<ClanEvent> startEvents = plugin.getEventManager().getEventsByClan(startClan.getId());
                for (ClanEvent e : startEvents) {
                    if (e.getState() == ClanEvent.EventState.CREATED) {
                        if (plugin.getEventManager().startEvent(e)) {
                            Bukkit.broadcastMessage(ChatColor.GREEN + "[Evento] " + ChatColor.GOLD + e.getName() + ChatColor.GREEN + " começou!");
                        } else {
                            player.sendMessage(ChatColor.RED + "Precisa de pelo menos 1 participante.");
                        }
                        return;
                    }
                }
                player.sendMessage(ChatColor.RED + "Nenhum evento aguardando para iniciar.");
                break;

            case "end":
            case "encerrar":
                if (cp.getClanId() == null) { player.sendMessage(ChatColor.RED + "Você não está em um clan."); return; }
                if (!cp.getRole().isAtLeast(Role.CO_LEADER)) { player.sendMessage(ChatColor.RED + "Apenas Co-Líder+."); return; }
                Clan endClan = plugin.getClanManager().getClan(cp.getClanId());
                List<ClanEvent> endEvents = plugin.getEventManager().getEventsByClan(endClan.getId());
                for (ClanEvent e : endEvents) {
                    if (e.getState() == ClanEvent.EventState.ACTIVE) {
                        plugin.getEventManager().endEvent(e);
                        Bukkit.broadcastMessage(ChatColor.GREEN + "[Evento] " + ChatColor.GOLD + e.getName() + ChatColor.GREEN + " terminou!");
                        return;
                    }
                }
                player.sendMessage(ChatColor.RED + "Nenhum evento ativo para encerrar.");
                break;

            case "list":
                if (cp.getClanId() == null) { player.sendMessage(ChatColor.RED + "Você não está em um clan."); return; }
                plugin.getClanGUI().openEventsGUI(player, plugin.getClanManager().getClan(cp.getClanId()), 0);
                break;

            default:
                player.sendMessage(ChatColor.RED + "Subcomandos: create, join, leave, start, end, list");
        }
    }

    private void handleDeposit(Player player, ClanPlayer cp, String[] args) {
        if (args.length < 2) { player.sendMessage(ChatColor.RED + "Uso: /clan deposit <valor>"); return; }
        if (cp.getClanId() == null) { player.sendMessage(ChatColor.RED + "Você não está em um clan."); return; }
        double amount;
        try { amount = Double.parseDouble(args[1]); } catch (NumberFormatException e) { player.sendMessage(ChatColor.RED + "Valor inválido."); return; }
        if (plugin.getVaultManager().getEconomy() == null) { player.sendMessage(ChatColor.RED + "Economia não disponível."); return; }
        if (!plugin.getVaultManager().getEconomy().has(player, amount)) { player.sendMessage(ChatColor.RED + "Você não tem dinheiro suficiente."); return; }
        Clan clan = plugin.getClanManager().getClan(cp.getClanId());
        plugin.getVaultManager().getEconomy().withdrawPlayer(player, amount);
        clan.deposit(amount);
        plugin.getClanManager().saveClan(clan);
        player.sendMessage(ChatColor.GREEN + "Depositado $" + String.format("%.2f", amount) + " no banco do clan.");
    }

    private void handleWithdraw(Player player, ClanPlayer cp, String[] args) {
        if (args.length < 2) { player.sendMessage(ChatColor.RED + "Uso: /clan withdraw <valor>"); return; }
        if (cp.getClanId() == null) { player.sendMessage(ChatColor.RED + "Você não está em um clan."); return; }
        if (!cp.getRole().isAtLeast(Role.CO_LEADER)) { player.sendMessage(ChatColor.RED + "Apenas Co-Líder+ pode sacar."); return; }
        double amount;
        try { amount = Double.parseDouble(args[1]); } catch (NumberFormatException e) { player.sendMessage(ChatColor.RED + "Valor inválido."); return; }
        Clan clan = plugin.getClanManager().getClan(cp.getClanId());
        if (clan.getBankBalance() < amount) { player.sendMessage(ChatColor.RED + "O banco do clan não tem fundos suficientes."); return; }
        clan.withdraw(amount);
        plugin.getClanManager().saveClan(clan);
        if (plugin.getVaultManager().getEconomy() != null) plugin.getVaultManager().getEconomy().depositPlayer(player, amount);
        player.sendMessage(ChatColor.GREEN + "Sacado $" + String.format("%.2f", amount) + " do banco do clan.");
    }

    private void sendHelp(Player player, int page) {
        player.sendMessage(ChatColor.translateAlternateColorCodes('&',
                plugin.getConfig().getString("messages.prefix", "&8[&bUskClans&8] &r")) +
                ChatColor.GOLD + " Ajuda (Página " + page + "/5)");
        switch (page) {
            case 1:
                player.sendMessage(ChatColor.YELLOW + "/clan create <nome> <tag> " + ChatColor.WHITE + "- Criar um clan");
                player.sendMessage(ChatColor.YELLOW + "/clan dissolve " + ChatColor.WHITE + "- Dissolver clan");
                player.sendMessage(ChatColor.YELLOW + "/clan invite <player> " + ChatColor.WHITE + "- Convidar jogador");
                player.sendMessage(ChatColor.YELLOW + "/clan accept <clan> " + ChatColor.WHITE + "- Aceitar convite");
                player.sendMessage(ChatColor.YELLOW + "/clan deny <clan> " + ChatColor.WHITE + "- Recusar convite");
                player.sendMessage(ChatColor.YELLOW + "/clan leave " + ChatColor.WHITE + "- Sair do clan");
                player.sendMessage(ChatColor.YELLOW + "/clan kick <player> " + ChatColor.WHITE + "- Expulsar membro");
                player.sendMessage(ChatColor.GRAY + "/clan help 2 - Próxima página"); break;
            case 2:
                player.sendMessage(ChatColor.YELLOW + "/clan promote <player> " + ChatColor.WHITE + "- Promover");
                player.sendMessage(ChatColor.YELLOW + "/clan demote <player> " + ChatColor.WHITE + "- Rebaixar");
                player.sendMessage(ChatColor.YELLOW + "/clan transfer <player> " + ChatColor.WHITE + "- Transferir liderança");
                player.sendMessage(ChatColor.YELLOW + "/clan ally <clan> " + ChatColor.WHITE + "- Pedir aliança");
                player.sendMessage(ChatColor.YELLOW + "/clan allyaccept <clan> " + ChatColor.WHITE + "- Aceitar aliança");
                player.sendMessage(ChatColor.YELLOW + "/clan allydecline <clan> " + ChatColor.WHITE + "- Recusar aliança");
                player.sendMessage(ChatColor.YELLOW + "/clan unally <clan> " + ChatColor.WHITE + "- Remover aliança");
                player.sendMessage(ChatColor.GRAY + "/clan help 3 - Próxima página"); break;
            case 3:
                player.sendMessage(ChatColor.YELLOW + "/clan rival <clan> " + ChatColor.WHITE + "- Tornar rival");
                player.sendMessage(ChatColor.YELLOW + "/clan unrival <clan> " + ChatColor.WHITE + "- Remover rival");
                player.sendMessage(ChatColor.YELLOW + "/clan war <clan> " + ChatColor.WHITE + "- Declarar guerra");
                player.sendMessage(ChatColor.YELLOW + "/clan surrender <clan> " + ChatColor.WHITE + "- Render-se");
                player.sendMessage(ChatColor.YELLOW + "/clan chat " + ChatColor.WHITE + "- Chat do clan");
                player.sendMessage(ChatColor.YELLOW + "/clan event <create|join|leave|start|end|list> " + ChatColor.WHITE + "- Eventos do clan");
                player.sendMessage(ChatColor.YELLOW + "/clan setdesc <texto> " + ChatColor.WHITE + "- Mudar descrição");
                player.sendMessage(ChatColor.YELLOW + "/clan deposit/sacar <valor> " + ChatColor.WHITE + "- Banco");
                player.sendMessage(ChatColor.YELLOW + "/clan top " + ChatColor.WHITE + "- Ranking de clans");
                player.sendMessage(ChatColor.GRAY + "/clan help 4 - Próxima página"); break;
            case 4:
                player.sendMessage(ChatColor.YELLOW + "/clan pull " + ChatColor.WHITE + "- Puxar membros online até você");
                player.sendMessage(ChatColor.YELLOW + "/clan coords " + ChatColor.WHITE + "- Ver coordenadas dos membros");
                player.sendMessage(ChatColor.YELLOW + "/clan setbase " + ChatColor.WHITE + "- Definir base do clan");
                player.sendMessage(ChatColor.YELLOW + "/clan tpbase " + ChatColor.WHITE + "- Teleportar para base");
                player.sendMessage(ChatColor.YELLOW + "/clan setrole <player> <cargo> " + ChatColor.WHITE + "- Definir cargo customizado");
                player.sendMessage(ChatColor.YELLOW + "/clan delrole <player> " + ChatColor.WHITE + "- Remover cargo customizado");
                player.sendMessage(ChatColor.YELLOW + "/clan setname <nome> " + ChatColor.WHITE + "- Alterar nome do clan");
                break;
            case 5:
                player.sendMessage(ChatColor.GOLD + "--- Admin (uskclans.admin) ---");
                player.sendMessage(ChatColor.YELLOW + "/clan admin create <nome> <tag> [dono] " + ChatColor.WHITE + "- Criar clan como admin");
                player.sendMessage(ChatColor.YELLOW + "/clan admin disband <clan> " + ChatColor.WHITE + "- Dissolver clan");
                player.sendMessage(ChatColor.YELLOW + "/clan admin add <jogador> <clan> " + ChatColor.WHITE + "- Adicionar jogador ao clan");
                player.sendMessage(ChatColor.YELLOW + "/clan admin remove <jogador> " + ChatColor.WHITE + "- Remover jogador do clan");
                player.sendMessage(ChatColor.YELLOW + "/clan admin setrole <jogador> <role> " + ChatColor.WHITE + "- Definir cargo");
                player.sendMessage(ChatColor.YELLOW + "/clan admin setname <clan> <nome> " + ChatColor.WHITE + "- Alterar nome do clan");
                player.sendMessage(ChatColor.YELLOW + "/clan admin settag <clan> <tag> " + ChatColor.WHITE + "- Alterar tag do clan");
                player.sendMessage(ChatColor.YELLOW + "/clan admin setcolor <clan> <cor> " + ChatColor.WHITE + "- Alterar cor do clan");
        }
    }

    private void handleAdmin(Player player, String[] args) {
        if (!player.hasPermission("uskclans.admin")) {
            player.sendMessage(ChatColor.RED + "Sem permissão.");
            return;
        }

        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "Uso: /clan admin <create|disband|add|remove|setrole>");
            return;
        }

        switch (args[1].toLowerCase()) {
            case "create":
            case "criar":
                handleAdminCreate(player, args); break;
            case "disband":
            case "dissolver":
                handleAdminDisband(player, args); break;
            case "add":
            case "adicionar":
                handleAdminAdd(player, args); break;
            case "remove":
            case "remover":
                handleAdminRemove(player, args); break;
            case "setrole":
                handleAdminSetRole(player, args); break;
            case "setname":
                handleAdminSetName(player, args); break;
            case "settag":
                handleAdminSetTag(player, args); break;
            case "setcolor":
                handleAdminSetColor(player, args); break;
            default:
                player.sendMessage(ChatColor.RED + "Subcomandos: create, disband, add, remove, setrole, setname, settag, setcolor");
        }
    }

    private void handleAdminCreate(Player player, String[] args) {
        if (args.length < 4) {
            player.sendMessage(ChatColor.RED + "Uso: /clan admin create <nome> <tag> [dono]");
            return;
        }
        if (args[2].length() < 3 || args[2].length() > 16) {
            player.sendMessage(ChatColor.RED + "O nome do clan deve ter entre 3 e 16 caracteres.");
            return;
        }
        String tagVisual = args[3].replaceAll("<[^>]*>", "")
                .replaceAll("&[0-9a-fk-or]|&#[0-9a-fA-F]{6}|(&x(&[0-9a-fA-F]){6})", "");
        if (tagVisual.length() < 2 || tagVisual.length() > 6) {
            player.sendMessage(ChatColor.RED + "A tag deve ter entre 2 e 6 caracteres visíveis.");
            return;
        }

        UUID ownerUuid = player.getUniqueId();
        if (args.length >= 5) {
            Player owner = Bukkit.getPlayer(args[4]);
            if (owner == null) {
                player.sendMessage(ChatColor.RED + "Jogador dono não encontrado ou offline.");
                return;
            }
            ownerUuid = owner.getUniqueId();
        }

        Clan clan = plugin.getClanManager().createClan(args[2], args[3], ownerUuid);
        if (clan == null) {
            player.sendMessage(ChatColor.RED + "Já existe um clan com este nome.");
            return;
        }
        player.sendMessage(ChatColor.GREEN + "Clan '" + ChatColor.GOLD + args[2] + ChatColor.GREEN + "' criado como admin.");
    }

    private void handleAdminDisband(Player player, String[] args) {
        if (args.length < 3) {
            player.sendMessage(ChatColor.RED + "Uso: /clan admin disband <clan>");
            return;
        }
        Clan clan = plugin.getClanManager().getClan(args[2]);
        if (clan == null) {
            player.sendMessage(ChatColor.RED + "Clan não encontrado.");
            return;
        }
        String clanName = clan.getName();
        plugin.getClanManager().deleteClan(clan);
        player.sendMessage(ChatColor.GREEN + "Clan '" + ChatColor.GOLD + clanName + ChatColor.GREEN + "' dissolvido como admin.");
    }

    private void handleAdminAdd(Player player, String[] args) {
        if (args.length < 4) {
            player.sendMessage(ChatColor.RED + "Uso: /clan admin add <jogador> <clan>");
            return;
        }
        Player target = Bukkit.getPlayer(args[2]);
        if (target == null) {
            player.sendMessage(ChatColor.RED + "Jogador não encontrado ou offline.");
            return;
        }
        Clan clan = plugin.getClanManager().getClan(args[3]);
        if (clan == null) {
            player.sendMessage(ChatColor.RED + "Clan não encontrado.");
            return;
        }
        ClanPlayer cp = plugin.getClanManager().getOrCreatePlayer(target.getUniqueId());
        if (cp.getClanId() != null) {
            player.sendMessage(ChatColor.RED + "Este jogador já está em um clan.");
            return;
        }
        if (clan.getMembers().size() >= plugin.getConfig().getInt("clans.max-members", 50)) {
            player.sendMessage(ChatColor.RED + "O clan está cheio.");
            return;
        }
        cp.setClanId(clan.getId());
        cp.setRole(Role.MEMBER);
        cp.setJoinDate(System.currentTimeMillis());
        clan.addMember(target.getUniqueId());
        plugin.getClanManager().savePlayer(cp);
        clan.recalculatePower(plugin.getClanManager());
        plugin.getClanManager().saveClan(clan);
        player.sendMessage(ChatColor.GREEN + target.getName() + " adicionado ao clan '" + clan.getName() + "'.");
    }

    private void handleAdminRemove(Player player, String[] args) {
        if (args.length < 3) {
            player.sendMessage(ChatColor.RED + "Uso: /clan admin remove <jogador>");
            return;
        }
        Player target = Bukkit.getPlayer(args[2]);
        if (target == null) {
            player.sendMessage(ChatColor.RED + "Jogador não encontrado ou offline.");
            return;
        }
        ClanPlayer cp = plugin.getClanManager().getPlayer(target.getUniqueId());
        if (cp == null || cp.getClanId() == null) {
            player.sendMessage(ChatColor.RED + "Este jogador não está em um clan.");
            return;
        }
        Clan clan = plugin.getClanManager().getClan(cp.getClanId());
        if (clan == null) {
            player.sendMessage(ChatColor.RED + "Clan não encontrado.");
            return;
        }
        clan.removeMember(target.getUniqueId());
        cp.setClanId(null);
        cp.setRole(Role.RECRUIT);
        plugin.getClanManager().savePlayer(cp);
        clan.recalculatePower(plugin.getClanManager());
        plugin.getClanManager().saveClan(clan);
        player.sendMessage(ChatColor.GREEN + target.getName() + " removido do clan '" + clan.getName() + "'.");
    }

    private void handleAdminSetRole(Player player, String[] args) {
        if (args.length < 4) {
            player.sendMessage(ChatColor.RED + "Uso: /clan admin setrole <jogador> <role>");
            player.sendMessage(ChatColor.GRAY + "Roles: OWNER, CO_LEADER, MODERATOR, TRUSTED, MEMBER, RECRUIT");
            return;
        }
        Player target = Bukkit.getPlayer(args[2]);
        if (target == null) {
            player.sendMessage(ChatColor.RED + "Jogador não encontrado ou offline.");
            return;
        }
        ClanPlayer cp = plugin.getClanManager().getPlayer(target.getUniqueId());
        if (cp == null || cp.getClanId() == null) {
            player.sendMessage(ChatColor.RED + "Este jogador não está em um clan.");
            return;
        }
        Role role;
        try {
            role = Role.valueOf(args[3].toUpperCase());
        } catch (IllegalArgumentException e) {
            player.sendMessage(ChatColor.RED + "Cargo inválido. Use: OWNER, CO_LEADER, MODERATOR, TRUSTED, MEMBER, RECRUIT");
            return;
        }
        cp.setRole(role);
        plugin.getClanManager().savePlayer(cp);
        player.sendMessage(ChatColor.GREEN + "Cargo de " + target.getName() + " alterado para " + role.name() + ".");
    }

    private void handleAdminSetName(Player player, String[] args) {
        if (args.length < 4) {
            player.sendMessage(ChatColor.RED + "Uso: /clan admin setname <clan> <nome>");
            return;
        }
        Clan clan = plugin.getClanManager().getClan(args[2]);
        if (clan == null) {
            player.sendMessage(ChatColor.RED + "Clan não encontrado.");
            return;
        }
        String newName = args[3];
        if (newName.length() < 3 || newName.length() > 16) {
            player.sendMessage(ChatColor.RED + "O nome deve ter entre 3 e 16 caracteres.");
            return;
        }
        Clan existing = plugin.getClanManager().getClan(newName);
        if (existing != null && !existing.getId().equals(clan.getId())) {
            player.sendMessage(ChatColor.RED + "Já existe um clan com este nome.");
            return;
        }
        String oldName = clan.getName();
        plugin.getClanManager().updateClanName(clan, newName);
        player.sendMessage(ChatColor.GREEN + "Nome do clan '" + ChatColor.GOLD + oldName + ChatColor.GREEN + "' alterado para '" + ChatColor.GOLD + newName + ChatColor.GREEN + "'.");
    }

    private void handleAdminSetTag(Player player, String[] args) {
        if (args.length < 4) {
            player.sendMessage(ChatColor.RED + "Uso: /clan admin settag <clan> <tag>");
            return;
        }
        Clan clan = plugin.getClanManager().getClan(args[2]);
        if (clan == null) {
            player.sendMessage(ChatColor.RED + "Clan não encontrado.");
            return;
        }
        String tag = args[3];
        String visualTag = tag.replaceAll("<[^>]*>", "")
                .replaceAll("&[0-9a-fk-or]|&#[0-9a-fA-F]{6}|(&x(&[0-9a-fA-F]){6})", "");
        if (visualTag.length() < 2 || visualTag.length() > 6) {
            player.sendMessage(ChatColor.RED + "A tag deve ter entre 2 e 6 caracteres visíveis.");
            return;
        }
        clan.setTag(tag);
        plugin.getClanManager().saveClan(clan);
        player.sendMessage(ChatColor.GREEN + "Tag do clan '" + clan.getName() + "' alterada para: " + tag);
    }

    private void handleAdminSetColor(Player player, String[] args) {
        if (args.length < 4) {
            player.sendMessage(ChatColor.RED + "Uso: /clan admin setcolor <clan> <cor>");
            player.sendMessage(ChatColor.GRAY + "Cores: PURPLE, WHITE, RED, BLUE, GREEN, YELLOW, ORANGE, BLACK, CYAN, GRAY, LIME, MAGENTA, PINK, LIGHT_BLUE, LIGHT_GRAY");
            return;
        }
        Clan clan = plugin.getClanManager().getClan(args[2]);
        if (clan == null) {
            player.sendMessage(ChatColor.RED + "Clan não encontrado.");
            return;
        }
        String color = args[3].toUpperCase();
        try {
            org.bukkit.DyeColor.valueOf(color);
        } catch (IllegalArgumentException e) {
            player.sendMessage(ChatColor.RED + "Cor inválida.");
            return;
        }
        clan.setColor(color);
        plugin.getClanManager().saveClan(clan);
        player.sendMessage(ChatColor.GREEN + "Cor do clan '" + clan.getName() + "' alterada para " + color + ".");
    }
}