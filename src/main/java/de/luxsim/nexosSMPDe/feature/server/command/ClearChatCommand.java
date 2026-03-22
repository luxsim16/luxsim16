package de.luxsim.nexosSMPDe.feature.server.command;

import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.message.MessageService;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class ClearChatCommand implements CommandExecutor {

    private final PluginSettings settings;
    private final MessageService messages;

    public ClearChatCommand(PluginSettings settings, MessageService messages) {
        this.settings = settings;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(settings.clearChatPermission())) {
            sender.sendMessage(messages.withPrefix("global.no-permission", settings));
            return true;
        }

        if (!settings.isCommandEnabled("clearchat")) {
            sender.sendMessage(messages.withPrefix("global.command-disabled", settings).replace("%command%", label));
            return true;
        }

        String clearedBy = sender instanceof Player p ? p.getName() : "Konsole";
        for (Player online : Bukkit.getOnlinePlayers()) {
            for (int i = 0; i < 120; i++) {
                online.sendMessage(" ");
            }
            online.sendMessage(messages.withPrefix("utility.clearchat-notice", settings).replace("%player%", clearedBy));
        }

        sender.sendMessage(messages.withPrefix("utility.clearchat-success", settings));
        return true;
    }
}
