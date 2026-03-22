package de.luxsim.nexosSMPDe.feature.playerbrowser.command;

import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.feature.playerbrowser.service.PlayerBrowserService;
import de.luxsim.nexosSMPDe.message.MessageService;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class PlayerBrowserCommand implements CommandExecutor {

    private final PluginSettings settings;
    private final MessageService messages;
    private final PlayerBrowserService browserService;

    public PlayerBrowserCommand(PluginSettings settings, MessageService messages, PlayerBrowserService browserService) {
        this.settings = settings;
        this.messages = messages;
        this.browserService = browserService;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Nur Spieler können das nutzen.");
            return true;
        }

        if (!player.hasPermission("nexossmp.playerstats.use")) {
            player.sendMessage(messages.withPrefix("global.no-permission", settings));
            return true;
        }

        if (!settings.isPlayerBrowserEnabled()) {
            player.sendMessage(messages.withPrefix("global.feature-disabled", settings));
            return true;
        }

        player.sendMessage(messages.withPrefix("player-browser.opened", settings));
        browserService.openListMenu(player, 0, "");
        return true;
    }
}
