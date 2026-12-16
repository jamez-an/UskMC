package com.usk.bedrockassist.form;

import com.usk.bedrockassist.UskBedrockAssist;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.geysermc.cumulus.form.SimpleForm;
import org.geysermc.floodgate.api.FloodgateApi;
import org.geysermc.floodgate.api.player.FloodgatePlayer;

import java.util.ArrayList;
import java.util.List;

public class DuelFormHandler {

    private final UskBedrockAssist plugin;

    public DuelFormHandler(UskBedrockAssist plugin) {
        this.plugin = plugin;
    }

    public void openDuelMenu(Player player) {
        FloodgatePlayer fp = FloodgateApi.getInstance().getPlayer(player.getUniqueId());
        if (fp == null) return;

        List<Player> targets = new ArrayList<>();
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (!online.equals(player) && plugin.getFloodgateUtil().shouldUseForms(online) == false) {
                targets.add(online);
            }
        }

        var builder = SimpleForm.builder()
            .title("§c§lDuel")
            .content("");

        if (targets.isEmpty()) {
            builder.content("§7Nenhum jogador disponível para duelar.");
            builder.button("§c§lVoltar");
            builder.validResultHandler((f, response) ->
                plugin.getFormManager().openForm(player, "main"));
        } else {
            for (Player target : targets) {
                builder.button("§c§l" + target.getName() + "\n§7Clique para duelar");
            }
            builder.button("§c§lVoltar");

            builder.validResultHandler((f, response) -> {
                int clicked = response.clickedButtonId();
                if (clicked >= 0 && clicked < targets.size()) {
                    Player target = targets.get(clicked);
                    player.performCommand("duel " + target.getName());
                    player.sendMessage("§aPedido de duelo enviado para §e" + target.getName() + "§a.");
                } else {
                    plugin.getFormManager().openForm(player, "main");
                }
            });
        }

        fp.sendForm(builder.build());
    }
}
