package de.luxsim.nexosSMPDe.feature.playerbrowser.menu;

import org.bukkit.OfflinePlayer;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class PlayerBrowserMenuHolder implements InventoryHolder {

    private final MenuType type;
    private final int page;
    private final String filter;
    private final OfflinePlayer target;

    public PlayerBrowserMenuHolder(MenuType type, int page, String filter, OfflinePlayer target) {
        this.type = type;
        this.page = page;
        this.filter = filter;
        this.target = target;
    }

    public MenuType getType() {
        return type;
    }

    public int getPage() {
        return page;
    }

    public String getFilter() {
        return filter;
    }

    public OfflinePlayer getTarget() {
        return target;
    }

    @Override
    public Inventory getInventory() {
        return null;
    }

    public enum MenuType {
        LIST,
        DETAIL
    }
}
