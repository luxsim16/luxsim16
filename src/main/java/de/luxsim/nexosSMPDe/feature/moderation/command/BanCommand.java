package de.luxsim.nexosSMPDe.feature.moderation.command;

import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.feature.moderation.service.BanService;
import de.luxsim.nexosSMPDe.feature.moderation.util.DurationParser;
import de.luxsim.nexosSMPDe.message.MessageService;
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

public final class BanCommand implements CommandExecutor, TabCompleter {

    private static final List<String> TIME = List.of("perm", "30m", "1h", "12h", "1d", "7d", "30d");
    private static final List<String> REASONS = List.of(
            "XRay", "Hacking", "Fly-Hack", "KillAura", "Scaffold", "Speed-Hack", "Reach", "AimAssist", "AutoClicker", "NoSlow",
            "Banumgehung", "Bug-Abuse", "Dupe", "Exploit", "Chat-Spam", "Beleidigung", "Voicechat Fehlverhalten", "Griefing", "Alt-Account Missbrauch", "Unfaires Verhalten"
    );

    private final PluginSettings settings;
    private final MessageService messages;
    private final BanService banService;

    public BanCommand(PluginSettings settings, MessageService messages, BanService banService) {
        this.settings = settings;
        this.messages = messages;
        this.banService = banService;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(settings.banPermission())) {
            sender.sendMessage(messages.withPrefix("global.no-permission", settings));
            return true;
        }

        if (args.length < 3) {
            sender.sendMessage(messages.withPrefix("moderation.ban.usage", settings));
            return true;
        }

        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        if (target.getUniqueId() == null || (target.getName() == null && !target.hasPlayedBefore())) {
            sender.sendMessage(messages.withPrefix("moderation.mute.player-not-found", settings));
            return true;
        }

        String durationArg = args[1];
        long until;
        if (durationArg.equalsIgnoreCase("perm") || durationArg.equalsIgnoreCase("perma")) {
            until = 0L;
        } else {
            long durationMillis = DurationParser.parseToMillis(durationArg);
            if (durationMillis <= 0L) {
                sender.sendMessage(messages.withPrefix("moderation.mute.invalid-duration", settings));
                return true;
            }
            until = System.currentTimeMillis() + durationMillis;
        }

        String reason = String.join(" ", Arrays.copyOfRange(args, 2, args.length)).trim();
        if (reason.isBlank()) {
            reason = "Kein Grund";
        }

        String name = target.getName() == null ? args[0] : target.getName();
        banService.applyBan(target.getUniqueId(), name, reason, sender.getName(), until);

        sender.sendMessage(messages.withPrefix("moderation.ban.success", settings)
                .replace("%player%", name)
                .replace("%reason%", reason)
                .replace("%duration%", until <= 0L ? "permanent" : durationArg));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            String q = args[0].toLowerCase(Locale.ROOT);
            return Bukkit.getOnlinePlayers().stream().map(Player::getName)
                    .filter(n -> n.toLowerCase(Locale.ROOT).startsWith(q)).collect(Collectors.toList());
        }
        if (args.length == 2) {
            String q = args[1].toLowerCase(Locale.ROOT);
            return TIME.stream().filter(t -> t.startsWith(q)).collect(Collectors.toList());
        }
        if (args.length >= 3) {
            String q = args[args.length - 1].toLowerCase(Locale.ROOT);
            return REASONS.stream().filter(r -> r.toLowerCase(Locale.ROOT).startsWith(q)).collect(Collectors.toList());
        }
        return Collections.emptyList();
    }
}
