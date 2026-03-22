package de.luxsim.nexosSMPDe.feature.moderation.command;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.feature.moderation.util.DurationParser;
import de.luxsim.nexosSMPDe.message.MessageService;
import de.luxsim.nexosSMPDe.storage.PlayerModerationStorage;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public final class MuteCommand implements CommandExecutor, TabCompleter {

    private static final List<String> TIME_SUGGESTIONS = List.of("30s", "5m", "30m", "1h", "1d", "1y");

    private final NexosSMPDe plugin;
    private final PluginSettings settings;
    private final MessageService messages;

    public MuteCommand(NexosSMPDe plugin, PluginSettings settings, MessageService messages) {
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

        if (!settings.isMuteFeatureEnabled()) {
            sender.sendMessage(messages.withPrefix("global.feature-disabled", settings));
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(messages.withPrefix("moderation.mute.usage", settings));
            return true;
        }

        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        if (target.getUniqueId() == null || (target.getName() == null && !target.hasPlayedBefore())) {
            sender.sendMessage(messages.withPrefix("moderation.mute.player-not-found", settings));
            return true;
        }

        String durationInput = args[args.length - 1];
        long durationMillis = DurationParser.parseToMillis(durationInput);
        if (durationMillis <= 0L) {
            sender.sendMessage(messages.withPrefix("moderation.mute.invalid-duration", settings));
            return true;
        }

        String reason = String.join(" ", Arrays.copyOfRange(args, 1, args.length - 1)).trim();
        if (reason.isBlank()) {
            reason = messages.get("moderation.mute.default-reason");
        }

        PlayerModerationStorage storage = plugin.getPlayerModerationStorage();
        storage.setMuted(target.getUniqueId(), true, reason, sender.getName(), System.currentTimeMillis() + durationMillis);

        String name = target.getName() == null ? args[0] : target.getName();
        sender.sendMessage(messages.withPrefix("moderation.mute.enabled", settings)
                .replace("%player%", name)
                .replace("%reason%", reason)
                .replace("%duration%", durationInput));

        Player onlineTarget = target.getPlayer();
        if (onlineTarget != null) {
            onlineTarget.sendMessage(messages.withPrefix("moderation.mute.you-are-muted", settings)
                    .replace("%reason%", reason)
                    .replace("%duration%", durationInput)
                    .replace("%help_command%", settings.mutedHelpCommandName()));
        }

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            String query = args[0].toLowerCase(Locale.ROOT);
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(query))
                    .collect(Collectors.toList());
        }
        if (args.length == 2) {
            return List.of("[Grund]");
        }
        if (args.length >= 3) {
            String q = args[args.length - 1].toLowerCase(Locale.ROOT);
            List<String> out = TIME_SUGGESTIONS.stream()
                    .filter(s -> s.startsWith(q))
                    .collect(Collectors.toList());
            if (out.isEmpty()) {
                out = List.of("[Zeit]");
            }
            return out;
        }
        return Collections.emptyList();
    }
}
