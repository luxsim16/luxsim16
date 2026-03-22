package de.luxsim.nexosSMPDe.feature.auctionhouse.command;

import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.feature.auctionhouse.menu.AuctionHouseMenuHolder;
import de.luxsim.nexosSMPDe.feature.auctionhouse.service.AuctionHouseService;
import de.luxsim.nexosSMPDe.message.MessageService;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public final class AuctionHouseCommand implements CommandExecutor, TabCompleter {

    private final PluginSettings settings;
    private final MessageService messages;
    private final AuctionHouseService auctionHouseService;

    public AuctionHouseCommand(PluginSettings settings, MessageService messages, AuctionHouseService auctionHouseService) {
        this.settings = settings;
        this.messages = messages;
        this.auctionHouseService = auctionHouseService;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Nur Spieler können das nutzen.");
            return true;
        }

        if (!player.hasPermission("nexossmp.auctionhouse.use")) {
            player.sendMessage(messages.withPrefix("global.no-permission", settings));
            return true;
        }

        if (!settings.isAuctionHouseEnabled()) {
            player.sendMessage(messages.withPrefix("global.feature-disabled", settings));
            return true;
        }

        if (args.length == 0) {
            player.sendMessage(messages.withPrefix("auction-house.opened", settings));
            auctionHouseService.openMenu(player, 0, false, "", AuctionHouseMenuHolder.CategoryFilter.ALL, AuctionHouseMenuHolder.PaymentFilter.ALL);
            return true;
        }

        if (args[0].equalsIgnoreCase("sell")) {
            return handleSell(player, args);
        }

        if (args[0].equalsIgnoreCase("search")) {
            return handleSearch(player, args);
        }

        if (args[0].equalsIgnoreCase("history")) {
            auctionHouseService.openHistoryMenu(player, 0);
            return true;
        }

        player.sendMessage(messages.withPrefix("auction-house.help", settings));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            String q = args[0].toLowerCase(Locale.ROOT);
            return Arrays.asList("sell", "search", "history")
                    .stream()
                    .filter(s -> s.startsWith(q))
                    .collect(Collectors.toList());
        }
        return Collections.emptyList();
    }

    private boolean handleSell(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(messages.withPrefix("auction-house.sell-usage", settings));
            return true;
        }

        ItemStack inHand = player.getInventory().getItemInMainHand();
        if (inHand.getType() == Material.AIR) {
            player.sendMessage(messages.withPrefix("auction-house.no-item-in-hand", settings));
            return true;
        }

        double price;
        try {
            price = Math.max(0, Double.parseDouble(args[1]));
        } catch (NumberFormatException ex) {
            player.sendMessage(messages.withPrefix("auction-house.invalid-price", settings));
            return true;
        }

        auctionHouseService.openSellCurrencyMenu(player, price, inHand);
        return true;
    }

    private boolean handleSearch(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(messages.withPrefix("auction-house.search-usage", settings));
            return true;
        }

        String search = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        auctionHouseService.openMenu(player, 0, false, search, AuctionHouseMenuHolder.CategoryFilter.ALL, AuctionHouseMenuHolder.PaymentFilter.ALL);
        return true;
    }
}
