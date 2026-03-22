package de.luxsim.nexosSMPDe.feature.support;

import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.message.MessageService;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class AdutyCommand implements CommandExecutor, TabCompleter {

    private final PluginSettings settings;
    private final MessageService messages;
    private final AdutyService adutyService;

    public AdutyCommand(PluginSettings settings, MessageService messages, AdutyService adutyService) {
        this.settings = settings;
        this.messages = messages;
        this.adutyService = adutyService;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Nur Spieler können das nutzen.");
            return true;
        }

        if (!player.hasPermission(settings.adutyPermission())) {
            player.sendMessage(messages.withPrefix("global.no-permission", settings));
            return true;
        }

        if (args.length != 1 || (!args[0].equalsIgnoreCase("on") && !args[0].equalsIgnoreCase("off"))) {
            player.sendMessage(messages.withPrefix("support.aduty.usage", settings));
            return true;
        }

        if (args[0].equalsIgnoreCase("on")) {
            boolean changed = adutyService.enable(player.getUniqueId());
            player.sendMessage(messages.withPrefix(changed ? "support.aduty.enabled" : "support.aduty.already-enabled", settings));
            return true;
        }

        boolean changed = adutyService.disable(player.getUniqueId());
        player.sendMessage(messages.withPrefix(changed ? "support.aduty.disabled" : "support.aduty.already-disabled", settings));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            String q = args[0].toLowerCase(Locale.ROOT);
            List<String> out = new ArrayList<>();
            if ("on".startsWith(q)) {
                out.add("on");
            }
            if ("off".startsWith(q)) {
                out.add("off");
            }
            return out;
        }
        return List.of();
    }
}
