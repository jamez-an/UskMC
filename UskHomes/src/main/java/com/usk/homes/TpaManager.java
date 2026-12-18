package com.usk.homes;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

/** Pedidos de teleporte entre jogadores: /tpa, /tpahere, /tpaccept, /tpdeny, /tpcancel e /tpatoggle. */
public class TpaManager {

    private static final String COOLDOWN = "tpa";

    /** Um pedido. {@code aqui}: false = quem pediu vai até o alvo; true = o alvo vem até quem pediu. */
    private record Pedido(UUID de, UUID para, boolean aqui, BukkitTask expira) {}

    private final UskHomes plugin;
    /** Um pedido ativo por remetente; novo pedido substitui o anterior. */
    private final Map<UUID, Pedido> pedidos = new LinkedHashMap<>();
    private final Set<UUID> naoAceitam = new HashSet<>();

    public TpaManager(UskHomes plugin) {
        this.plugin = plugin;
    }

    // ---------- bloqueio de pedidos (/tpatoggle), guardado no banco ----------

    public void carregar() {
        Connection conn = plugin.getDatabaseManager().getConnection();
        if (conn == null) return;
        try (PreparedStatement ps = conn.prepareStatement("SELECT uuid FROM tpa_off");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) naoAceitam.add(UUID.fromString(rs.getString(1)));
        } catch (SQLException e) {
            plugin.getLogger().severe("Falha ao carregar o /tpatoggle: " + e.getMessage());
        }
    }

    public void alternar(Player p) {
        UUID id = p.getUniqueId();
        boolean agoraBloqueia = naoAceitam.add(id);
        if (!agoraBloqueia) naoAceitam.remove(id);
        plugin.getDatabaseManager().executar(conn -> {
            String sql = agoraBloqueia
                    ? "INSERT OR IGNORE INTO tpa_off (uuid) VALUES (?)"
                    : "DELETE FROM tpa_off WHERE uuid=?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, id.toString());
                ps.executeUpdate();
            }
        });
        p.sendMessage(agoraBloqueia
                ? ChatColor.YELLOW + "Você não recebe mais pedidos de teleporte. Use /tpatoggle de novo para voltar a receber."
                : ChatColor.GREEN + "Você voltou a receber pedidos de teleporte.");
    }

    // ---------- enviar ----------

    public void enviar(Player de, Player para, boolean aqui) {
        if (de.getUniqueId().equals(para.getUniqueId())) {
            de.sendMessage(ChatColor.RED + "Você não pode enviar um pedido para si mesmo.");
            return;
        }
        if (naoAceitam.contains(para.getUniqueId()) && !de.hasPermission("uskhomes.tpa.ignorar-bloqueio")) {
            de.sendMessage(ChatColor.RED + para.getName() + " não está aceitando pedidos de teleporte.");
            return;
        }
        if (mundoBloqueado(de) || mundoBloqueado(para)) {
            de.sendMessage(ChatColor.RED + "Não dá para usar o /tpa daqui ou até onde " + para.getName()
                    + " está. Vá para a sobrevivência primeiro.");
            return;
        }
        if (plugin.getTeleportManager().getCombate().emCombate(de)
                && plugin.getConfig().getBoolean("teleporte.bloquear-em-combate", true)
                && !de.hasPermission("uskhomes.bypass.combate")) {
            de.sendMessage(ChatColor.RED + "Você está em combate! Espere o combate acabar.");
            return;
        }
        int falta = de.hasPermission("uskhomes.bypass.cooldown") ? 0 : plugin.getCooldowns().faltam(de.getUniqueId(), COOLDOWN);
        if (falta > 0) {
            de.sendMessage(ChatColor.RED + "Espere " + falta + "s antes de enviar outro pedido.");
            return;
        }
        Pedido antigo = pedidos.get(de.getUniqueId());
        if (antigo != null && antigo.para().equals(para.getUniqueId()) && antigo.aqui() == aqui) {
            de.sendMessage(ChatColor.RED + "Você já enviou esse pedido para " + para.getName() + ". Espere ele responder.");
            return;
        }
        if (antigo != null) remover(antigo);

        int segundos = Math.max(5, plugin.getConfig().getInt("tpa.expira-segundos", 60));
        UUID idDe = de.getUniqueId();
        BukkitTask tarefa = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Pedido p = pedidos.get(idDe);
            if (p == null || !p.para().equals(para.getUniqueId())) return;
            pedidos.remove(idDe);
            Player rem = Bukkit.getPlayer(idDe);
            if (rem != null) rem.sendMessage(ChatColor.RED + "Seu pedido de teleporte para " + para.getName() + " expirou.");
        }, segundos * 20L);
        pedidos.put(idDe, new Pedido(idDe, para.getUniqueId(), aqui, tarefa));
        plugin.getCooldowns().iniciar(idDe, COOLDOWN, plugin.getConfig().getInt("tpa.cooldown-segundos", 10));

        de.sendMessage(ChatColor.GREEN + "Pedido enviado para " + ChatColor.YELLOW + para.getName() + ChatColor.GREEN
                + ". Ele expira em " + segundos + "s. Cancele com /tpcancel.");

        String acao = aqui ? " quer que você vá até ele(a)." : " quer ir até você.";
        para.sendMessage(Component.text(de.getName(), NamedTextColor.YELLOW)
                .append(Component.text(acao, NamedTextColor.GREEN)));
        para.sendMessage(
                Component.text("[ACEITAR]", NamedTextColor.GREEN, TextDecoration.BOLD)
                        .clickEvent(ClickEvent.runCommand("/tpaccept " + de.getName()))
                        .hoverEvent(HoverEvent.showText(Component.text("Clique para aceitar")))
                        .append(Component.text("  "))
                        .append(Component.text("[NEGAR]", NamedTextColor.RED, TextDecoration.BOLD)
                                .clickEvent(ClickEvent.runCommand("/tpdeny " + de.getName()))
                                .hoverEvent(HoverEvent.showText(Component.text("Clique para negar"))))
                        .append(Component.text("  ou use /tpaccept e /tpdeny", NamedTextColor.GRAY)));
    }

    // ---------- responder ----------

    private List<Pedido> recebidos(UUID alvo) {
        List<Pedido> l = new ArrayList<>();
        for (Pedido p : pedidos.values()) if (p.para().equals(alvo)) l.add(p);
        return l;
    }

    /** Nomes de quem pediu para o jogador (para o tab). */
    public List<String> remetentes(Player alvo) {
        List<String> nomes = new ArrayList<>();
        for (Pedido p : recebidos(alvo.getUniqueId())) {
            Player r = Bukkit.getPlayer(p.de());
            if (r != null) nomes.add(r.getName());
        }
        return nomes;
    }

    private Pedido escolher(Player alvo, String nome) {
        List<Pedido> lista = recebidos(alvo.getUniqueId());
        if (lista.isEmpty()) {
            alvo.sendMessage(ChatColor.RED + "Você não tem pedidos de teleporte.");
            return null;
        }
        if (nome == null) return lista.get(lista.size() - 1); // o mais recente
        for (Pedido p : lista) {
            Player r = Bukkit.getPlayer(p.de());
            if (r != null && r.getName().equalsIgnoreCase(nome)) return p;
        }
        alvo.sendMessage(ChatColor.RED + "Nenhum pedido de " + nome + ".");
        return null;
    }

    public void aceitar(Player alvo, String nome) {
        Pedido p = escolher(alvo, nome);
        if (p == null) return;
        Player remetente = Bukkit.getPlayer(p.de());
        remover(p);
        if (remetente == null) {
            alvo.sendMessage(ChatColor.RED + "Quem pediu saiu do servidor.");
            return;
        }
        if (mundoBloqueado(remetente) || mundoBloqueado(alvo)) {
            alvo.sendMessage(ChatColor.RED + "Não dá para teleportar daqui ou até aí. Vão para a sobrevivência.");
            remetente.sendMessage(ChatColor.RED + "O pedido não pôde ser feito: um de vocês está num mundo sem /tpa.");
            return;
        }
        Player quemVai = p.aqui() ? alvo : remetente;
        Player destino = p.aqui() ? remetente : alvo;

        alvo.sendMessage(ChatColor.GREEN + "Pedido de " + ChatColor.YELLOW + remetente.getName() + ChatColor.GREEN + " aceito.");
        remetente.sendMessage(ChatColor.YELLOW + alvo.getName() + ChatColor.GREEN + " aceitou seu pedido.");

        UUID idDestino = destino.getUniqueId();
        int espera = plugin.getConfig().getInt("tpa.espera-segundos", plugin.getConfig().getInt("teleport-delay", 5));
        plugin.getTeleportManager().iniciar(quemVai, () -> {
            Player d = Bukkit.getPlayer(idDestino);
            if (d == null) {
                quemVai.sendMessage(ChatColor.RED + "O jogador de destino saiu do servidor.");
                return null;
            }
            Location l = d.getLocation();
            return mundoBloqueado(d) ? null : l;
        }, espera, chegou -> { });
    }

    public void negar(Player alvo, String nome) {
        Pedido p = escolher(alvo, nome);
        if (p == null) return;
        remover(p);
        Player r = Bukkit.getPlayer(p.de());
        alvo.sendMessage(ChatColor.GREEN + "Pedido negado.");
        if (r != null) r.sendMessage(ChatColor.RED + alvo.getName() + " negou seu pedido de teleporte.");
    }

    public void cancelar(Player de) {
        Pedido p = pedidos.get(de.getUniqueId());
        if (p == null) {
            de.sendMessage(ChatColor.RED + "Você não tem pedido pendente.");
            return;
        }
        remover(p);
        Player alvo = Bukkit.getPlayer(p.para());
        de.sendMessage(ChatColor.GREEN + "Pedido cancelado.");
        if (alvo != null) alvo.sendMessage(ChatColor.YELLOW + de.getName() + " cancelou o pedido de teleporte.");
    }

    // ---------- limpeza ----------

    private void remover(Pedido p) {
        p.expira().cancel();
        pedidos.remove(p.de(), p);
    }

    public void jogadorSaiu(Player p) {
        UUID id = p.getUniqueId();
        for (Pedido x : new ArrayList<>(pedidos.values())) {
            if (x.de().equals(id) || x.para().equals(id)) {
                remover(x);
                UUID outro = x.de().equals(id) ? x.para() : x.de();
                Player o = Bukkit.getPlayer(outro);
                if (o != null) o.sendMessage(ChatColor.YELLOW + p.getName() + " saiu do servidor; o pedido de teleporte foi cancelado.");
            }
        }
    }

    public void desligar() {
        for (Pedido x : new ArrayList<>(pedidos.values())) remover(x);
    }

    private boolean mundoBloqueado(Player p) {
        return plugin.getConfig().getStringList("tpa.mundos-bloqueados").stream()
                .anyMatch(m -> m.equalsIgnoreCase(p.getWorld().getName()));
    }
}
