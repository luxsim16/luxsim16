package de.luxsim.nexosSMPDe.feature.moderation.command;

import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.feature.moderation.service.BanService;
import de.luxsim.nexosSMPDe.message.MessageService;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public final class KickCommand implements CommandExecutor, TabCompleter {

    private final PluginSettings settings;
    private final MessageService messages;
    private final BanService banService;

    public KickCommand(PluginSettings settings, MessageService messages, BanService banService) {
        this.settings = settings;
        this.messages = messages;
        this.banService = banService;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(settings.kickPermission())) {
            sender.sendMessage(messages.withPrefix("global.no-permission", settings));
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(messages.withPrefix("moderation.kick.usage", settings));
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            sender.sendMessage(messages.withPrefix("moderation.mute.player-not-found", settings));
            return true;
        }

        String reason = String.join(" ", Arrays.copyOfRange(args, 1, args.length)).trim();
        if (reason.isBlank()) {
            reason = "Kein Grund";
        }

        target.kickPlayer(banService.createKickScreen(reason, sender.getName()));
        sender.sendMessage(messages.withPrefix("moderation.kick.success", settings)
                .replace("%player%", target.getName())
                .replace("%reason%", reason));

        String notify = messages.withPrefix("moderation.kick.notify", settings)
                .replace("%player%", target.getName())
                .replace("%reason%", reason)
                .replace("%actor%", sender.getName());
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.hasPermission(settings.banNotifyPermission())) {
                online.sendMessage(notify);
            }
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            String q = args[0].toLowerCase(Locale.ROOT);
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(q))
                    .collect(Collectors.toList());
        }
        return List.of();
    }
}
