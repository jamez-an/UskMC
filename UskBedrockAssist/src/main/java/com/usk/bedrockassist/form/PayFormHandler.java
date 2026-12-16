package com.usk.bedrockassist.form;

import com.usk.bedrockassist.UskBedrockAssist;
import org.bukkit.entity.Player;
import org.geysermc.cumulus.form.CustomForm;
import org.geysermc.cumulus.response.CustomFormResponse;
import org.geysermc.floodgate.api.FloodgateApi;
import org.geysermc.floodgate.api.player.FloodgatePlayer;

import java.util.logging.Logger;

public class PayFormHandler {

    private final UskBedrockAssist plugin;
    private final Logger logger;

    public PayFormHandler(UskBedrockAssist plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
    }

    public void openPayForm(Player player) {
        logger.info("[PayForm] Opening pay form for " + player.getName());

        FloodgateApi floodgateApi = FloodgateApi.getInstance();
        FloodgatePlayer floodgatePlayer = floodgateApi.getPlayer(player.getUniqueId());
        if (floodgatePlayer == null) {
            logger.warning("[PayForm] Could not get FloodgatePlayer for " + player.getName());
            player.sendMessage("§cErro ao abrir formulário de pagamento.");
            return;
        }

        CustomForm form = CustomForm.builder()
            .title("§e§lPagar Jogador")
            .input("Nome do jogador", "Digite o nickname...")
            .input("Valor", "Digite o valor...", "0")
            .validResultHandler((f, response) -> handlePayResult(player, response))
            .closedResultHandler(response -> {
                logger.info("[PayForm] " + player.getName() + " fechou o formulário sem pagar.");
            })
            .build();

        floodgatePlayer.sendForm(form);
        logger.info("[PayForm] Form sent to " + player.getName());
    }

    private void handlePayResult(Player player, CustomFormResponse response) {
        String target = response.asInput(0);
        String amountStr = response.asInput(1);

        logger.info("[PayForm] " + player.getName() + " submitted: target=" + target + ", amount=" + amountStr);

        if (target == null || target.trim().isEmpty()) {
            player.sendMessage("§cNome do jogador inválido.");
            logger.info("[PayForm] Invalid target name from " + player.getName());
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountStr.trim());
        } catch (NumberFormatException e) {
            player.sendMessage("§cValor inválido. Digite um número.");
            logger.info("[PayForm] Invalid amount from " + player.getName() + ": " + amountStr);
            return;
        }

        if (amount <= 0) {
            player.sendMessage("§cO valor deve ser positivo.");
            logger.info("[PayForm] Non-positive amount from " + player.getName() + ": " + amount);
            return;
        }

        String finalTarget = target.trim();
        String finalAmount = String.format("%.2f", amount);

        logger.info("[PayForm] Executing /pay " + finalTarget + " " + finalAmount + " for " + player.getName());
        player.performCommand("pay " + finalTarget + " " + finalAmount);
        player.sendMessage("§aPagamento de §e$" + finalAmount + "§a enviado para §e" + finalTarget + "§a.");
    }
}
