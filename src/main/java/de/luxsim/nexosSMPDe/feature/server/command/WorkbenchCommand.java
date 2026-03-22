package de.luxsim.nexosSMPDe.feature.server.command;

import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.message.MessageService;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class WorkbenchCommand implements CommandExecutor {

    private final PluginSettings settings;
    private final MessageService messages;

    public WorkbenchCommand(PluginSettings settings, MessageService messages) {
        this.settings = settings;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Nur Spieler können das nutzen.");
            return true;
        }
        if (!player.hasPermission(settings.workbenchPermission())) {
            player.sendMessage(messages.withPrefix("global.no-permission", settings));
            return true;
        }
        player.openWorkbench(null, true);
        return true;
    }
}
