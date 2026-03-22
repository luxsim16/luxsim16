package de.luxsim.nexosSMPDe.feature.moderation.command;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.feature.moderation.model.BanEntry;
import de.luxsim.nexosSMPDe.message.MessageService;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public final class UnbanCommand implements CommandExecutor, TabCompleter {

    private final NexosSMPDe plugin;
    private final PluginSettings settings;
    private final MessageService messages;

    public UnbanCommand(NexosSMPDe plugin, PluginSettings settings, MessageService messages) {
        this.plugin = plugin;
        this.settings = settings;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(settings.unbanPermission())) {
            sender.sendMessage(messages.withPrefix("global.no-permission", settings));
            return true;
        }

        if (args.length < 1) {
            sender.sendMessage(messages.withPrefix("moderation.ban.unban-usage", settings));
            return true;
        }

        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        if (target.getUniqueId() == null || (target.getName() == null && !target.hasPlayedBefore())) {
            sender.sendMessage(messages.withPrefix("moderation.mute.player-not-found", settings));
            return true;
        }

        if (!plugin.getPlayerModerationStorage().isCurrentlyBanned(target.getUniqueId())) {
            sender.sendMessage(messages.withPrefix("moderation.ban.not-banned", settings)
                    .replace("%player%", target.getName() == null ? args[0] : target.getName()));
            return true;
        }

        plugin.getPlayerModerationStorage().setBanned(target.getUniqueId(), false, null, sender.getName(), 0L);
        sender.sendMessage(messages.withPrefix("moderation.ban.unbanned", settings)
                .replace("%player%", target.getName() == null ? args[0] : target.getName()));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1) {
            return List.of();
        }
        String q = args[0].toLowerCase(Locale.ROOT);
        return plugin.getPlayerModerationStorage().getBanEntries().stream()
                .filter(BanEntry::active)
                .map(BanEntry::playerName)
                .distinct()
                .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(q))
                .sorted()
                .collect(Collectors.toList());
    }
}
