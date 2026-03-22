package de.luxsim.nexosSMPDe.feature.moderation.command;

import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.feature.moderation.menu.BanListMenuHolder;
import de.luxsim.nexosSMPDe.feature.moderation.service.BanService;
import de.luxsim.nexosSMPDe.message.MessageService;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class BanListCommand implements CommandExecutor, TabCompleter {

    private final PluginSettings settings;
    private final MessageService messages;
    private final BanService banService;

    public BanListCommand(PluginSettings settings, MessageService messages, BanService banService) {
        this.settings = settings;
        this.messages = messages;
        this.banService = banService;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Nur Spieler können das nutzen.");
            return true;
        }

        if (!player.hasPermission(settings.banListPermission())) {
            player.sendMessage(messages.withPrefix("global.no-permission", settings));
            return true;
        }

        if (args.length == 0) {
            banService.openMenu(player, 0, BanListMenuHolder.Filter.ACTIVE);
            return true;
        }

        if (args[0].equalsIgnoreCase("reload")) {
            banService.openMenu(player, 0, BanListMenuHolder.Filter.ACTIVE);
            player.sendMessage(messages.withPrefix("moderation.ban.gui-reloaded", settings));
            return true;
        }

        if (args[0].equalsIgnoreCase("search")) {
            if (args.length < 2) {
                player.sendMessage(messages.withPrefix("moderation.ban.search-usage", settings));
                return true;
            }
            String query = String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length)).trim();
            banService.openMenu(player, 0, BanListMenuHolder.Filter.ALL, query);
            return true;
        }

        String query = String.join(" ", args).trim();
        banService.openMenu(player, 0, BanListMenuHolder.Filter.ALL, query);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            String q = args[0].toLowerCase(Locale.ROOT);
            List<String> out = new ArrayList<>();
            if ("search".startsWith(q)) out.add("search");
            if ("reload".startsWith(q)) out.add("reload");
            return out;
        }
        return List.of();
    }
}
