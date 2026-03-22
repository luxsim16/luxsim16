package de.luxsim.nexosSMPDe.feature.auctionhouse.listener;

import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.feature.auctionhouse.menu.AuctionHouseMenuHolder;
import de.luxsim.nexosSMPDe.feature.auctionhouse.model.AuctionListing;
import de.luxsim.nexosSMPDe.feature.auctionhouse.service.AuctionHouseService;
import de.luxsim.nexosSMPDe.message.MessageService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerJoinEvent;

public final class AuctionHouseListener implements Listener {

    private final PluginSettings settings;
    private final MessageService messages;
    private final AuctionHouseService auctionHouseService;

    public AuctionHouseListener(PluginSettings settings, MessageService messages, AuctionHouseService auctionHouseService) {
        this.settings = settings;
        this.messages = messages;
        this.auctionHouseService = auctionHouseService;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        auctionHouseService.sendPendingNotifications(event.getPlayer());
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (!(event.getInventory().getHolder() instanceof AuctionHouseMenuHolder holder)) {
            return;
        }

        event.setCancelled(true);

        switch (holder.getView()) {
            case SELL_CURRENCY -> handleSellCurrencyMenuClick(player, event.getRawSlot());
            case HISTORY -> handleHistoryClick(player, holder, event.getRawSlot());
            case CONFIRM_BUY -> handleConfirmBuyClick(player, holder, event.getRawSlot());
            case LIST -> handleListMenuClick(player, holder, event);
        }
    }

    private void handleListMenuClick(Player player, AuctionHouseMenuHolder holder, InventoryClickEvent event) {
        int slot = event.getRawSlot();

        if (slot >= 0 && slot < 45) {
            AuctionListing listing = auctionHouseService.getListingAtPageSlot(
                    player, holder.getPage(), slot, holder.isOwnOnly(), holder.getSearch(),
                    holder.getCategoryFilter(), holder.getPaymentFilter()
            );
            if (listing == null) {
                return;
            }

            if (event.getClick() == ClickType.CONTROL_DROP && player.hasPermission("nexossmp.auctionhouse.admin.remove")) {
                boolean removed = auctionHouseService.adminRemoveListing(player, listing);
                player.sendMessage(messages.withPrefix(removed ? "auction-house.admin-remove-success" : "auction-house.admin-remove-failed", settings));
                reopen(player, holder);
                return;
            }

            if (listing.getSellerUuid().equals(player.getUniqueId())) {
                if (event.getClick().isShiftClick() && event.getClick().isLeftClick()) {
                    boolean removed = auctionHouseService.removeOwnListing(player, listing);
                    player.sendMessage(messages.withPrefix(removed ? "auction-house.remove-success" : "auction-house.remove-failed", settings));
                    reopen(player, holder);
                    return;
                }
                if (event.getClick().isShiftClick() && event.getClick().isRightClick()) {
                    boolean changed = auctionHouseService.updateOwnListingPrice(player, listing, true);
                    player.sendMessage(messages.withPrefix(changed ? "auction-house.price-updated" : "auction-house.price-update-failed", settings));
                    reopen(player, holder);
                    return;
                }
                if (event.getClick().isRightClick()) {
                    boolean changed = auctionHouseService.updateOwnListingPrice(player, listing, false);
                    player.sendMessage(messages.withPrefix(changed ? "auction-house.price-updated" : "auction-house.price-update-failed", settings));
                    reopen(player, holder);
                    return;
                }
            }

            auctionHouseService.openBuyConfirmMenu(player, listing, holder);
            return;
        }

        switch (slot) {
            case 45 -> auctionHouseService.openMenu(player, 0, !holder.isOwnOnly(), holder.getSearch(), holder.getCategoryFilter(), holder.getPaymentFilter());
            case 46 -> auctionHouseService.openMenu(player, 0, holder.isOwnOnly(), holder.getSearch(), holder.getCategoryFilter().next(), holder.getPaymentFilter());
            case 48 -> {
                if (holder.getPage() > 0) {
                    auctionHouseService.openMenu(player, holder.getPage() - 1, holder.isOwnOnly(), holder.getSearch(), holder.getCategoryFilter(), holder.getPaymentFilter());
                }
            }
            case 49 -> reopen(player, holder);
            case 50 -> auctionHouseService.openMenu(player, holder.getPage() + 1, holder.isOwnOnly(), holder.getSearch(), holder.getCategoryFilter(), holder.getPaymentFilter());
            case 52 -> auctionHouseService.openMenu(player, 0, holder.isOwnOnly(), holder.getSearch(), holder.getCategoryFilter(), holder.getPaymentFilter().next());
            case 53 -> player.closeInventory();
            default -> {
            }
        }
    }

    private void handleConfirmBuyClick(Player player, AuctionHouseMenuHolder holder, int slot) {
        if (slot == 11) {
            AuctionListing listing = auctionHouseService.getListingById(holder.getPendingListingId());
            AuctionHouseService.BuyResult result = auctionHouseService.buyListing(player, listing);
            player.sendMessage(messages.withPrefix(messagePathForBuyResult(result), settings));
            auctionHouseService.openMenu(player, holder.getPage(), holder.isOwnOnly(), holder.getSearch(), holder.getCategoryFilter(), holder.getPaymentFilter());
        } else if (slot == 15 || slot == 26) {
            auctionHouseService.openMenu(player, holder.getPage(), holder.isOwnOnly(), holder.getSearch(), holder.getCategoryFilter(), holder.getPaymentFilter());
        }
    }

    private String messagePathForBuyResult(AuctionHouseService.BuyResult result) {
        return switch (result) {
            case SUCCESS -> "auction-house.buy-success";
            case NOT_ENOUGH_VAULT -> "auction-house.buy-failed-not-enough-vault";
            case NOT_ENOUGH_KRISTALS -> "auction-house.buy-failed-not-enough-kristals";
            case INVENTORY_FULL -> "auction-house.buy-failed-inventory-full";
            case OWN_LISTING -> "auction-house.buy-failed-own-item";
            case LISTING_UNAVAILABLE -> "auction-house.buy-failed-listing-unavailable";
            case FAILED -> "auction-house.buy-failed";
        };
    }

    private void handleHistoryClick(Player player, AuctionHouseMenuHolder holder, int slot) {
        if (slot == 48 && holder.getPage() > 0) {
            auctionHouseService.openHistoryMenu(player, holder.getPage() - 1);
        } else if (slot == 50) {
            auctionHouseService.openHistoryMenu(player, holder.getPage() + 1);
        } else if (slot == 53) {
            player.closeInventory();
        }
    }

    private void handleSellCurrencyMenuClick(Player player, int slot) {
        if (slot == 11) {
            boolean success = auctionHouseService.confirmSell(player, true);
            player.sendMessage(messages.withPrefix(success ? "auction-house.listed-vault" : "auction-house.sell-failed", settings));
            auctionHouseService.openMenu(player, 0, true, "", AuctionHouseMenuHolder.CategoryFilter.ALL, AuctionHouseMenuHolder.PaymentFilter.ALL);
        } else if (slot == 15) {
            boolean success = auctionHouseService.confirmSell(player, false);
            player.sendMessage(messages.withPrefix(success ? "auction-house.listed-kristals" : "auction-house.sell-failed", settings));
            auctionHouseService.openMenu(player, 0, true, "", AuctionHouseMenuHolder.CategoryFilter.ALL, AuctionHouseMenuHolder.PaymentFilter.ALL);
        } else if (slot == 22) {
            auctionHouseService.cancelSell(player);
            player.closeInventory();
        }
    }

    private void reopen(Player player, AuctionHouseMenuHolder holder) {
        auctionHouseService.openMenu(player, holder.getPage(), holder.isOwnOnly(), holder.getSearch(), holder.getCategoryFilter(), holder.getPaymentFilter());
    }
}
