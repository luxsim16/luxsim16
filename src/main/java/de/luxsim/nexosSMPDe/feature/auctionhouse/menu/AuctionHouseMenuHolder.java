package de.luxsim.nexosSMPDe.feature.auctionhouse.menu;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.UUID;

public final class AuctionHouseMenuHolder implements InventoryHolder {

    private final MenuView view;
    private final int page;
    private final boolean ownOnly;
    private final String search;
    private final CategoryFilter categoryFilter;
    private final SortMode sortMode;
    private final PaymentFilter paymentFilter;
    private final double pendingPrice;
    private final UUID pendingListingId;

    public AuctionHouseMenuHolder(
            MenuView view,
            int page,
            boolean ownOnly,
            String search,
            CategoryFilter categoryFilter,
            SortMode sortMode,
            PaymentFilter paymentFilter,
            double pendingPrice,
            UUID pendingListingId
    ) {
        this.view = view;
        this.page = page;
        this.ownOnly = ownOnly;
        this.search = search;
        this.categoryFilter = categoryFilter;
        this.sortMode = sortMode;
        this.paymentFilter = paymentFilter;
        this.pendingPrice = pendingPrice;
        this.pendingListingId = pendingListingId;
    }

    public MenuView getView() {
        return view;
    }

    public int getPage() {
        return page;
    }

    public boolean isOwnOnly() {
        return ownOnly;
    }

    public String getSearch() {
        return search;
    }

    public CategoryFilter getCategoryFilter() {
        return categoryFilter;
    }

    public SortMode getSortMode() {
        return sortMode;
    }

    public PaymentFilter getPaymentFilter() {
        return paymentFilter;
    }

    public double getPendingPrice() {
        return pendingPrice;
    }

    public UUID getPendingListingId() {
        return pendingListingId;
    }

    @Override
    public Inventory getInventory() {
        return null;
    }

    public enum MenuView {
        LIST,
        HISTORY,
        SELL_CURRENCY,
        CONFIRM_BUY
    }

    public enum SortMode {
        NEWEST,
        OLDEST;

        public SortMode next() {
            return this == NEWEST ? OLDEST : NEWEST;
        }
    }

    public enum PaymentFilter {
        ALL,
        GELD,
        KRISTALLE;

        public PaymentFilter next() {
            return switch (this) {
                case ALL -> GELD;
                case GELD -> KRISTALLE;
                case KRISTALLE -> ALL;
            };
        }
    }

    public enum CategoryFilter {
        ALL,
        BLOCKS,
        ARMOR,
        TOOLS,
        FOOD,
        ITEMS;

        public CategoryFilter next() {
            return switch (this) {
                case ALL -> BLOCKS;
                case BLOCKS -> ARMOR;
                case ARMOR -> TOOLS;
                case TOOLS -> FOOD;
                case FOOD -> ITEMS;
                case ITEMS -> ALL;
            };
        }
    }
}
