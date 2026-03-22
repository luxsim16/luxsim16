package de.luxsim.nexosSMPDe.feature.server.command;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.message.MessageService;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public final class ReloadYamlCommand implements CommandExecutor {

    private final NexosSMPDe plugin;
    private final PluginSettings settings;
    private final MessageService messages;

    public ReloadYamlCommand(NexosSMPDe plugin, PluginSettings settings, MessageService messages) {
        this.plugin = plugin;
        this.settings = settings;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(settings.reloadPermission())) {
            sender.sendMessage(messages.withPrefix("global.no-permission", settings));
            return true;
        }

        settings.reload();
        messages.reload();
        plugin.getPlayerModerationStorage().load();
        plugin.getPlayerPointsStorage().load();
        sender.sendMessage(messages.withPrefix("global.reload-success", settings));
        return true;
    }
}
