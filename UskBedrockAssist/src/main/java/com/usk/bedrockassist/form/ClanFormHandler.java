package com.usk.bedrockassist.form;

import com.usk.bedrockassist.UskBedrockAssist;
import com.usk.clans.Clan;
import com.usk.clans.ClanPlayer;
import com.usk.clans.ClanWar;
import com.usk.clans.Role;
import com.usk.clans.api.ClanService;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.geysermc.cumulus.form.CustomForm;
import org.geysermc.cumulus.form.SimpleForm;
import org.geysermc.cumulus.response.CustomFormResponse;
import org.geysermc.floodgate.api.FloodgateApi;
import org.geysermc.floodgate.api.player.FloodgatePlayer;

import java.util.*;
import java.util.logging.Logger;

public class ClanFormHandler {

    private final UskBedrockAssist plugin;
    private final Logger logger;

    public ClanFormHandler(UskBedrockAssist plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
    }

    private ClanService getClanService() {
        return Bukkit.getServicesManager().load(ClanService.class);
    }

    private boolean sendForm(Player player, org.geysermc.cumulus.form.Form form) {
        FloodgateApi floodgateApi = FloodgateApi.getInstance();
        FloodgatePlayer floodgatePlayer = floodgateApi.getPlayer(player.getUniqueId());
        if (floodgatePlayer == null) return false;
        floodgatePlayer.sendForm(form);
        return true;
    }

    public void openClanMain(Player player) {
        logger.info("[ClanForm] Opening clan main for " + player.getName());

        ClanService cs = getClanService();
        if (cs == null) {
            player.sendMessage("§cPlugin UskClans não encontrado.");
            return;
        }

        ClanPlayer cp = cs.getClanPlayer(player);
        String clanId = cp != null ? cp.getClanId() : null;

        if (clanId == null) {
            openNoClanForm(player);
        } else {
            Clan clan = cs.getClan(clanId);
            if (clan == null) {
                openNoClanForm(player);
            } else {
                openClanInfoForm(player, clan, cp);
            }
        }
    }

    private void openNoClanForm(Player player) {
        SimpleForm form = SimpleForm.builder()
            .title("§c§lClã")
            .content("§7Você não está em nenhum clã.\n\n§7Crie um ou peça para ser convidado!")
            .button("§a§lCriar Clã")
            .button("§e§lRanking de Clãs")
            .button("§c§lVoltar")
            .validResultHandler((f, response) -> {
                switch (response.clickedButtonId()) {
                    case 0 -> openCreateClanForm(player);
                    case 1 -> openRankingForm(player, 0);
                    default -> plugin.getFormManager().openForm(player, "main");
                }
            })
            .build();
        sendForm(player, form);
    }

    private void openClanInfoForm(Player player, Clan clan, ClanPlayer cp) {
        Set<UUID> members = clan.getMembers();
        int totalMembers = members.size();
        int onlineMembers = (int) members.stream()
            .filter(uuid -> Bukkit.getPlayer(uuid) != null)
            .count();

        boolean hasHomes = clan.hasClanHome(1) || clan.hasClanHome(2) || clan.hasClanHome(3);
        boolean isCoLeader = cp.getRole().isAtLeast(Role.CO_LEADER);
        boolean hasWars = clan.getActiveWars() != null && !clan.getActiveWars().isEmpty();
        boolean isOwner = cp.getRole() == Role.OWNER;

        StringBuilder content = new StringBuilder();
        content.append("§6§l").append(clan.getName()).append(" §8[").append(clan.getTag()).append("]\n");
        content.append("§7Nível: §f").append(clan.getLevel()).append(" §8| §7Poder: §f").append(clan.getPower()).append("\n");
        content.append("§7Membros: §a").append(onlineMembers).append("§7/§f").append(totalMembers).append("\n");
        content.append("§7Banco: §e$").append(String.format("%.2f", clan.getBankBalance())).append("\n");
        if (clan.hasBase()) {
            content.append("§7Base: §a✓\n");
        }

        List<Runnable> actions = new ArrayList<>();
        var builder = SimpleForm.builder()
            .title("§c§lClã")
            .content(content.toString());

        actions.add(() -> openMemberList(player, clan));
        builder.button("§a§lMembros (" + totalMembers + ")");

        if (hasHomes) {
            actions.add(() -> openClanHomesForm(player, clan));
            builder.button("§b§lHomes do Clã");
        }
        if (isCoLeader) {
            actions.add(() -> openManageClanForm(player, clan, cp));
            builder.button("§e§lGerenciar Clã");
        }
        actions.add(() -> openAlliesRivalsForm(player, clan, cp));
        builder.button("§7§lAlianças & Rivais");
        actions.add(() -> openRankingForm(player, 0));
        builder.button("§e§lRanking");
        if (hasWars) {
            actions.add(() -> openWarsForm(player, clan));
            builder.button("§c§lGuerras");
        }
        if (!isOwner) {
            actions.add(() -> sendLeaveClanConfirm(player, clan));
            builder.button("§d§lSair do Clã");
        }
        actions.add(() -> plugin.getFormManager().openForm(player, "main"));
        builder.button("§c§lVoltar");

        builder.validResultHandler((f, response) -> {
            int clicked = response.clickedButtonId();
            if (clicked >= 0 && clicked < actions.size()) {
                actions.get(clicked).run();
            }
        });

        sendForm(player, builder.build());
    }

    private void openMemberList(Player player, Clan clan) {
        ClanService cs = getClanService();
        Set<UUID> members = clan.getMembers();

        var builder = SimpleForm.builder()
            .title("§a§lMembros (" + members.size() + ")")
            .content("§7Clique para ver opções do membro:");

        List<UUID> memberList = new ArrayList<>(members);
        for (UUID uuid : memberList) {
            ClanPlayer memberCp = cs != null ? cs.getClanPlayer(uuid) : null;
            if (memberCp == null) continue;
            String name = Bukkit.getOfflinePlayer(uuid).getName();
            if (name == null) name = "§7Desconhecido";
            String role = memberCp.getDisplayRole();
            String status = Bukkit.getPlayer(uuid) != null ? "§a●" : "§7●";
            builder.button(status + " §f" + name + "\n§7" + role);
        }

        builder.button("§c§lVoltar");

        builder.validResultHandler((f, response) -> {
            int clicked = response.clickedButtonId();
            if (clicked < memberList.size()) {
                UUID targetUuid = memberList.get(clicked);
                Player target = Bukkit.getPlayer(targetUuid);
                String targetName = target != null ? target.getName() : Bukkit.getOfflinePlayer(targetUuid).getName();
                if (targetName == null) targetName = "§7Desconhecido";
                player.sendMessage("§a" + targetName + " §7- Membro do clã");
            } else {
                openClanMain(player);
            }
        });

        sendForm(player, builder.build());
    }

    private void openClanHomesForm(Player player, Clan clan) {
        var builder = SimpleForm.builder()
            .title("§b§lHomes do Clã")
            .content("§7Clique para teleportar:");

        List<Integer> slots = new ArrayList<>();
        for (int slot = 1; slot <= 3; slot++) {
            if (clan.hasClanHome(slot)) {
                slots.add(slot);
                Location loc = clan.getClanHomeLocation(slot);
                String label = "§b§lHome " + slot + "\n§7" + (int) loc.getX() + " " + (int) loc.getY() + " " + (int) loc.getZ() + " §8" + loc.getWorld().getName();
                builder.button(label);
            }
        }

        builder.button("§c§lVoltar");

        builder.validResultHandler((f, response) -> {
            int clicked = response.clickedButtonId();
            if (clicked < slots.size()) {
                int slot = slots.get(clicked);
                Location loc = clan.getClanHomeLocation(slot);
                if (loc != null && loc.getWorld() != null) {
                    logger.info("[ClanForm] Teleporting " + player.getName() + " to clan home " + slot);
                    player.teleport(loc);
                    player.sendMessage("§aTeleportado para a home §e" + slot + "§a do clã!");
                }
            } else {
                openClanMain(player);
            }
        });

        sendForm(player, builder.build());
    }

    private void openManageClanForm(Player player, Clan clan, ClanPlayer cp) {
        var builder = SimpleForm.builder()
            .title("§e§lGerenciar Clã")
            .content("§7Opções de gerenciamento:");

        builder.button("§6§lDepositar no Banco");
        builder.button("§c§lSaque do Banco");
        if (cp.getRole() == Role.OWNER) {
            builder.button("§c§lDeletar Clã");
            builder.button("§e§lTransferir Liderança");
        }
        builder.button("§c§lVoltar");

        builder.validResultHandler((f, response) -> {
            int clicked = response.clickedButtonId();
            int index = 0;
            if (clicked == index++) {
                openDepositForm(player, clan);
            } else if (clicked == index++) {
                openWithdrawForm(player, clan);
            } else if (cp.getRole() == Role.OWNER) {
                if (clicked == index++) {
                    sendDeleteClanConfirm(player, clan);
                } else if (clicked == index++) {
                    openTransferForm(player, clan);
                } else {
                    openClanMain(player);
                }
            } else {
                openClanMain(player);
            }
        });

        sendForm(player, builder.build());
    }

    private void openDepositForm(Player player, Clan clan) {
        CustomForm form = CustomForm.builder()
            .title("§6§lDepositar no Banco")
            .input("Valor", "Digite o valor...", "0")
            .validResultHandler((f, response) -> {
                String amountStr = response.asInput(0);
                try {
                    double amount = Double.parseDouble(amountStr.trim());
                    if (amount <= 0) {
                        player.sendMessage("§cValor inválido.");
                        return;
                    }
                    logger.info("[ClanForm] " + player.getName() + " depositing " + amount + " to clan " + clan.getName());
                    player.performCommand("clan deposit " + String.format("%.2f", amount));
                } catch (NumberFormatException e) {
                    player.sendMessage("§cValor inválido.");
                }
            })
            .build();
        sendForm(player, form);
    }

    private void openWithdrawForm(Player player, Clan clan) {
        if (!player.hasPermission("uskclans.withdraw")) {
            player.sendMessage("§cVocê não tem permissão para sacar do banco.");
            return;
        }
        CustomForm form = CustomForm.builder()
            .title("§c§sSaque do Banco")
            .input("Valor", "Digite o valor...", "0")
            .validResultHandler((f, response) -> {
                String amountStr = response.asInput(0);
                try {
                    double amount = Double.parseDouble(amountStr.trim());
                    if (amount <= 0) {
                        player.sendMessage("§cValor inválido.");
                        return;
                    }
                    logger.info("[ClanForm] " + player.getName() + " withdrawing " + amount + " from clan " + clan.getName());
                    player.performCommand("clan withdraw " + String.format("%.2f", amount));
                } catch (NumberFormatException e) {
                    player.sendMessage("§cValor inválido.");
                }
            })
            .build();
        sendForm(player, form);
    }

    private void openAlliesRivalsForm(Player player, Clan clan, ClanPlayer cp) {
        ClanService cs = getClanService();
        StringBuilder content = new StringBuilder();

        Set<String> allies = clan.getAllies();
        Set<String> rivalries = clan.getRivalries();

        if (allies != null && !allies.isEmpty()) {
            content.append("§a§lAlianças:\n");
            for (String allyId : allies) {
                Clan ally = cs != null ? cs.getClan(allyId) : null;
                content.append(" §a✓ §f").append(ally != null ? ally.getName() : allyId).append("\n");
            }
        } else {
            content.append("§7Sem alianças.\n");
        }

        content.append("\n");

        if (rivalries != null && !rivalries.isEmpty()) {
            content.append("§c§lRivais:\n");
            for (String rivalId : rivalries) {
                Clan rival = cs != null ? cs.getClan(rivalId) : null;
                content.append(" §c✗ §f").append(rival != null ? rival.getName() : rivalId).append("\n");
            }
        } else {
            content.append("§7Sem rivais.\n");
        }

        SimpleForm form = SimpleForm.builder()
            .title("§7§lAlianças & Rivais")
            .content(content.toString())
            .button("§c§lVoltar")
            .validResultHandler((f, response) -> openClanMain(player))
            .build();
        sendForm(player, form);
    }

    private void openWarsForm(Player player, Clan clan) {
        ClanService cs = getClanService();
        Map<String, ClanWar> wars = clan.getActiveWars();
        var builder = SimpleForm.builder()
            .title("§c§lGuerras Ativas")
            .content("§7Clã em guerra com:");

        List<ClanWar> warList = new ArrayList<>();
        for (Map.Entry<String, ClanWar> entry : wars.entrySet()) {
            ClanWar war = entry.getValue();
            String enemyId = war.getEnemyId(clan);
            Clan enemy = enemyId != null && cs != null ? cs.getClan(enemyId) : null;
            String enemyName = enemy != null ? enemy.getName() : enemyId;
            int clanScore = war.getScore(clan);
            int enemyScore = enemy != null ? war.getScore(enemy) : 0;
            builder.button("§c§l" + enemyName + "\n§7" + clanScore + " x " + enemyScore);
            warList.add(war);
        }

        builder.button("§c§lVoltar");
        builder.validResultHandler((f, response) -> openClanMain(player));
        sendForm(player, builder.build());
    }

    private void openRankingForm(Player player, int page) {
        ClanService cs = getClanService();
        if (cs == null) return;
        List<Clan> topClans = cs.getTopClans(20);

        if (topClans.isEmpty()) {
            player.sendMessage("§cNenhum clã encontrado.");
            return;
        }

        StringBuilder content = new StringBuilder("§6§lTOP CLÃS\n\n");
        for (int i = 0; i < Math.min(topClans.size(), 10); i++) {
            Clan c = topClans.get(i);
            String medal = i == 0 ? "§e#1" : i == 1 ? "§7#2" : i == 2 ? "§6#3" : "§f#" + (i + 1);
            content.append(medal).append(" §l").append(c.getName()).append(" §8[").append(c.getTag()).append("]\n");
            content.append("   §7Membros: §f").append(c.getMembers().size()).append(" §8| §7Poder: §f").append(c.getPower()).append("\n");
        }

        SimpleForm form = SimpleForm.builder()
            .title("§e§lRanking de Clãs")
            .content(content.toString())
            .button("§c§lVoltar")
            .validResultHandler((f, response) -> openClanMain(player))
            .build();
        sendForm(player, form);
    }

    private void openCreateClanForm(Player player) {
        CustomForm form = CustomForm.builder()
            .title("§a§lCriar Clã")
            .input("Nome do clã", "Digite o nome...")
            .input("Tag do clã", "3-5 caracteres...")
            .validResultHandler((f, response) -> {
                String name = response.asInput(0);
                String tag = response.asInput(1);
                if (name == null || name.trim().isEmpty() || tag == null || tag.trim().isEmpty()) {
                    player.sendMessage("§cPreencha todos os campos.");
                    return;
                }
                if (tag.trim().length() > 5) {
                    player.sendMessage("§cA tag deve ter no máximo 5 caracteres.");
                    return;
                }
                logger.info("[ClanForm] " + player.getName() + " creating clan: " + name + " [" + tag + "]");
                player.performCommand("clan create " + name.trim() + " " + tag.trim());
            })
            .build();
        sendForm(player, form);
    }

    private void sendLeaveClanConfirm(Player player, Clan clan) {
        SimpleForm form = SimpleForm.builder()
            .title("§c§lSair do Clã")
            .content("§7Tem certeza que deseja sair de §f" + clan.getName() + "§7?")
            .button("§a§lSim, sair")
            .button("§c§lCancelar")
            .validResultHandler((f, response) -> {
                if (response.clickedButtonId() == 0) {
                    logger.info("[ClanForm] " + player.getName() + " leaving clan " + clan.getName());
                    player.performCommand("clan leave");
                } else {
                    openClanMain(player);
                }
            })
            .build();
        sendForm(player, form);
    }

    private void sendDeleteClanConfirm(Player player, Clan clan) {
        SimpleForm form = SimpleForm.builder()
            .title("§c§lDeletar Clã")
            .content("§4§lATENÇÃO!\n\n§7Você está prestes a deletar §f" + clan.getName() + "§7.\n§cEssa ação é irreversível!")
            .button("§a§lSim, deletar")
            .button("§c§lCancelar")
            .validResultHandler((f, response) -> {
                if (response.clickedButtonId() == 0) {
                    logger.info("[ClanForm] " + player.getName() + " deleting clan " + clan.getName());
                    player.performCommand("clan delete");
                } else {
                    openClanMain(player);
                }
            })
            .build();
        sendForm(player, form);
    }

    private void openTransferForm(Player player, Clan clan) {
        ClanService cs = getClanService();
        Set<UUID> members = clan.getMembers();
        List<UUID> candidates = new ArrayList<>();
        var builder = SimpleForm.builder()
            .title("§e§lTransferir Liderança")
            .content("§7Selecione o novo líder:");

        for (UUID uuid : members) {
            if (!uuid.equals(player.getUniqueId())) {
                candidates.add(uuid);
                ClanPlayer memberCp = cs != null ? cs.getClanPlayer(uuid) : null;
                if (memberCp == null) continue;
                String name = Bukkit.getOfflinePlayer(uuid).getName();
                if (name == null) name = "§7Desconhecido";
                builder.button("§e§l" + name + "\n§7" + memberCp.getDisplayRole());
            }
        }

        builder.button("§c§lCancelar");

        builder.validResultHandler((f, response) -> {
            int clicked = response.clickedButtonId();
            if (clicked < candidates.size()) {
                UUID newOwner = candidates.get(clicked);
                Player target = Bukkit.getPlayer(newOwner);
                String targetName = target != null ? target.getName() : Bukkit.getOfflinePlayer(newOwner).getName();
                if (targetName == null) targetName = "§7Desconhecido";
                logger.info("[ClanForm] " + player.getName() + " transferring clan " + clan.getName() + " to " + targetName);
                player.performCommand("clan transfer " + targetName);
            }
        });

        sendForm(player, builder.build());
    }
}
