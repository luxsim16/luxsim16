package de.luxsim.nexosSMPDe.feature.server.command;

import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.message.MessageService;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class SmithingTableCommand implements CommandExecutor {

    private final PluginSettings settings;
    private final MessageService messages;

    public SmithingTableCommand(PluginSettings settings, MessageService messages) {
        this.settings = settings;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Nur Spieler können das nutzen.");
            return true;
        }
        if (!player.hasPermission(settings.smithingTablePermission())) {
            player.sendMessage(messages.withPrefix("global.no-permission", settings));
            return true;
        }
        player.openSmithingTable(null, true);
        return true;
    }
}
