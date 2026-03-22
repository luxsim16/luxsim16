package de.luxsim.nexosSMPDe.feature.casino.command;

import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.feature.casino.service.CasinoService;
import de.luxsim.nexosSMPDe.message.MessageService;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public final class CasinoCommand implements CommandExecutor, TabCompleter {

    private final CasinoService casinoService;
    private final PluginSettings settings;
    private final MessageService messages;

    public CasinoCommand(CasinoService casinoService, PluginSettings settings, MessageService messages) {
        this.casinoService = casinoService;
        this.settings = settings;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Nur Spieler können das nutzen.");
            return true;
        }

        if (!player.hasPermission("nexossmp.casino.use")) {
            player.sendMessage(messages.withPrefix("global.no-permission", settings));
            return true;
        }

        if (!settings.isCasinoEnabled()) {
            player.sendMessage(messages.withPrefix("global.feature-disabled", settings));
            return true;
        }

        if (!settings.isCommandEnabled("slot")) {
            player.sendMessage(messages.withPrefix("global.command-disabled", settings).replace("%command%", label));
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("open")) {
            casinoService.openMainMenu(player, casinoService.defaultBet(casinoService.defaultCurrency()), casinoService.defaultCurrency());
            return true;
        }

        if (args[0].equalsIgnoreCase("block")) {
            if (!player.hasPermission("nexossmp.casino.block")) {
                player.sendMessage(messages.withPrefix("global.no-permission", settings));
                return true;
            }
            player.getInventory().addItem(casinoService.createCasinoBlockItem());
            player.sendMessage(messages.withPrefix("casino.block-given", settings));
            return true;
        }

        if (args[0].equalsIgnoreCase("chancen") || args[0].equalsIgnoreCase("chances")) {
            casinoService.openInfoMenu(player, casinoService.defaultBet(casinoService.defaultCurrency()), casinoService.defaultCurrency());
            return true;
        }

        player.sendMessage(messages.withPrefix("casino.usage", settings));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            String q = args[0].toLowerCase(Locale.ROOT);
            List<String> options = new ArrayList<>(List.of("open", "block", "chancen"));
            options.removeIf(v -> !v.startsWith(q));
            return options;
        }
        return Collections.emptyList();
    }
}
