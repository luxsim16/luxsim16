package de.luxsim.nexosSMPDe.feature.broadcast.command;

import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.feature.broadcast.BroadcastMode;
import de.luxsim.nexosSMPDe.feature.broadcast.BroadcastRequest;
import de.luxsim.nexosSMPDe.feature.broadcast.BroadcastService;
import de.luxsim.nexosSMPDe.message.MessageService;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public final class NexosBroadcastCommand implements CommandExecutor, TabCompleter {

    private final PluginSettings settings;
    private final MessageService messages;
    private final BroadcastService broadcastService;

    public NexosBroadcastCommand(PluginSettings settings, MessageService messages, BroadcastService broadcastService) {
        this.settings = settings;
        this.messages = messages;
        this.broadcastService = broadcastService;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(settings.broadcastPermissionNode())) {
            sender.sendMessage(messages.withPrefix("global.no-permission", settings));
            return true;
        }

        if (!settings.isBroadcastFeatureEnabled()) {
            sender.sendMessage(messages.withPrefix("global.feature-disabled", settings));
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(messages.withPrefix("broadcast.usage", settings));
            return true;
        }

        BroadcastMode mode = BroadcastMode.fromInput(args[0]);
        if (mode == null) {
            sender.sendMessage(messages.withPrefix("broadcast.invalid-mode", settings));
            return true;
        }

        if (!isModeEnabled(mode)) {
            sender.sendMessage(messages.withPrefix("broadcast.mode-disabled", settings));
            return true;
        }

        String message = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        BroadcastRequest request = new BroadcastRequest(mode, sender.getName(), message);
        broadcastService.broadcast(request);

        sender.sendMessage(messages.withPrefix("broadcast.sent", settings)
                .replace("{mode}", mode.getInput()));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            String query = args[0].toLowerCase(Locale.ROOT);
            return Arrays.stream(BroadcastMode.values())
                    .filter(this::isModeEnabled)
                    .map(BroadcastMode::getInput)
                    .filter(option -> option.startsWith(query))
                    .collect(Collectors.toList());
        }
        return Collections.emptyList();
    }

    private boolean isModeEnabled(BroadcastMode mode) {
        return switch (mode) {
            case CHAT -> settings.isChatModeEnabled();
            case TITLE -> settings.isTitleModeEnabled();
            case ACTIONBAR -> settings.isActionbarModeEnabled();
        };
    }
}
