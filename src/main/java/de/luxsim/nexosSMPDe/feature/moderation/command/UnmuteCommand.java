package de.luxsim.nexosSMPDe.feature.moderation.command;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.message.MessageService;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public final class UnmuteCommand implements CommandExecutor, TabCompleter {

    private final NexosSMPDe plugin;
    private final PluginSettings settings;
    private final MessageService messages;

    public UnmuteCommand(NexosSMPDe plugin, PluginSettings settings, MessageService messages) {
        this.plugin = plugin;
        this.settings = settings;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(settings.muteCommandPermission())) {
            sender.sendMessage(messages.withPrefix("global.no-permission", settings));
            return true;
        }

        if (args.length < 1) {
            sender.sendMessage(messages.withPrefix("moderation.unmute.usage", settings));
            return true;
        }

        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        if (target.getUniqueId() == null || (target.getName() == null && !target.hasPlayedBefore())) {
            sender.sendMessage(messages.withPrefix("moderation.mute.player-not-found", settings));
            return true;
        }

        plugin.getPlayerModerationStorage().setMuted(target.getUniqueId(), false, null, sender.getName(), 0L);
        String name = target.getName() == null ? args[0] : target.getName();
        sender.sendMessage(messages.withPrefix("moderation.mute.disabled", settings).replace("%player%", name));

        Player online = target.getPlayer();
        if (online != null) {
            online.sendMessage(messages.withPrefix("moderation.mute.you-are-unmuted", settings));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            String q = args[0].toLowerCase(Locale.ROOT);
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(n -> n.toLowerCase(Locale.ROOT).startsWith(q))
                    .collect(Collectors.toList());
        }
        return Collections.emptyList();
    }
}
