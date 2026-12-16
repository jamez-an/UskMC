package com.usk.assist.util;

import com.usk.assist.UskAssist;
import net.wesjd.anvilgui.AnvilGUI;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

import java.util.Collections;

public class PayAnvilFlow {

    private final UskAssist plugin;
    private final Player player;
    private String targetName;

    public PayAnvilFlow(UskAssist plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        openTargetAnvil();
    }

    private void openTargetAnvil() {
        new AnvilGUI.Builder()
            .onClick((slot, stateSnapshot) -> {
                if (slot != AnvilGUI.Slot.OUTPUT) {
                    return Collections.emptyList();
                }
                String input = stateSnapshot.getText().trim();
                if (input.isEmpty()) {
                    player.sendMessage(ChatColor.RED + "Nome inválido.");
                    return Collections.singletonList(AnvilGUI.ResponseAction.close());
                }
                targetName = input;
                openAmountAnvil();
                return Collections.singletonList(AnvilGUI.ResponseAction.close());
            })
            .text("Nome do jogador")
            .title("Pagar - Digite o jogador")
            .plugin(plugin)
            .open(player);
    }

    private void openAmountAnvil() {
        new AnvilGUI.Builder()
            .onClick((slot, stateSnapshot) -> {
                if (slot != AnvilGUI.Slot.OUTPUT) {
                    return Collections.emptyList();
                }
                String input = stateSnapshot.getText().trim();
                try {
                    double amount = Double.parseDouble(input);
                    if (amount <= 0) {
                        player.sendMessage(ChatColor.RED + "Valor inválido. Digite um número positivo.");
                        return Collections.singletonList(AnvilGUI.ResponseAction.close());
                    }
                    String finalTarget = targetName;
                    plugin.getServer().getScheduler().runTask(plugin, () -> {
                        player.performCommand("pay " + finalTarget + " " + amount);
                    });
                    player.sendMessage(ChatColor.GREEN + "Pagamento enviado para " + finalTarget + ".");
                } catch (NumberFormatException e) {
                    player.sendMessage(ChatColor.RED + "Valor inválido. Digite um número.");
                }
                return Collections.singletonList(AnvilGUI.ResponseAction.close());
            })
            .text("Valor")
            .title("Pagar - Digite o valor")
            .plugin(plugin)
            .open(player);
    }
}
