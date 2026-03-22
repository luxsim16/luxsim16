package de.luxsim.nexosSMPDe.feature.moderation.command;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.message.MessageService;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class MuteHelpCommand implements CommandExecutor {

    private final NexosSMPDe plugin;
    private final PluginSettings settings;
    private final MessageService messages;

    public MuteHelpCommand(NexosSMPDe plugin, PluginSettings settings, MessageService messages) {
        this.plugin = plugin;
        this.settings = settings;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Nur Spieler können das nutzen.");
            return true;
        }

        if (!plugin.getPlayerModerationStorage().isMuted(player.getUniqueId())) {
            player.sendMessage(messages.withPrefix("moderation.mute.staff-message-only-muted", settings));
            return true;
        }

        if (args.length < 1) {
            player.sendMessage(messages.withPrefix("moderation.mute.staff-message-usage", settings)
                    .replace("%command%", settings.mutedHelpCommandName()));
            return true;
        }

        String content = String.join(" ", args);
        String formatted = messages.withPrefix("moderation.mute.staff-message-format", settings)
                .replace("%player%", player.getName())
                .replace("%message%", content);

        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.isOp() && settings.isMutedStaffOpCanReceive()) {
                online.sendMessage(formatted);
                continue;
            }
            if (online.hasPermission(settings.mutedStaffReceivePermission())) {
                online.sendMessage(formatted);
            }
        }

        player.sendMessage(messages.withPrefix("moderation.mute.staff-message-sent", settings)
                .replace("%message%", content));
        return true;
    }
}
