package com.usk.clans;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import com.usk.clans.update.UpdateType;
import net.wesjd.anvilgui.AnvilGUI;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

public class ClanGUI implements Listener {

    private final UskClans plugin;
    private final Map<UUID, String> clanVaultInventories = new HashMap<>();
    private final Map<UUID, Map<Integer, String>> vaultSnapshots = new HashMap<>();
    private final Map<String, Set<UUID>> vaultViewers = new HashMap<>();

    private enum TextField {
        DESCRIPTION,
        TAG,
        NAME,
        BANK_DEPOSIT,
        BANK_WITHDRAW
    }

    public ClanGUI(UskClans plugin) {
        this.plugin = plugin;
    }

    public void openMainGUI(Player player) {
        ClanPlayer cp = plugin.getClanManager().getOrCreatePlayer(player.getUniqueId());
        if (cp.getClanId() == null) return;
        Clan clan = plugin.getClanManager().getClan(cp.getClanId());
        if (clan == null) return;

        Inventory inv = Bukkit.createInventory(null, 54, "Clan HUD: " + clan.getName());

        org.bukkit.DyeColor bannerColor;
        try {
            bannerColor = org.bukkit.DyeColor.valueOf(clan.getColor());
        } catch (Exception e) {
            bannerColor = org.bukkit.DyeColor.PURPLE;
        }
        ItemStack banner = createItem(org.bukkit.Material.valueOf(bannerColor.name() + "_BANNER"),
                ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + clan.getName(),
                ChatColor.DARK_PURPLE + "Tag: " + UskClans.formatTag(clan.getTag()));
        inv.setItem(4, banner);

        inv.setItem(20, createItem(Material.PAPER,
                ChatColor.YELLOW + "Descrição",
                ChatColor.WHITE + clan.getDescription(),
                "",
                ChatColor.GREEN + "► Clique para alterar"));

        inv.setItem(21, createItem(Material.EXPERIENCE_BOTTLE,
                ChatColor.AQUA + "Nível: " + clan.getLevel(),
                ChatColor.GRAY + "EXP: " + clan.getExp() + "/" + clan.getExpForNextLevel()));

        inv.setItem(22, createItem(Material.DIAMOND_SWORD,
                ChatColor.RED + "Poder: " + clan.getPower(),
                ChatColor.GRAY + "Baseado em membros, nível e PvP"));

        inv.setItem(23, createItem(Material.GOLD_INGOT,
                ChatColor.GOLD + "Banco: $" + String.format("%.2f", clan.getBankBalance()),
                ChatColor.GRAY + "Clique para gerenciar"));

        inv.setItem(24, createItem(Material.CLOCK,
                ChatColor.WHITE + "Criado em",
                ChatColor.GRAY + new SimpleDateFormat("dd/MM/yyyy").format(new Date(clan.getCreationDate()))));

        int online = clan.getOnlineMembers(plugin.getClanManager()).size();
        int totalM = clan.getMembers().size();
        int totalKills = clan.getMembers().stream()
                .mapToInt(u -> { ClanPlayer p = plugin.getClanManager().getPlayer(u); return p != null ? p.getKills() : 0; }).sum();
        inv.setItem(30, createItem(Material.PLAYER_HEAD,
                ChatColor.GREEN + "Membros: " + online + "/" + totalM + " online"));

        inv.setItem(31, createItem(Material.IRON_SWORD,
                ChatColor.RED + "Total de Kills: " + totalKills));

        int allyCount = clan.getAllies().size();
        int rivalCount = clan.getRivalries().size();
        int warCount = clan.getActiveWars().size();
        inv.setItem(32, createItem(Material.GREEN_WOOL,
                ChatColor.GREEN + "Aliados: " + allyCount,
                ChatColor.GRAY + "Rivais: " + rivalCount,
                ChatColor.GRAY + "Guerras ativas: " + warCount));

        inv.setItem(45, createItem(Material.PLAYER_HEAD,
                ChatColor.GREEN + "Membros",
                ChatColor.GRAY + "Clique para ver membros"));

        inv.setItem(46, createItem(Material.GREEN_WOOL,
                ChatColor.GREEN + "Aliados",
                ChatColor.GRAY + "Clique para ver aliados"));

        inv.setItem(47, createItem(Material.RED_WOOL,
                ChatColor.RED + "Rivais",
                ChatColor.GRAY + "Clique para ver rivais"));

        inv.setItem(48, createItem(Material.CROSSBOW,
                ChatColor.DARK_RED + "Guerras",
                ChatColor.GRAY + "Clique para ver guerras"));

        inv.setItem(49, createItem(Material.FIREWORK_ROCKET,
                ChatColor.AQUA + "Eventos",
                ChatColor.GRAY + "Clique para ver eventos"));

        inv.setItem(50, createItem(Material.NETHER_STAR,
                ChatColor.GOLD + "Ranking",
                ChatColor.GRAY + "Top clans do servidor"));

        inv.setItem(51, createItem(Material.COMPARATOR,
                ChatColor.GRAY + "Configurações",
                ChatColor.GRAY + "Gerenciar clan"));

        // Recent updates info
        var updates = plugin.getClanManager().getUpdateService();
        int recentCount = 0;
        if (updates != null) {
            var recent = updates.getRecentUpdates(clan.getId(), 3);
            recentCount = recent.size();
        }
        inv.setItem(25, createItem(Material.WRITABLE_BOOK,
                ChatColor.AQUA + "Últimas Atualizações",
                ChatColor.GRAY + "Clique para ver o histórico completo",
                "",
                ChatColor.GREEN + "► " + recentCount + " atualizações recentes"));

        inv.setItem(52, createItem(Material.WRITABLE_BOOK,
                ChatColor.AQUA + "Atualizações",
                ChatColor.GRAY + "Histórico completo do clã"));

        inv.setItem(53, createItem(Material.ENDER_CHEST,
                ChatColor.LIGHT_PURPLE + "Vault do Clan",
                ChatColor.GRAY + "Baú compartilhado"));

        fillBorders(inv, 0, 8, Material.GRAY_STAINED_GLASS_PANE, " ");
        fillBorders(inv, 36, 44, Material.GRAY_STAINED_GLASS_PANE, " ");

        player.openInventory(inv);
    }

    private void openMembersGUI(Player player, Clan clan, int page) {
        Inventory inv = Bukkit.createInventory(null, 54, "Clan Membros: " + clan.getName() + ":" + page);

        List<UUID> memberList = new ArrayList<>(clan.getMembers());
        int perPage = 36;
        int totalPages = (int) Math.ceil((double) memberList.size() / perPage);
        int start = page * perPage;
        int end = Math.min(start + perPage, memberList.size());

        for (int i = start; i < end; i++) {
            UUID uuid = memberList.get(i);
            ClanPlayer cp = plugin.getClanManager().getPlayer(uuid);
            OfflinePlayer offline = Bukkit.getOfflinePlayer(uuid);
            boolean online = offline.isOnline();

            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta skull = (SkullMeta) head.getItemMeta();
            if (skull != null) {
                skull.setOwningPlayer(offline);
                skull.setDisplayName((online ? ChatColor.GREEN : ChatColor.RED) + offline.getName());
                List<String> lore = new ArrayList<>();
                if (cp != null) {
                    String roleDisplay = cp.getCustomRoleName() != null && !cp.getCustomRoleName().isEmpty()
                            ? cp.getCustomRoleName() : cp.getRole().name();
                    lore.add(ChatColor.GRAY + "Cargo: " + getRoleColor(cp.getRole()) + roleDisplay);
                    lore.add(ChatColor.GRAY + "Kills: " + ChatColor.WHITE + cp.getKills() +
                            ChatColor.GRAY + " | Mortes: " + ChatColor.WHITE + cp.getDeaths());
                    lore.add(ChatColor.GRAY + "KDR: " + ChatColor.WHITE + String.format("%.2f", cp.getKdr()));
                    lore.add(ChatColor.GRAY + "EXP Contribuída: " + ChatColor.WHITE + cp.getContributedExp());
                    lore.add(ChatColor.GRAY + "Entrou: " + new SimpleDateFormat("dd/MM/yyyy").format(new Date(cp.getJoinDate())));
                    if (online) {
                        org.bukkit.Location l = cp.getLocation();
                        if (l != null) {
                            lore.add(ChatColor.GRAY + "Mundo: " + ChatColor.WHITE + l.getWorld().getName());
                            lore.add(ChatColor.GRAY + "Coords: " + ChatColor.WHITE + (int)l.getX() + ", " + (int)l.getY() + ", " + (int)l.getZ());
                        }
                    }
                    lore.add("");
                    lore.add(ChatColor.YELLOW + "Clique esquerdo para promover");
                    lore.add(ChatColor.YELLOW + "Clique direito para rebaixar");
                    lore.add(ChatColor.RED + "Shift para expulsar");
                    lore.add(ChatColor.AQUA + "Q para teleportar ao membro");
                }
                skull.setLore(lore);
                head.setItemMeta(skull);
            }
            inv.setItem(i - start, head);
        }

        if (page > 0) inv.setItem(48, createItem(Material.ARROW, ChatColor.WHITE + "Anterior"));
        inv.setItem(49, createItem(Material.BARRIER, ChatColor.RED + "Voltar"));
        if (page < totalPages - 1) inv.setItem(50, createItem(Material.ARROW, ChatColor.WHITE + "Próximo"));

        fillBorders(inv, 36, 44, Material.GRAY_STAINED_GLASS_PANE, " ");
        fixArrows(inv);
        player.openInventory(inv);
    }

    private void openAlliesGUI(Player player, Clan clan, int page) {
        Inventory inv = Bukkit.createInventory(null, 54, "Clan Aliados: " + clan.getName() + ":" + page);

        List<String> allyList = new ArrayList<>(clan.getAllies());
        int perPage = 21;
        int totalPages = (int) Math.ceil((double) allyList.size() / perPage);
        int start = page * perPage;
        int end = Math.min(start + perPage, allyList.size());

        for (int i = start; i < end; i++) {
            String allyId = allyList.get(i);
            Clan allyClan = plugin.getClanManager().getClan(allyId);
            if (allyClan != null) {
                inv.setItem(10 + (i - start), createItem(Material.GREEN_BANNER,
                        ChatColor.GREEN + allyClan.getName(),
                        ChatColor.GRAY + "Tag: " + UskClans.formatTag(allyClan.getTag()),
                        ChatColor.GRAY + "Membros: " + allyClan.getMembers().size(),
                        ChatColor.GRAY + "Poder: " + allyClan.getPower(),
                        ChatColor.RED + "Clique esquerdo para remover aliança"));
            }
        }

        inv.setItem(44, createItem(Material.EMERALD,
                ChatColor.GREEN + "" + ChatColor.BOLD + "Adicionar Aliado",
                ChatColor.GRAY + "Clique para ver clans disponíveis"));

        int pendingCount = clan.getAllyRequestsReceived().size();
        inv.setItem(43, createItem(Material.WRITABLE_BOOK,
                ChatColor.GOLD + "Pedidos Pendentes: " + pendingCount,
                ChatColor.GRAY + "Clique para ver pedidos de aliança"));

        inv.setItem(49, createItem(Material.BARRIER, ChatColor.RED + "Voltar"));
        if (page > 0) inv.setItem(48, createItem(Material.ARROW, ChatColor.WHITE + "Anterior"));
        if (page < totalPages - 1) inv.setItem(50, createItem(Material.ARROW, ChatColor.WHITE + "Próximo"));

        fillBorders(inv, 0, 8, Material.GRAY_STAINED_GLASS_PANE, " ");
        fillBorders(inv, 36, 42, Material.GRAY_STAINED_GLASS_PANE, " ");
        fixArrows(inv);
        player.openInventory(inv);
    }

    private void openRivalsGUI(Player player, Clan clan, int page) {
        Inventory inv = Bukkit.createInventory(null, 54, "Clan Rivais: " + clan.getName() + ":" + page);

        List<String> rivalList = new ArrayList<>(clan.getRivalries());
        int perPage = 28;
        int totalPages = (int) Math.ceil((double) rivalList.size() / perPage);
        int start = page * perPage;
        int end = Math.min(start + perPage, rivalList.size());

        for (int i = start; i < end; i++) {
            String rivalId = rivalList.get(i);
            Clan rivalClan = plugin.getClanManager().getClan(rivalId);
            if (rivalClan != null) {
                inv.setItem(10 + (i - start), createItem(Material.RED_BANNER,
                        ChatColor.RED + rivalClan.getName(),
                        ChatColor.GRAY + "Tag: " + UskClans.formatTag(rivalClan.getTag()),
                        ChatColor.GRAY + "Membros: " + rivalClan.getMembers().size(),
                        ChatColor.GRAY + "Poder: " + rivalClan.getPower(),
                        ChatColor.RED + "Clique para remover rivalidade"));
            }
        }

        inv.setItem(49, createItem(Material.BARRIER, ChatColor.RED + "Voltar"));
        if (page > 0) inv.setItem(48, createItem(Material.ARROW, ChatColor.WHITE + "Anterior"));
        if (page < totalPages - 1) inv.setItem(50, createItem(Material.ARROW, ChatColor.WHITE + "Próximo"));

        fillBorders(inv, 36, 44, Material.GRAY_STAINED_GLASS_PANE, " ");
        fixArrows(inv);
        player.openInventory(inv);
    }

    private void openWarsGUI(Player player, Clan clan, int page) {
        Inventory inv = Bukkit.createInventory(null, 54, "Clan Guerras: " + clan.getName() + ":" + page);

        int slot = 10;
        for (String enemyId : clan.getActiveWars().keySet()) {
            ClanWar war = clan.getActiveWars().get(enemyId);
            Clan enemy = plugin.getClanManager().getClan(enemyId);
            if (enemy != null) {
                List<String> lore = new ArrayList<>();
                lore.add(ChatColor.GRAY + "Status: " +
                        (war.getState() == ClanWar.State.ACTIVE ? ChatColor.RED + "ATIVA" : ChatColor.YELLOW + war.getStatus()));
                lore.add(ChatColor.GRAY + "Placar: " + ChatColor.WHITE + clan.getName() + " " + war.getScore(clan) +
                        ChatColor.GRAY + " x " + ChatColor.WHITE + war.getScore(enemy) + " " + enemy.getName());
                String duration = formatDuration(System.currentTimeMillis() - war.getStartTime());
                lore.add(ChatColor.GRAY + "Duração: " + ChatColor.WHITE + duration);
                lore.add("");
                lore.add(ChatColor.RED + "Clique direito para finalizar");
                inv.setItem(slot++, createItem(Material.CROSSBOW,
                        ChatColor.DARK_RED + "Guerra vs " + enemy.getName(), lore.toArray(new String[0])));
            }
        }

        if (clan.getWarHistory().size() > 0) {
            for (int i = 0; i < Math.min(clan.getWarHistory().size(), 5); i++) {
                ClanWar war = clan.getWarHistory().get(clan.getWarHistory().size() - 1 - i);
                String vs = war.getClanId1().equals(clan.getId()) ? war.getClanId2() : war.getClanId1();
                Clan enemy = plugin.getClanManager().getClan(vs);
                String winner = war.getWinnerId() == null ? "Empate" :
                        war.getWinnerId().equals(clan.getId()) ? ChatColor.GREEN + "VITÓRIA" : ChatColor.RED + "DERROTA";
                inv.setItem(28 + i, createItem(Material.PAPER,
                        ChatColor.GRAY + "vs " + (enemy != null ? enemy.getName() : vs),
                        ChatColor.GOLD + "Resultado: " + winner,
                        ChatColor.GRAY + "Placar: " + war.getScore1() + " x " + war.getScore2()));
            }
        }

        inv.setItem(49, createItem(Material.BARRIER, ChatColor.RED + "Voltar"));
        fillBorders(inv, 0, 8, Material.GRAY_STAINED_GLASS_PANE, " ");
        fillBorders(inv, 36, 44, Material.GRAY_STAINED_GLASS_PANE, " ");
        player.openInventory(inv);
    }

    public void openRankingGUI(Player player, int page) {
        Inventory inv = Bukkit.createInventory(null, 54, "Clan Ranking: " + page);

        List<Clan> topClans = plugin.getClanManager().getTopClans(36);
        int perPage = 28;
        int totalPages = (int) Math.ceil((double) topClans.size() / perPage);
        int start = page * perPage;
        int end = Math.min(start + perPage, topClans.size());

        inv.setItem(0, createItem(Material.PURPLE_BANNER,
                ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "TOP CLANS",
                ChatColor.GRAY + "Ranking por Poder"));

        for (int i = start; i < end; i++) {
            int rank = i + 1;
            Clan clan = topClans.get(i);
            Material icon = rank == 1 ? Material.GOLD_BLOCK : rank == 2 ? Material.IRON_BLOCK :
                    rank == 3 ? Material.COPPER_BLOCK : Material.WHITE_WOOL;

            int online = clan.getOnlineMembers(plugin.getClanManager()).size();
            inv.setItem(10 + (i - start), createItem(icon,
                    ChatColor.GOLD + "#" + rank + " " + ChatColor.WHITE + clan.getName(),
                    ChatColor.GRAY + "Tag: " + UskClans.formatTag(clan.getTag()),
                    ChatColor.GRAY + "Nível: " + ChatColor.AQUA + clan.getLevel(),
                    ChatColor.GRAY + "Poder: " + ChatColor.RED + clan.getPower(),
                    ChatColor.GRAY + "Membros: " + ChatColor.GREEN + online + "/" + clan.getMembers().size(),
                    ChatColor.GRAY + "Aliados: " + clan.getAllies().size(),
                    ChatColor.GRAY + "Clique para mais detalhes"));
        }

        inv.setItem(49, createItem(Material.BARRIER, ChatColor.RED + "Voltar"));
        inv.setItem(47, createItem(Material.DIAMOND_SWORD,
                ChatColor.GREEN + "Por Poder", ChatColor.GRAY + "Ranking atual: Poder"));
        inv.setItem(51, createItem(Material.PLAYER_HEAD,
                ChatColor.GREEN + "Por Membros", ChatColor.GRAY + "Mudar ranking"));

        if (page > 0) inv.setItem(48, createItem(Material.ARROW, ChatColor.WHITE + "Anterior"));
        if (page < totalPages - 1) inv.setItem(50, createItem(Material.ARROW, ChatColor.WHITE + "Próximo"));

        for (int i = 0; i < 9; i++) inv.setItem(i, createItem(Material.GRAY_STAINED_GLASS_PANE, " "));
        for (int i = 45; i < 54; i++) inv.setItem(i, createItem(Material.GRAY_STAINED_GLASS_PANE, " "));

        fixArrows(inv);
        player.openInventory(inv);
    }

    private void openSettingsGUI(Player player, Clan clan) {
        Inventory inv = Bukkit.createInventory(null, 27, "Clan Config: " + clan.getName());

        inv.setItem(10, createItem(Material.IRON_SWORD,
                ChatColor.GOLD + "Friendly Fire",
                ChatColor.GRAY + "Status: " + (clan.isFriendlyFire() ? ChatColor.GREEN + "ATIVADO" : ChatColor.RED + "DESATIVADO"),
                ChatColor.YELLOW + "Clique para alternar"));

        boolean feedToggle = plugin.getConfig().getBoolean("updates.show-on-login", true);
        inv.setItem(11, createItem(Material.BOOK,
                ChatColor.AQUA + "Feed de Atualizações",
                ChatColor.GRAY + "Status: " + (feedToggle ? ChatColor.GREEN + "ATIVADO" : ChatColor.RED + "DESATIVADO"),
                ChatColor.YELLOW + "Clique para alternar o auto-display no login"));

        inv.setItem(12, createItem(Material.PAPER,
                ChatColor.YELLOW + "Mudar Descrição",
                ChatColor.GRAY + "Atual: " + ChatColor.WHITE + clan.getDescription(),
                "",
                ChatColor.GREEN + "► Clique para alterar"));

        inv.setItem(13, createItem(Material.NAME_TAG,
                ChatColor.AQUA + "Mudar Tag",
                ChatColor.GRAY + "Tag atual: " + ChatColor.WHITE + clan.getTag(),
                "",
                ChatColor.GREEN + "► Clique para alterar"));

        inv.setItem(14, createItem(Material.EMERALD,
                ChatColor.GREEN + "Depositar",
                ChatColor.GRAY + "Banco: $" + String.format("%.2f", clan.getBankBalance()),
                ChatColor.GREEN + "Clique para depositar"));

        inv.setItem(15, createItem(Material.NAME_TAG,
                ChatColor.AQUA + "Mudar Nome",
                ChatColor.GRAY + "Nome atual: " + ChatColor.WHITE + clan.getName(),
                "",
                ChatColor.GREEN + "► Clique para alterar"));

        inv.setItem(16, createItem(Material.REDSTONE,
                ChatColor.RED + "Sacar",
                ChatColor.GRAY + "Banco: $" + String.format("%.2f", clan.getBankBalance()),
                ChatColor.RED + "Clique para sacar"));

        inv.setItem(22, createItem(Material.BARRIER, ChatColor.RED + "Voltar"));

        fillBorders(inv, 0, 8, Material.GRAY_STAINED_GLASS_PANE, " ");
        fillBorders(inv, 18, 26, Material.GRAY_STAINED_GLASS_PANE, " ");

        player.openInventory(inv);
    }

    private void openVaultGUI(Player player, Clan clan) {
        Inventory inv = Bukkit.createInventory(null, 54, "Clan Vault: " + clan.getName());
        Map<Integer, String> snapshot = new HashMap<>();
        for (int i = 0; i < 54; i++) {
            String base64 = plugin.getClanManager().getVaultItem(clan.getId(), i);
            if (base64 != null) {
                try {
                    ItemStack item = ItemStack.deserializeBytes(Base64.getDecoder().decode(base64));
                    inv.setItem(i, item);
                    snapshot.put(i, base64);
                } catch (Exception ignored) {}
            }
        }
        clanVaultInventories.put(player.getUniqueId(), clan.getId());
        vaultSnapshots.put(player.getUniqueId(), snapshot);
        vaultViewers.computeIfAbsent(clan.getId(), k -> new HashSet<>()).add(player.getUniqueId());
        player.openInventory(inv);
    }

    private void openAllClansGUI(Player player, Clan clan, int page) {
        Inventory inv = Bukkit.createInventory(null, 54, "Clan AddAliado: " + clan.getName() + ":" + page);

        List<Clan> allClans = plugin.getClanManager().getClans().stream()
                .filter(c -> !c.getId().equals(clan.getId()) && !clan.isAlly(c.getId()))
                .collect(java.util.stream.Collectors.toList());

        int perPage = 36;
        int totalPages = (int) Math.ceil((double) allClans.size() / perPage);
        int start = page * perPage;
        int end = Math.min(start + perPage, allClans.size());

        for (int i = start; i < end; i++) {
            Clan c = allClans.get(i);
            boolean alreadySent = clan.getAllyRequestsSent().containsKey(c.getId());
            Material icon = alreadySent ? Material.LIGHT_GRAY_BANNER : Material.WHITE_BANNER;
            inv.setItem(i - start, createItem(icon,
                    ChatColor.YELLOW + c.getName(),
                    ChatColor.GRAY + "Tag: " + UskClans.formatTag(c.getTag()),
                    ChatColor.GRAY + "Membros: " + c.getMembers().size(),
                    ChatColor.GRAY + "Poder: " + c.getPower(),
                    alreadySent ? ChatColor.GRAY + "Pedido já enviado" : ChatColor.GREEN + "Clique para enviar pedido"));
        }

        inv.setItem(49, createItem(Material.BARRIER, ChatColor.RED + "Voltar"));
        if (page > 0) inv.setItem(48, createItem(Material.ARROW, ChatColor.WHITE + "Anterior"));
        if (page < totalPages - 1) inv.setItem(50, createItem(Material.ARROW, ChatColor.WHITE + "Próximo"));

        fillBorders(inv, 45, 53, Material.GRAY_STAINED_GLASS_PANE, " ");
        fixArrows(inv);
        player.openInventory(inv);
    }

    private void openAllyRequestsGUI(Player player, Clan clan) {
        Inventory inv = Bukkit.createInventory(null, 54, "Clan PedidosAlly: " + clan.getName());

        int slot = 10;
        for (Map.Entry<String, Long> entry : clan.getAllyRequestsReceived().entrySet()) {
            Clan requester = plugin.getClanManager().getClan(entry.getKey());
            if (requester != null) {
                long elapsed = (System.currentTimeMillis() - entry.getValue()) / 1000;
                inv.setItem(slot, createItem(Material.BLUE_BANNER,
                        ChatColor.AQUA + requester.getName(),
                        ChatColor.GRAY + "Tag: " + UskClans.formatTag(requester.getTag()),
                        ChatColor.GRAY + "Membros: " + requester.getMembers().size(),
                        ChatColor.GRAY + "Poder: " + requester.getPower(),
                        ChatColor.GRAY + "Enviado há: " + elapsed + "s",
                        "",
                        ChatColor.GREEN + "Clique esquerdo para ACEITAR",
                        ChatColor.RED + "Clique direito para RECUSAR"));
                slot++;
            }
        }

        if (slot == 10) {
            inv.setItem(22, createItem(Material.PAPER,
                    ChatColor.GRAY + "Nenhum pedido pendente"));
        }

        inv.setItem(49, createItem(Material.BARRIER, ChatColor.RED + "Voltar"));
        fillBorders(inv, 45, 53, Material.GRAY_STAINED_GLASS_PANE, " ");
        player.openInventory(inv);
    }

    public void openEventsGUI(Player player, Clan clan, int page) {
        List<ClanEvent> clanEvents = plugin.getEventManager().getEventsByClan(clan.getId());
        Inventory inv = Bukkit.createInventory(null, 54, "Clan Eventos: " + clan.getName() + ":" + page);

        int perPage = 28;
        int totalPages = (int) Math.ceil((double) Math.max(clanEvents.size(), 1) / perPage);
        int start = page * perPage;
        int end = Math.min(start + perPage, clanEvents.size());

        for (int i = start; i < end; i++) {
            ClanEvent event = clanEvents.get(i);
            Material icon = event.getState() == ClanEvent.EventState.CREATED ? Material.WRITABLE_BOOK :
                    event.getState() == ClanEvent.EventState.ACTIVE ? Material.ENCHANTED_BOOK :
                            Material.BOOK;

            inv.setItem(10 + (i - start), createItem(icon,
                    getStateColor(event.getState()) + event.getName(),
                    ChatColor.GRAY + "Tipo: " + ChatColor.WHITE + event.getType().getDisplayName(),
                    ChatColor.GRAY + "Status: " + getStateColor(event.getState()) + event.getStateDisplay(),
                    ChatColor.GRAY + "Participantes: " + ChatColor.WHITE + event.getParticipantCount() + "/" + event.getMaxParticipants(),
                    ChatColor.GRAY + "EXP: " + ChatColor.WHITE + event.getRewardExp() + " | Dinheiro: $" + event.getRewardMoney(),
                    "",
                    ChatColor.YELLOW + "Clique esquerdo para ver detalhes",
                    ChatColor.RED + "Clique direito para " + (event.getState() == ClanEvent.EventState.CREATED ? "deletar" : "fechar")));
        }

        if (clanEvents.isEmpty()) {
            inv.setItem(22, createItem(Material.PAPER,
                    ChatColor.GRAY + "Nenhum evento criado",
                    ChatColor.YELLOW + "Crie um com o botão abaixo!"));
        }

        inv.setItem(45, createItem(Material.EMERALD,
                ChatColor.GREEN + "" + ChatColor.BOLD + "Criar Evento",
                ChatColor.GRAY + "Clique para criar um novo evento"));

        inv.setItem(49, createItem(Material.BARRIER, ChatColor.RED + "Voltar"));
        if (page > 0) inv.setItem(48, createItem(Material.ARROW, ChatColor.WHITE + "Anterior"));
        if (page < totalPages - 1) inv.setItem(50, createItem(Material.ARROW, ChatColor.WHITE + "Próximo"));

        fillBorders(inv, 0, 8, Material.GRAY_STAINED_GLASS_PANE, " ");
        fillBorders(inv, 46, 53, Material.GRAY_STAINED_GLASS_PANE, " ");
        fixArrows(inv);
        player.openInventory(inv);
    }

    private void openCreateEventGUI(Player player, Clan clan) {
        Inventory inv = Bukkit.createInventory(null, 27, "Clan CriarEvento: " + clan.getName());

        inv.setItem(11, createItem(Material.DIAMOND_SWORD,
                ChatColor.RED + "" + ChatColor.BOLD + "Torneio PvP",
                ChatColor.GRAY + "Batalha entre membros",
                ChatColor.GRAY + "Vence quem tiver mais kills",
                ChatColor.GREEN + "Clique para criar"));

        inv.setItem(13, createItem(Material.LEATHER_BOOTS,
                ChatColor.AQUA + "" + ChatColor.BOLD + "Parkour",
                ChatColor.GRAY + "Percurso de parkour",
                ChatColor.GRAY + "Vence quem completar mais rápido",
                ChatColor.GREEN + "Clique para criar"));

        inv.setItem(15, createItem(Material.MINECART,
                ChatColor.YELLOW + "" + ChatColor.BOLD + "Corrida",
                ChatColor.GRAY + "Corrida até um destino",
                ChatColor.GRAY + "Vence quem chegar primeiro",
                ChatColor.GREEN + "Clique para criar"));

        inv.setItem(22, createItem(Material.BARRIER, ChatColor.RED + "Voltar"));

        fillBorders(inv, 0, 8, Material.GRAY_STAINED_GLASS_PANE, " ");
        fillBorders(inv, 18, 26, Material.GRAY_STAINED_GLASS_PANE, " ");
        player.openInventory(inv);
    }

    private void openEventDetailGUI(Player player, Clan clan, ClanEvent event) {
        Inventory inv = Bukkit.createInventory(null, 54, "Clan EventoDetalhe: " + event.getId());

        inv.setItem(4, createItem(Material.ENCHANTED_BOOK,
                getStateColor(event.getState()) + "" + ChatColor.BOLD + event.getName(),
                ChatColor.GRAY + "Tipo: " + ChatColor.WHITE + event.getType().getDisplayName(),
                ChatColor.GRAY + "Status: " + getStateColor(event.getState()) + event.getStateDisplay(),
                ChatColor.GRAY + "Duração: " + ChatColor.WHITE + event.getDuration()));

        inv.setItem(20, createItem(Material.PLAYER_HEAD,
                ChatColor.GREEN + "Participantes: " + event.getParticipantCount() + "/" + event.getMaxParticipants()));

        inv.setItem(22, createItem(Material.EXPERIENCE_BOTTLE,
                ChatColor.AQUA + "Recompensa: " + event.getRewardExp() + " EXP"));

        inv.setItem(24, createItem(Material.GOLD_INGOT,
                ChatColor.GOLD + "Recompensa: $" + String.format("%.0f", event.getRewardMoney())));

        int slot = 28;
        int count = 0;
        for (Map.Entry<UUID, Integer> entry : event.getRanking()) {
            if (count >= 14) break;
            UUID uuid = entry.getKey();
            org.bukkit.OfflinePlayer op = Bukkit.getOfflinePlayer(uuid);
            inv.setItem(slot++, createItem(Material.PAPER,
                    ChatColor.WHITE + op.getName(),
                    ChatColor.GRAY + "Pontos: " + ChatColor.WHITE + entry.getValue()));
            count++;
        }

        if (event.getState() == ClanEvent.EventState.CREATED) {
            inv.setItem(47, createItem(Material.EMERALD,
                    ChatColor.GREEN + "Iniciar Evento",
                    ChatColor.GRAY + "Começa o evento agora"));

            inv.setItem(49, createItem(Material.GREEN_WOOL,
                    ChatColor.GREEN + "Entrar no Evento",
                    ChatColor.GRAY + "Participar deste evento"));

            inv.setItem(51, createItem(Material.BARRIER,
                    ChatColor.RED + "Voltar"));
        } else if (event.getState() == ClanEvent.EventState.ACTIVE) {
            inv.setItem(49, createItem(Material.REDSTONE,
                    ChatColor.RED + "Encerrar Evento",
                    ChatColor.GRAY + "Finaliza e distribui recompensas"));

            inv.setItem(51, createItem(Material.BARRIER,
                    ChatColor.RED + "Voltar"));
        } else {
            inv.setItem(49, createItem(Material.BARRIER, ChatColor.RED + "Voltar"));
        }

        fillBorders(inv, 0, 8, Material.GRAY_STAINED_GLASS_PANE, " ");
        fillBorders(inv, 45, 53, Material.GRAY_STAINED_GLASS_PANE, " ");
        player.openInventory(inv);
    }

    private ChatColor getStateColor(ClanEvent.EventState state) {
        switch (state) {
            case CREATED: return ChatColor.YELLOW;
            case ACTIVE: return ChatColor.GREEN;
            case ENDED: return ChatColor.RED;
            default: return ChatColor.WHITE;
        }
    }

    // ---------- Bank GUI ----------

    private void openBankGUI(Player player, Clan clan) {
        double balance = clan.getBankBalance();
        Inventory inv = Bukkit.createInventory(null, 27, "Clan Banco: " + clan.getName());

        inv.setItem(13, createItem(Material.GOLD_INGOT,
                ChatColor.GOLD + "" + ChatColor.BOLD + "Saldo do Banco",
                ChatColor.WHITE + "$" + String.format("%.2f", balance)));

        double playerBal = plugin.getVaultManager().getEconomy() != null
                ? plugin.getVaultManager().getEconomy().getBalance(player) : 0;
        inv.setItem(11, createItem(Material.EMERALD,
                ChatColor.GREEN + "" + ChatColor.BOLD + "Depositar",
                ChatColor.GRAY + "Seu saldo: $" + String.format("%.2f", playerBal),
                "",
                ChatColor.GREEN + "► Clique para depositar"));

        inv.setItem(15, createItem(Material.REDSTONE,
                ChatColor.RED + "" + ChatColor.BOLD + "Sacar",
                ChatColor.GRAY + "Banco: $" + String.format("%.2f", balance),
                "",
                ChatColor.RED + "► Clique para sacar"));

        inv.setItem(26, createItem(Material.BARRIER, ChatColor.RED + "Voltar"));

        fillEmpty(inv, Material.GRAY_STAINED_GLASS_PANE, " ");
        player.openInventory(inv);
    }

    // ---------- Anvil Text Editor (WesJD AnvilGUI) ----------

    private void openTextAnvil(Player player, Clan clan, String currentText, TextField field, String previousTitle) {
        String clanId = clan.getId();
        String clanName = clan.getName();
        new AnvilGUI.Builder()
            .onClick((slot, stateSnapshot) -> {
                if (slot != AnvilGUI.Slot.OUTPUT) {
                    return Collections.emptyList();
                }
                handleTextEditResult(stateSnapshot.getPlayer(), stateSnapshot.getText(), clanId, field, previousTitle);
                return Collections.singletonList(AnvilGUI.ResponseAction.close());
            })
            .text(currentText == null || currentText.isEmpty() ? "Digite o texto" : currentText)
            .title("Clan Editar: " + clanName)
            .plugin(plugin)
            .open(player);
    }

    private void handleTextEditResult(Player player, String newText, String clanId, TextField field, String previousTitle) {
        Clan clan = plugin.getClanManager().getClan(clanId);
        if (clan == null) {
            player.sendMessage(ChatColor.RED + "Clan não encontrado.");
            return;
        }

        if (newText == null || newText.trim().isEmpty()) {
            player.sendMessage(ChatColor.RED + "Texto inválido.");
            return;
        }

        String trimmed = newText.trim();

        switch (field) {
            case TAG:
                String visualTag = trimmed.replaceAll("<[^>]*>", "")
                                          .replaceAll("&[0-9a-fk-or]|&#[0-9a-fA-F]{6}|(&x(&[0-9a-fA-F]){6})", "");
                if (visualTag.length() < 2 || visualTag.length() > 6) {
                    player.sendMessage(ChatColor.RED + "A tag deve ter entre 2 e 6 caracteres visíveis (códigos de cor não contam).");
                    return;
                }
                ClanPlayer tagCp = plugin.getClanManager().getPlayer(player.getUniqueId());
                if (tagCp == null || !tagCp.getRole().isAtLeast(Role.CO_LEADER)) {
                    player.sendMessage(ChatColor.RED + "Apenas Co-Líder+ pode alterar a tag.");
                    return;
                }
                String oldTag = clan.getTag();
                clan.setTag(trimmed);
                plugin.getClanManager().saveClan(clan);
                com.usk.clans.update.ClanUpdateService us = plugin.getClanManager().getUpdateService();
                if (us != null) {
                    us.log(clan.getId(), UpdateType.ADMIN_TAG_CHANGE, player,
                            "Tag alterada de '" + oldTag + "' para '" + trimmed + "'");
                }
                player.sendMessage(ChatColor.GREEN + "Tag do clan atualizada para: " + ChatColor.WHITE + trimmed);
                break;

            case NAME:
                if (trimmed.length() < 3 || trimmed.length() > 16) {
                    player.sendMessage(ChatColor.RED + "O nome deve ter entre 3 e 16 caracteres.");
                    return;
                }
                ClanPlayer nameCp = plugin.getClanManager().getPlayer(player.getUniqueId());
                if (nameCp == null || !nameCp.getRole().isAtLeast(Role.CO_LEADER)) {
                    player.sendMessage(ChatColor.RED + "Apenas Co-Líder+ pode alterar o nome.");
                    return;
                }
                Clan existing = plugin.getClanManager().getClan(trimmed);
                if (existing != null && !existing.getId().equals(clanId)) {
                    player.sendMessage(ChatColor.RED + "Já existe um clan com este nome.");
                    return;
                }
                plugin.getClanManager().updateClanName(clan, trimmed);
                player.sendMessage(ChatColor.GREEN + "Nome do clan alterado para: " + ChatColor.WHITE + trimmed);
                break;

            case DESCRIPTION:
                if (trimmed.length() > 100) {
                    player.sendMessage(ChatColor.RED + "A descrição deve ter no máximo 100 caracteres.");
                    return;
                }
                clan.setDescription(trimmed);
                plugin.getClanManager().saveClan(clan);
                player.sendMessage(ChatColor.GREEN + "Descrição atualizada!");
                break;

            case BANK_DEPOSIT:
                double depAmount;
                try {
                    depAmount = Double.parseDouble(trimmed);
                } catch (NumberFormatException e) {
                    player.sendMessage(ChatColor.RED + "Valor inválido. Digite apenas números.");
                    return;
                }
                if (depAmount <= 0) {
                    player.sendMessage(ChatColor.RED + "Valor deve ser positivo.");
                    return;
                }
                if (plugin.getVaultManager().getEconomy() == null) {
                    player.sendMessage(ChatColor.RED + "Economia indisponível.");
                    return;
                }
                if (!plugin.getVaultManager().getEconomy().has(player, depAmount)) {
                    player.sendMessage(ChatColor.RED + "Saldo insuficiente.");
                    return;
                }
                plugin.getVaultManager().getEconomy().withdrawPlayer(player, depAmount);
                clan.deposit(depAmount);
                plugin.getClanManager().saveClan(clan);
                player.sendMessage(ChatColor.GREEN + "Depositado $" + String.format("%.2f", depAmount) + " no banco do clan.");
                break;

            case BANK_WITHDRAW:
                ClanPlayer cp = plugin.getClanManager().getPlayer(player.getUniqueId());
                if (cp == null || !cp.getRole().isAtLeast(Role.CO_LEADER)) {
                    player.sendMessage(ChatColor.RED + "Apenas Co-Líder+ pode sacar do banco.");
                    return;
                }
                double wdAmount;
                try {
                    wdAmount = Double.parseDouble(trimmed);
                } catch (NumberFormatException e) {
                    player.sendMessage(ChatColor.RED + "Valor inválido. Digite apenas números.");
                    return;
                }
                if (wdAmount <= 0) {
                    player.sendMessage(ChatColor.RED + "Valor deve ser positivo.");
                    return;
                }
                if (clan.getBankBalance() < wdAmount) {
                    player.sendMessage(ChatColor.RED + "O banco do clan não tem fundos suficientes.");
                    return;
                }
                clan.withdraw(wdAmount);
                plugin.getClanManager().saveClan(clan);
                if (plugin.getVaultManager().getEconomy() != null) {
                    plugin.getVaultManager().getEconomy().depositPlayer(player, wdAmount);
                }
                player.sendMessage(ChatColor.GREEN + "Sacado $" + String.format("%.2f", wdAmount) + " do banco do clan.");
                break;
        }

        // Return to previous GUI
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (previousTitle.startsWith("Clan HUD:")) {
                openMainGUI(player);
            } else if (previousTitle.startsWith("Clan Config:")) {
                openSettingsGUI(player, clan);
            } else {
                openBankGUI(player, clan);
            }
        });
    }

    // Utility methods
    private ItemStack createItem(Material mat, String name, String... lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            if (lore.length > 0) meta.setLore(Arrays.asList(lore));
            item.setItemMeta(meta);
        }
        return item;
    }

    private void fillBorders(Inventory inv, int start, int end, Material mat, String name) {
        ItemStack item = createItem(mat, name);
        for (int i = start; i <= end; i++) inv.setItem(i, item);
    }

    private void fillEmpty(Inventory inv, Material mat, String name) {
        ItemStack item = createItem(mat, name);
        for (int i = 0; i < inv.getSize(); i++) {
            if (inv.getItem(i) == null || inv.getItem(i).getType() == Material.AIR) {
                inv.setItem(i, item);
            }
        }
    }

    private void fixArrows(Inventory inv) {
        if (inv.getItem(48) != null && inv.getItem(48).getType() == Material.ARROW) {
            ItemMeta meta = inv.getItem(48).getItemMeta();
            meta.setDisplayName(ChatColor.WHITE + "\u2190 Anterior");
            inv.getItem(48).setItemMeta(meta);
        }
        if (inv.getItem(50) != null && inv.getItem(50).getType() == Material.ARROW) {
            ItemMeta meta = inv.getItem(50).getItemMeta();
            meta.setDisplayName(ChatColor.WHITE + "Próximo \u2192");
            inv.getItem(50).setItemMeta(meta);
        }
    }

    private String formatDuration(long millis) {
        long seconds = millis / 1000;
        long minutes = seconds / 60;
        seconds %= 60;
        return minutes + "m " + seconds + "s";
    }

    private ChatColor getRoleColor(Role role) {
        switch (role) {
            case OWNER: return ChatColor.RED;
            case CO_LEADER: return ChatColor.GOLD;
            case MODERATOR: return ChatColor.GREEN;
            case TRUSTED: return ChatColor.AQUA;
            case MEMBER: return ChatColor.WHITE;
            case RECRUIT: return ChatColor.GRAY;
            default: return ChatColor.WHITE;
        }
    }

    private void syncVaultSlot(String clanId, int slot, ItemStack item) {
        Set<UUID> viewers = vaultViewers.get(clanId);
        if (viewers == null) return;
        for (UUID viewerId : viewers) {
            Player viewer = Bukkit.getPlayer(viewerId);
            if (viewer != null && viewer.getOpenInventory() != null) {
                String t = viewer.getOpenInventory().getTitle();
                if (t.startsWith("Clan Vault:")) {
                    viewer.getOpenInventory().getTopInventory().setItem(slot, item != null ? item.clone() : null);
                }
            }
        }
    }

    // ---------- Events ----------

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        String title = event.getView().getTitle();
        if (!title.startsWith("Clan ") && !title.startsWith("Clan Vault:")) return;

        if (title.startsWith("Clan Vault:")) {
            event.setCancelled(false);
            Player p = (Player) event.getWhoClicked();
            int raw = event.getRawSlot();
            if (raw >= 0 && raw < 54) {
                String cId = clanVaultInventories.get(p.getUniqueId());
                if (cId != null) {
                    int s = raw;
                    Bukkit.getScheduler().runTask(plugin, () -> {
                        ItemStack item = event.getView().getTopInventory().getItem(s);
                        if (item != null && item.getType() != Material.AIR) {
                            plugin.getClanManager().saveVaultItem(cId, s,
                                Base64.getEncoder().encodeToString(item.serializeAsBytes()));
                        } else {
                            plugin.getClanManager().deleteVaultItem(cId, s);
                        }
                        syncVaultSlot(cId, s, item);
                    });
                }
            }
            return;
        }

        event.setCancelled(true);
        Player player = (Player) event.getWhoClicked();
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) return;

        ClanPlayer cp = plugin.getClanManager().getOrCreatePlayer(player.getUniqueId());
        if (cp.getClanId() == null) return;

        Clan clan = plugin.getClanManager().getClan(cp.getClanId());
        if (clan == null) return;

        String itemName = ChatColor.stripColor(clicked.getItemMeta().getDisplayName());

        // ---- Bank GUI ----
        if (title.startsWith("Clan Banco:")) {
            if (itemName.equals("Voltar") || itemName.equals("Back")) {
                openMainGUI(player);
            } else if (itemName.equals("Depositar")) {
                player.closeInventory();
                openTextAnvil(player, clan, "0", TextField.BANK_DEPOSIT, title);
            } else if (itemName.equals("Sacar")) {
                if (cp.getRole().isAtLeast(Role.CO_LEADER)) {
                    player.closeInventory();
                    openTextAnvil(player, clan, "0", TextField.BANK_WITHDRAW, title);
                } else {
                    player.sendMessage(ChatColor.RED + "Apenas Co-Líder+ pode sacar do banco.");
                }
            }
            return;
        }

        // ---- Main HUD ----
        if (title.startsWith("Clan HUD:")) {
            if (itemName.equals("Descrição") || itemName.equals("Description")) {
                if (cp.getRole().isAtLeast(Role.CO_LEADER)) {
                    player.closeInventory();
                    openTextAnvil(player, clan, clan.getDescription(), TextField.DESCRIPTION, title);
                } else {
                    player.sendMessage(ChatColor.RED + "Apenas Co-Líder+ pode alterar a descrição.");
                }
                return;
            }
            if (itemName.startsWith("Banco:")) {
                openBankGUI(player, clan);
                return;
            }
            switch (itemName) {
                case "Membros":
                case "Members": openMembersGUI(player, clan, 0); break;
                case "Aliados":
                case "Allies": openAlliesGUI(player, clan, 0); break;
                case "Rivais":
                case "Rivals": openRivalsGUI(player, clan, 0); break;
                case "Guerras":
                case "Wars": openWarsGUI(player, clan, 0); break;
                case "Eventos":
                case "Events": openEventsGUI(player, clan, 0); break;
                case "Ranking": openRankingGUI(player, 0); break;
                case "Configurações":
                case "Config":
                case "Settings": openSettingsGUI(player, clan); break;
                case "Vault do Clan":
                case "Clan Vault": openVaultGUI(player, clan); break;
                case "Atualizações":
                case "Updates": {
                    var svc = plugin.getClanManager().getUpdateService();
                    if (svc != null) {
                        player.closeInventory();
                        new com.usk.clans.update.ClanUpdatesGUI(
                                plugin.getClanManager(), svc).open(player, 0);
                    }
                    break;
                }
                case "Últimas Atualizações":
                case "Last Updates": {
                    var svc = plugin.getClanManager().getUpdateService();
                    if (svc != null) {
                        player.closeInventory();
                        new com.usk.clans.update.ClanUpdatesGUI(
                                plugin.getClanManager(), svc).open(player, 0);
                    }
                    break;
                }
            }
        }

        // Members
        if (title.startsWith("Clan Membros:")) {
            String[] parts = title.split(":");
            int page = Integer.parseInt(parts[parts.length - 1].trim());

            if (itemName.equals("Voltar") || itemName.equals("Back")) { openMainGUI(player); return; }
            if (itemName.contains("Anterior") || itemName.contains("Previous")) { openMembersGUI(player, clan, page - 1); return; }
            if (itemName.contains("Próximo") || itemName.contains("Next")) { openMembersGUI(player, clan, page + 1); return; }

            if (clicked.getType() == Material.PLAYER_HEAD) {
                SkullMeta skull = (SkullMeta) clicked.getItemMeta();
                if (skull != null && skull.getOwningPlayer() != null) {
                    UUID targetUuid = skull.getOwningPlayer().getUniqueId();
                    if (event.isShiftClick()) {
                        if (cp.getRole().isAtLeast(Role.CO_LEADER) && !targetUuid.equals(player.getUniqueId())) {
                            ClanPlayer target = plugin.getClanManager().getPlayer(targetUuid);
                            if (target != null && target.getRole().getWeight() < cp.getRole().getWeight()) {
                                plugin.getClanManager().kickMember(clan, targetUuid, player);
                                player.sendMessage(ChatColor.GREEN + "Membro expulso do clan.");
                            } else {
                                player.sendMessage(ChatColor.RED + "Você não pode expulsar este membro.");
                            }
                        }
                        openMembersGUI(player, clan, page);
                    } else if (event.isLeftClick()) {
                        if (cp.getRole().isAtLeast(Role.CO_LEADER) && !targetUuid.equals(player.getUniqueId())) {
                            ClanPlayer target = plugin.getClanManager().getPlayer(targetUuid);
                            if (target != null && target.getRole().getWeight() < Role.CO_LEADER.getWeight()) {
                                plugin.getClanManager().promoteMember(clan, targetUuid, player);
                                player.sendMessage(ChatColor.GREEN + "Membro promovido.");
                            }
                        }
                        openMembersGUI(player, clan, page);
                    } else if (event.isRightClick()) {
                        if (cp.getRole().isAtLeast(Role.CO_LEADER) && !targetUuid.equals(player.getUniqueId())) {
                            ClanPlayer target = plugin.getClanManager().getPlayer(targetUuid);
                            if (target != null && target.getRole().getWeight() < cp.getRole().getWeight() && target.getRole() != Role.RECRUIT) {
                                plugin.getClanManager().demoteMember(clan, targetUuid, player);
                                player.sendMessage(ChatColor.YELLOW + "Membro rebaixado.");
                            }
                        }
                        openMembersGUI(player, clan, page);
                    } else if (event.getClick() == ClickType.DROP) {
                        Player targetPlayer = Bukkit.getPlayer(targetUuid);
                        if (targetPlayer != null && targetPlayer.isOnline()) {
                            player.teleport(targetPlayer.getLocation());
                            player.sendMessage(ChatColor.GREEN + "Teleportado para " + targetPlayer.getName() + ".");
                        } else {
                            player.sendMessage(ChatColor.RED + "Jogador offline.");
                        }
                        player.closeInventory();
                    }
                }
            }
        }

        // Allies
        if (title.startsWith("Clan Aliados:")) {
            String[] parts = title.split(":");
            int page = Integer.parseInt(parts[parts.length - 1].trim());
            if (itemName.equals("Voltar") || itemName.equals("Back")) { openMainGUI(player); return; }
            if (itemName.contains("Anterior") || itemName.contains("Previous")) { openAlliesGUI(player, clan, page - 1); return; }
            if (itemName.contains("Próximo") || itemName.contains("Next")) { openAlliesGUI(player, clan, page + 1); return; }
            if (itemName.equals("Adicionar Aliado")) {
                if (cp.getRole().isAtLeast(Role.CO_LEADER)) openAllClansGUI(player, clan, 0);
                else player.sendMessage(ChatColor.RED + "Você não tem permissão.");
                return;
            }
            if (itemName.startsWith("Pedidos Pendentes")) {
                if (cp.getRole().isAtLeast(Role.CO_LEADER)) openAllyRequestsGUI(player, clan);
                else player.sendMessage(ChatColor.RED + "Você não tem permissão.");
                return;
            }
            if (clicked.getType() == Material.GREEN_BANNER && cp.getRole().isAtLeast(Role.CO_LEADER)) {
                String allyName = ChatColor.stripColor(itemName);
                Clan ally = plugin.getClanManager().getClan(allyName);
                if (ally != null) {
                    clan.removeAlly(ally.getId());
                    ally.removeAlly(clan.getId());
                    plugin.getClanManager().deleteAlliance(clan.getId(), ally.getId());
                    player.sendMessage(ChatColor.GREEN + "Aliança removida com " + ally.getName());
                    openAlliesGUI(player, clan, page);
                }
            }
        }

        // Add ally
        if (title.startsWith("Clan AddAliado:")) {
            String[] parts = title.split(":");
            int page = Integer.parseInt(parts[parts.length - 1].trim());
            if (itemName.equals("Voltar") || itemName.equals("Back")) { openAlliesGUI(player, clan, 0); return; }
            if (itemName.contains("Anterior") || itemName.contains("Previous")) { openAllClansGUI(player, clan, page - 1); return; }
            if (itemName.contains("Próximo") || itemName.contains("Next")) { openAllClansGUI(player, clan, page + 1); return; }
            if (clicked.getType() == Material.WHITE_BANNER) {
                String targetName = ChatColor.stripColor(itemName);
                Clan target = plugin.getClanManager().getClan(targetName);
                if (target != null && !clan.getAllyRequestsSent().containsKey(target.getId())) {
                    plugin.getClanManager().sendAllyRequest(clan, target);
                    player.sendMessage(ChatColor.GREEN + "Pedido de aliança enviado para " + target.getName() + "!");
                    for (UUID member : target.getMembers()) {
                        Player m = Bukkit.getPlayer(member);
                        if (m != null) {
                            ClanPlayer mCp = plugin.getClanManager().getPlayer(m.getUniqueId());
                            if (mCp != null && mCp.getRole().isAtLeast(Role.CO_LEADER)) {
                                m.sendMessage(ChatColor.GREEN + "O clan '" + clan.getName() + "' pediu aliança!");
                            }
                        }
                    }
                    openAllClansGUI(player, clan, page);
                }
            }
        }

        // Pending ally requests
        if (title.startsWith("Clan PedidosAlly:")) {
            if (itemName.equals("Voltar") || itemName.equals("Back")) { openAlliesGUI(player, clan, 0); return; }
            if (clicked.getType() == Material.BLUE_BANNER) {
                String requesterName = ChatColor.stripColor(itemName);
                Clan requester = plugin.getClanManager().getClan(requesterName);
                if (requester != null && plugin.getClanManager().hasPendingAllyRequest(clan, requester)) {
                    if (event.isLeftClick()) {
                        plugin.getClanManager().acceptAllyRequest(clan, requester);
                        player.sendMessage(ChatColor.GREEN + "Aliança aceita com " + requester.getName() + "!");
                        for (UUID member : requester.getMembers()) {
                            Player m = Bukkit.getPlayer(member);
                            if (m != null) m.sendMessage(ChatColor.GREEN + "O clan '" + clan.getName() + "' aceitou a aliança!");
                        }
                    } else {
                        plugin.getClanManager().declineAllyRequest(clan, requester);
                        player.sendMessage(ChatColor.YELLOW + "Pedido de aliança de " + requester.getName() + " recusado.");
                    }
                    openAllyRequestsGUI(player, clan);
                }
            }
        }

        // Rivals
        if (title.startsWith("Clan Rivais:")) {
            String[] parts = title.split(":");
            int page = Integer.parseInt(parts[parts.length - 1].trim());
            if (itemName.equals("Voltar") || itemName.equals("Back")) { openMainGUI(player); return; }
            if (itemName.contains("Anterior") || itemName.contains("Previous")) { openRivalsGUI(player, clan, page - 1); return; }
            if (itemName.contains("Próximo") || itemName.contains("Next")) { openRivalsGUI(player, clan, page + 1); return; }
            if (clicked.getType() == Material.RED_BANNER && cp.getRole().isAtLeast(Role.CO_LEADER)) {
                String rivalName = ChatColor.stripColor(itemName);
                Clan rival = plugin.getClanManager().getClan(rivalName);
                if (rival != null) {
                    clan.removeRivalry(rival.getId());
                    rival.removeRivalry(clan.getId());
                    plugin.getClanManager().deleteRivalry(clan.getId(), rival.getId());
                    player.sendMessage(ChatColor.GREEN + "Rivalidade removida com " + rival.getName());
                    openRivalsGUI(player, clan, page);
                }
            }
        }

        // Wars
        if (title.startsWith("Clan Guerras:")) {
            if (itemName.equals("Voltar") || itemName.equals("Back")) { openMainGUI(player); return; }
            if (clicked.getType() == Material.CROSSBOW && event.isRightClick() && cp.getRole().isAtLeast(Role.CO_LEADER)) {
                String warTitle = ChatColor.stripColor(clicked.getItemMeta().getDisplayName());
                String enemyName = warTitle.replace("Guerra vs ", "").trim();
                Clan enemy = plugin.getClanManager().getClan(enemyName);
                if (enemy != null) {
                    ClanWar war = clan.getActiveWars().get(enemy.getId());
                    if (war != null) {
                        plugin.getClanManager().endWar(war, clan, enemy);
                        player.sendMessage(ChatColor.GREEN + "Guerra finalizada com " + enemy.getName());
                        openWarsGUI(player, clan, 0);
                    }
                }
            }
        }

        // Events
        if (title.startsWith("Clan Eventos:")) {
            String[] parts = title.split(":");
            int page = Integer.parseInt(parts[parts.length - 1].trim());
            if (itemName.equals("Voltar") || itemName.equals("Back")) { openMainGUI(player); return; }
            if (itemName.contains("Anterior") || itemName.contains("Previous")) { openEventsGUI(player, clan, page - 1); return; }
            if (itemName.contains("Próximo") || itemName.contains("Next")) { openEventsGUI(player, clan, page + 1); return; }
            if (itemName.equals("Criar Evento")) {
                if (cp.getRole().isAtLeast(Role.CO_LEADER)) openCreateEventGUI(player, clan);
                else player.sendMessage(ChatColor.RED + "Apenas Co-Líder+ pode criar eventos.");
                return;
            }
            if (clicked.getType() == Material.WRITABLE_BOOK || clicked.getType() == Material.ENCHANTED_BOOK || clicked.getType() == Material.BOOK) {
                String eventName = ChatColor.stripColor(itemName);
                List<ClanEvent> clanEvents = plugin.getEventManager().getEventsByClan(clan.getId());
                ClanEvent targetEvent = null;
                for (ClanEvent e : clanEvents) { if (e.getName().equals(eventName)) { targetEvent = e; break; } }
                if (targetEvent != null) {
                    if (event.isLeftClick()) {
                        openEventDetailGUI(player, clan, targetEvent);
                    } else {
                        if (targetEvent.getState() == ClanEvent.EventState.CREATED && cp.getRole().isAtLeast(Role.CO_LEADER)) {
                            plugin.getEventManager().deleteEvent(targetEvent);
                            player.sendMessage(ChatColor.GREEN + "Evento '" + targetEvent.getName() + "' deletado.");
                            openEventsGUI(player, clan, 0);
                        } else if (targetEvent.getState() == ClanEvent.EventState.ACTIVE && cp.getRole().isAtLeast(Role.CO_LEADER)) {
                            plugin.getEventManager().endEvent(targetEvent);
                            player.sendMessage(ChatColor.GREEN + "Evento encerrado.");
                            openEventsGUI(player, clan, 0);
                        }
                    }
                }
            }
        }

        if (title.startsWith("Clan CriarEvento:")) {
            if (itemName.equals("Voltar") || itemName.equals("Back")) { openEventsGUI(player, clan, 0); return; }
            EventType selectedType = null;
            if (itemName.equals("Torneio PvP")) selectedType = EventType.PVP_TOURNAMENT;
            else if (itemName.equals("Parkour")) selectedType = EventType.PARKOUR;
            else if (itemName.equals("Corrida")) selectedType = EventType.RACE;
            if (selectedType != null) {
                String eventName = selectedType.getDisplayName() + " #" + (plugin.getEventManager().getEventsByClan(clan.getId()).size() + 1);
                ClanEvent clanEvent = plugin.getEventManager().createEvent(clan, selectedType, eventName);
                player.sendMessage(ChatColor.GREEN + "Evento '" + eventName + "' criado!");
                Bukkit.broadcastMessage(ChatColor.AQUA + "[Evento] " + ChatColor.GOLD + clan.getName() +
                        ChatColor.AQUA + " criou: " + ChatColor.YELLOW + eventName);
                Bukkit.broadcastMessage(ChatColor.GRAY + "Use /clan event join " + clan.getName() + " para participar!");
                openEventDetailGUI(player, clan, clanEvent);
            }
        }

        if (title.startsWith("Clan EventoDetalhe:")) {
            String eventId = title.substring("Clan EventoDetalhe: ".length());
            ClanEvent clanEvent = plugin.getEventManager().getEvent(eventId);
            if (clanEvent == null) { openEventsGUI(player, clan, 0); return; }
            if (itemName.equals("Voltar") || itemName.equals("Back")) { openEventsGUI(player, clan, 0); return; }
            if (itemName.equals("Entrar no Evento")) {
                if (plugin.getEventManager().joinEvent(clanEvent, player.getUniqueId())) openEventDetailGUI(player, clan, clanEvent);
                else player.sendMessage(ChatColor.RED + "Não foi possível entrar no evento.");
                return;
            }
            if (itemName.equals("Iniciar Evento")) {
                if (cp.getRole().isAtLeast(Role.CO_LEADER)) {
                    if (plugin.getEventManager().startEvent(clanEvent)) {
                        Bukkit.broadcastMessage(ChatColor.GREEN + "[Evento] " + ChatColor.GOLD + clanEvent.getName() +
                                ChatColor.GREEN + " começou!");
                        openEventDetailGUI(player, clan, clanEvent);
                    } else player.sendMessage(ChatColor.RED + "Precisa de pelo menos 1 participante.");
                }
                return;
            }
            if (itemName.equals("Encerrar Evento")) {
                if (cp.getRole().isAtLeast(Role.CO_LEADER)) {
                    plugin.getEventManager().endEvent(clanEvent);
                    Bukkit.broadcastMessage(ChatColor.GREEN + "[Evento] " + ChatColor.GOLD + clanEvent.getName() + ChatColor.GREEN + " terminou!");
                    openEventDetailGUI(player, clan, clanEvent);
                }
                return;
            }
        }

        // Ranking
        if (title.startsWith("Clan Ranking:")) {
            String[] parts = title.split(":");
            int page = Integer.parseInt(parts[parts.length - 1].trim());
            if (itemName.equals("Voltar") || itemName.equals("Back")) { openMainGUI(player); return; }
            if (itemName.contains("Anterior") || itemName.contains("Previous")) { openRankingGUI(player, page - 1); return; }
            if (itemName.contains("Próximo") || itemName.contains("Next")) { openRankingGUI(player, page + 1); return; }
            if (itemName.equals("Por Membros") || itemName.equals("By Members")) { openRankingByMembersGUI(player, 0); return; }
            if (clicked.hasItemMeta() && clicked.getItemMeta().hasLore() &&
                    clicked.getItemMeta().getLore().stream().anyMatch(s -> s.contains("Clique para mais detalhes"))) {
                String clanName = ChatColor.stripColor(itemName.replaceAll("#\\d+ ", "").trim());
                Clan targetClan = plugin.getClanManager().getClan(clanName);
                if (targetClan != null) {
                    openClanPreview(player, targetClan);
                }
            }
        }

        // Config
        if (title.startsWith("Clan Config:")) {
            if (itemName.equals("Voltar") || itemName.equals("Back")) {
                openMainGUI(player);
            } else if (itemName.equals("Mudar Descrição")) {
                if (cp.getRole().isAtLeast(Role.CO_LEADER)) {
                    player.closeInventory();
                    Bukkit.getScheduler().runTask(plugin, () ->
                        openTextAnvil(player, clan, clan.getDescription(), TextField.DESCRIPTION, title));
                } else {
                    player.sendMessage(ChatColor.RED + "Apenas Co-Líder+ pode alterar a descrição.");
                }
            } else if (itemName.equals("Mudar Tag")) {
                if (cp.getRole().isAtLeast(Role.CO_LEADER)) {
                    player.closeInventory();
                    Bukkit.getScheduler().runTask(plugin, () ->
                        openTextAnvil(player, clan, clan.getTag(), TextField.TAG, title));
                } else {
                    player.sendMessage(ChatColor.RED + "Apenas Co-Líder+ pode alterar a tag.");
                }
            } else if (itemName.equals("Mudar Nome")) {
                if (cp.getRole().isAtLeast(Role.CO_LEADER)) {
                    player.closeInventory();
                    Bukkit.getScheduler().runTask(plugin, () ->
                        openTextAnvil(player, clan, clan.getName(), TextField.NAME, title));
                } else {
                    player.sendMessage(ChatColor.RED + "Apenas Co-Líder+ pode alterar o nome.");
                }
            } else if (itemName.equals("Friendly Fire")) {
                if (cp.getRole().isAtLeast(Role.CO_LEADER)) {
                    clan.setFriendlyFire(!clan.isFriendlyFire());
                    plugin.getClanManager().saveClan(clan);
                    openSettingsGUI(player, clan);
                } else {
                    player.sendMessage(ChatColor.RED + "Você precisa ser Co-Líder para alterar isso.");
                }
            } else if (itemName.equals("Feed de Atualizações")) {
                boolean current = plugin.getConfig().getBoolean("updates.show-on-login", true);
                plugin.getConfig().set("updates.show-on-login", !current);
                plugin.saveConfig();
                openSettingsGUI(player, clan);
                player.sendMessage(ChatColor.GREEN + "Feed de atualizações " + (!current ? "ativado" : "desativado") + ".");
            } else if (itemName.equals("Depositar")) {
                player.closeInventory();
                openTextAnvil(player, clan, "0", TextField.BANK_DEPOSIT, title);
            } else if (itemName.equals("Sacar")) {
                if (cp.getRole().isAtLeast(Role.CO_LEADER)) {
                    player.closeInventory();
                    openTextAnvil(player, clan, "0", TextField.BANK_WITHDRAW, title);
                } else {
                    player.sendMessage(ChatColor.RED + "Apenas Co-Líder+ pode sacar do banco.");
                }
            }
        }

        // Clan preview (read-only view of another clan from ranking)
        if (title.startsWith("Clan Preview:")) {
            String previewClanName = title.substring("Clan Preview: ".length());
            Clan previewClan = plugin.getClanManager().getClan(previewClanName);
            if (previewClan == null) { player.closeInventory(); return; }
            if (itemName.equals("Voltar") || itemName.equals("Back")) { openRankingGUI(player, 0); }
        }
    }


    private void openRankingByMembersGUI(Player player, int page) {
        Inventory inv = Bukkit.createInventory(null, 54, "Clan Ranking Membros:" + page);

        List<Clan> topClans = plugin.getClanManager().getTopClansByMembers(36);
        int perPage = 28;
        int totalPages = (int) Math.ceil((double) topClans.size() / perPage);
        int start = page * perPage;
        int end = Math.min(start + perPage, topClans.size());

        inv.setItem(0, createItem(Material.PLAYER_HEAD,
                ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "TOP CLANS POR MEMBROS"));

        for (int i = start; i < end; i++) {
            int rank = i + 1;
            Clan clan = topClans.get(i);
            Material icon = rank == 1 ? Material.GOLD_BLOCK : rank == 2 ? Material.IRON_BLOCK :
                    rank == 3 ? Material.COPPER_BLOCK : Material.WHITE_WOOL;

            inv.setItem(10 + (i - start), createItem(icon,
                    ChatColor.GOLD + "#" + rank + " " + ChatColor.WHITE + clan.getName(),
                    ChatColor.GRAY + "Tag: " + UskClans.formatTag(clan.getTag()),
                    ChatColor.GRAY + "Membros: " + ChatColor.GREEN + clan.getMembers().size(),
                    ChatColor.GRAY + "Poder: " + ChatColor.RED + clan.getPower()));
        }

        inv.setItem(49, createItem(Material.BARRIER, ChatColor.RED + "Voltar"));
        inv.setItem(47, createItem(Material.DIAMOND_SWORD,
                ChatColor.GREEN + "Por Poder", ChatColor.GRAY + "Mudar ranking"));

        if (page > 0) inv.setItem(48, createItem(Material.ARROW, ChatColor.WHITE + "Anterior"));
        if (page < totalPages - 1) inv.setItem(50, createItem(Material.ARROW, ChatColor.WHITE + "Próximo"));

        for (int i = 0; i < 9; i++) inv.setItem(i, createItem(Material.GRAY_STAINED_GLASS_PANE, " "));
        for (int i = 45; i < 54; i++) inv.setItem(i, createItem(Material.GRAY_STAINED_GLASS_PANE, " "));

        fixArrows(inv);
        player.openInventory(inv);
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        Player player = (Player) event.getPlayer();
        String title = event.getView().getTitle();

        if (title.startsWith("Clan Vault:")) {
            String clanId = clanVaultInventories.remove(player.getUniqueId());
            Map<Integer, String> snapshot = vaultSnapshots.remove(player.getUniqueId());
            if (clanId == null) return;
            Set<UUID> viewers = vaultViewers.get(clanId);
            if (viewers != null) {
                viewers.remove(player.getUniqueId());
                if (viewers.isEmpty()) vaultViewers.remove(clanId);
            }
            Inventory inv = event.getInventory();
            for (int i = 0; i < inv.getSize(); i++) {
                ItemStack item = inv.getItem(i);
                String current = (item != null && item.getType() != Material.AIR)
                    ? Base64.getEncoder().encodeToString(item.serializeAsBytes()) : null;
                String previous = snapshot != null ? snapshot.get(i) : null;
                if (!Objects.equals(current, previous)) {
                    if (current != null) {
                        plugin.getClanManager().saveVaultItem(clanId, i, current);
                    } else {
                        plugin.getClanManager().deleteVaultItem(clanId, i);
                    }
                }
            }
            return;
        }

    }

    private void openClanPreview(Player player, Clan target) {
        Inventory inv = Bukkit.createInventory(null, 27, "Clan Preview: " + target.getName());

        inv.setItem(4, createItem(Material.PURPLE_BANNER,
                ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + target.getName(),
                ChatColor.DARK_PURPLE + "Tag: " + UskClans.formatTag(target.getTag())));

        inv.setItem(11, createItem(Material.EXPERIENCE_BOTTLE,
                ChatColor.AQUA + "Nível: " + target.getLevel(),
                ChatColor.GRAY + "EXP: " + target.getExp() + "/" + target.getExpForNextLevel()));

        inv.setItem(13, createItem(Material.DIAMOND_SWORD,
                ChatColor.RED + "Poder: " + target.getPower(),
                ChatColor.GRAY + "Baseado em membros, nível e PvP"));

        int totalM = target.getMembers().size();
        int totalKills = target.getMembers().stream()
                .mapToInt(u -> { ClanPlayer p = plugin.getClanManager().getPlayer(u); return p != null ? p.getKills() : 0; }).sum();
        inv.setItem(15, createItem(Material.PLAYER_HEAD,
                ChatColor.GREEN + "Membros: " + totalM,
                ChatColor.GRAY + "Total de Kills: " + totalKills));

        inv.setItem(22, createItem(Material.BARRIER, ChatColor.RED + "Voltar"));

        fillBorders(inv, 0, 8, Material.GRAY_STAINED_GLASS_PANE, " ");
        fillBorders(inv, 18, 26, Material.GRAY_STAINED_GLASS_PANE, " ");

        player.openInventory(inv);
    }
}
