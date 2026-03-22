package de.luxsim.nexosSMPDe.feature.moderation.menu;

import org.bukkit.inventory.InventoryHolder;

public final class BanListMenuHolder implements InventoryHolder {

    public enum Filter {
        ACTIVE,
        TEMP,
        PERM,
        ALL;

        public Filter next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    private final int page;
    private final Filter filter;
    private final String searchQuery;

    public BanListMenuHolder(int page, Filter filter, String searchQuery) {
        this.page = Math.max(0, page);
        this.filter = filter;
        this.searchQuery = searchQuery == null ? "" : searchQuery.trim();
    }

    public int getPage() {
        return page;
    }

    public Filter getFilter() {
        return filter;
    }

    public String getSearchQuery() {
        return searchQuery;
    }

    @Override
    public org.bukkit.inventory.Inventory getInventory() {
        return null;
    }
}
