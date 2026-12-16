package com.usk.bedrockassist.form;

import com.usk.bedrockassist.UskBedrockAssist;
import com.usk.homes.Home;
import com.usk.homes.api.HomeService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.geysermc.cumulus.form.CustomForm;
import org.geysermc.cumulus.form.SimpleForm;
import org.geysermc.cumulus.response.CustomFormResponse;
import org.geysermc.cumulus.response.SimpleFormResponse;
import org.geysermc.floodgate.api.FloodgateApi;
import org.geysermc.floodgate.api.player.FloodgatePlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

public class HomeFormHandler {

    private final UskBedrockAssist plugin;
    private final Logger logger;

    public HomeFormHandler(UskBedrockAssist plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
    }

    private HomeService getHomeService() {
        return Bukkit.getServicesManager().load(HomeService.class);
    }

    private boolean sendForm(Player player, org.geysermc.cumulus.form.Form form) {
        FloodgateApi floodgateApi = FloodgateApi.getInstance();
        FloodgatePlayer floodgatePlayer = floodgateApi.getPlayer(player.getUniqueId());
        if (floodgatePlayer == null) {
            logger.warning("[HomeForm] Could not get FloodgatePlayer for " + player.getName());
            return false;
        }
        floodgatePlayer.sendForm(form);
        return true;
    }

    public void openHomeList(Player player) {
        logger.info("[HomeForm] Opening home list for " + player.getName());

        HomeService hs = getHomeService();
        if (hs == null) {
            player.sendMessage("§cPlugin UskHomes não encontrado.");
            return;
        }

        Map<String, Home> homes = hs.getHomes(player.getUniqueId());

        if (homes.isEmpty()) {
            openEmptyHomesForm(player);
        } else {
            openHomesWithList(player, homes);
        }
    }

    private void openEmptyHomesForm(Player player) {
        SimpleForm form = SimpleForm.builder()
            .title("§b§lSuas Homes")
            .content("§cVocê não possui nenhuma home.\n\n§7Use o botão abaixo para criar uma!")
            .button("§a§lCriar Home")
            .button("§c§lVoltar")
            .validResultHandler((f, response) -> {
                int clicked = response.clickedButtonId();
                if (clicked == 0) {
                    openSetHomeForm(player);
                } else {
                    plugin.getFormManager().openForm(player, "main");
                }
            })
            .closedResultHandler(response -> {})
            .build();
        sendForm(player, form);
    }

    private void openHomesWithList(Player player, Map<String, Home> homes) {
        List<Home> homeList = new ArrayList<>(homes.values());
        var builder = SimpleForm.builder()
            .title("§b§lSuas Homes (" + homeList.size() + ")")
            .content("§7Clique em uma home para ver as opções:");

        for (Home home : homeList) {
            String world = home.getWorldName();
            builder.button("§a§l" + home.getName() + "\n§8" + world);
        }

        builder.button("§e§lCriar Home");
        builder.button("§c§lVoltar");

        builder.validResultHandler((f, response) -> {
            int clicked = response.clickedButtonId();
            if (clicked < homeList.size()) {
                openHomeActionForm(player, homeList.get(clicked));
            } else if (clicked == homeList.size()) {
                openSetHomeForm(player);
            } else {
                plugin.getFormManager().openForm(player, "main");
            }
        })
        .closedResultHandler(response -> {});

        sendForm(player, builder.build());
    }

    private void openHomeActionForm(Player player, Home home) {
        HomeService hs = getHomeService();
        String world = home.getWorldName();

        SimpleForm form = SimpleForm.builder()
            .title("§b§l" + home.getName())
            .content("§7Mundo: §f" + world)
            .button("§a§lTeleportar")
            .button("§c§lDeletar Home")
            .button("§c§lVoltar")
            .validResultHandler((f, response) -> {
                switch (response.clickedButtonId()) {
                    case 0 -> {
                        logger.info("[HomeForm] Teleporting " + player.getName() + " to home " + home.getName());
                        org.bukkit.Location loc = home.getLocation();
                        if (loc != null && loc.getWorld() != null) {
                            hs.teleportToLocation(player, loc, 5);
                        } else {
                            player.sendMessage("§cMundo não encontrado para esta home.");
                        }
                    }
                    case 1 -> openDeleteConfirmForm(player, home);
                    default -> openHomeList(player);
                }
            })
            .closedResultHandler(response -> openHomeList(player))
            .build();
        sendForm(player, form);
    }

    private void openDeleteConfirmForm(Player player, Home home) {
        SimpleForm form = SimpleForm.builder()
            .title("§c§lDeletar Home")
            .content("§7Tem certeza que deseja deletar a home §e" + home.getName() + "§7?")
            .button("§a§lSim, deletar")
            .button("§c§lCancelar")
            .validResultHandler((f, response) -> {
                if (response.clickedButtonId() == 0) {
                    logger.info("[HomeForm] " + player.getName() + " deleting home " + home.getName());
                    player.performCommand("delhome " + home.getName());
                    player.sendMessage("§aHome §e" + home.getName() + "§a deletada!");
                }
                openHomeList(player);
            })
            .closedResultHandler(response -> openHomeList(player))
            .build();
        sendForm(player, form);
    }

    public void openSetHomeForm(Player player) {
        logger.info("[HomeForm] Opening set-home form for " + player.getName());

        CustomForm form = CustomForm.builder()
            .title("§a§lCriar Home")
            .input("Nome da home", "Digite o nome...", "home")
            .validResultHandler((f, response) -> {
                String name = response.asInput(0);
                if (name == null || name.trim().isEmpty()) {
                    player.sendMessage("§cNome inválido.");
                    return;
                }
                String finalName = name.trim();
                logger.info("[HomeForm] " + player.getName() + " creating home: " + finalName);
                player.performCommand("sethome " + finalName);
            })
            .closedResultHandler(response -> {
                openHomeList(player);
            })
            .build();

        sendForm(player, form);
    }
}
