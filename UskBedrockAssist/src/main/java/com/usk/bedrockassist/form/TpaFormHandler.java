package com.usk.bedrockassist.form;

import com.usk.bedrockassist.UskBedrockAssist;
import org.bukkit.entity.Player;
import org.geysermc.cumulus.form.CustomForm;
import org.geysermc.cumulus.form.SimpleForm;
import org.geysermc.cumulus.response.CustomFormResponse;
import org.geysermc.floodgate.api.FloodgateApi;
import org.geysermc.floodgate.api.player.FloodgatePlayer;

public class TpaFormHandler {

    private final UskBedrockAssist plugin;

    public TpaFormHandler(UskBedrockAssist plugin) {
        this.plugin = plugin;
    }

    public void openTeleportMenu(Player player) {
        FloodgatePlayer fp = FloodgateApi.getInstance().getPlayer(player.getUniqueId());
        if (fp == null) return;

        SimpleForm form = SimpleForm.builder()
            .title("§b§lTeleportes")
            .content("")
            .button("§a§lTeleportar\n§7Teleporte-se a um jogador")
            .button("§b§lChamar\n§7Chame um jogador até você")
            .button("§e§lAceitar Teleporte\n§7Aceite um pedido pendente")
            .button("§5§lVoltar\n§7Volte à última localização")
            .button("§c§lVoltar ao Menu")
            .validResultHandler((f, response) -> {
                switch (response.clickedButtonId()) {
                    case 0 -> openTpaForm(player);
                    case 1 -> openTpaHereForm(player);
                    case 2 -> doTpAccept(player);
                    case 3 -> doBack(player);
                    case 4 -> plugin.getFormManager().openForm(player, "main");
                }
            })
            .build();

        fp.sendForm(form);
    }

    public void openTpaForm(Player player) {
        FloodgatePlayer fp = FloodgateApi.getInstance().getPlayer(player.getUniqueId());
        if (fp == null) return;

        CustomForm form = CustomForm.builder()
            .title("§a§lTeleportar")
            .input("Nome do jogador", "Digite o nickname...")
            .validResultHandler((f, response) -> handleTpa(player, response))
            .closedResultHandler(response -> {})
            .build();

        fp.sendForm(form);
    }

    public void openTpaHereForm(Player player) {
        FloodgatePlayer fp = FloodgateApi.getInstance().getPlayer(player.getUniqueId());
        if (fp == null) return;

        CustomForm form = CustomForm.builder()
            .title("§b§lChamar Jogador")
            .input("Nome do jogador", "Digite o nickname...")
            .validResultHandler((f, response) -> handleTpaHere(player, response))
            .closedResultHandler(response -> {})
            .build();

        fp.sendForm(form);
    }

    public void doTpAccept(Player player) {
        plugin.getLogger().info("[TpaForm] Executing /tpaccept for " + player.getName());
        player.performCommand("tpaccept");
        player.sendMessage("§aPedido de teleporte aceito!");
    }

    public void doBack(Player player) {
        plugin.getLogger().info("[TpaForm] Executing /back for " + player.getName());
        player.performCommand("back");
        player.sendMessage("§aVoltando à última localização...");
    }

    private void handleTpa(Player player, CustomFormResponse response) {
        String target = response.asInput(0);
        if (target == null || target.trim().isEmpty()) {
            player.sendMessage("§cNome do jogador inválido.");
            return;
        }
        plugin.getLogger().info("[TpaForm] Executing /tpa " + target.trim() + " for " + player.getName());
        player.performCommand("tpa " + target.trim());
        player.sendMessage("§aPedido de teleporte enviado para §e" + target.trim() + "§a.");
    }

    private void handleTpaHere(Player player, CustomFormResponse response) {
        String target = response.asInput(0);
        if (target == null || target.trim().isEmpty()) {
            player.sendMessage("§cNome do jogador inválido.");
            return;
        }
        plugin.getLogger().info("[TpaForm] Executing /tpahere " + target.trim() + " for " + player.getName());
        player.performCommand("tpahere " + target.trim());
        player.sendMessage("§aPedido de chamada enviado para §e" + target.trim() + "§a.");
    }
}
