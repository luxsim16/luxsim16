package de.luxsim.nexosSMPDe.feature.casino.menu;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class CasinoMenuHolder implements InventoryHolder {

    private final MenuType type;
    private final int bet;
    private final Currency currency;

    public CasinoMenuHolder(MenuType type, int bet, Currency currency) {
        this.type = type;
        this.bet = bet;
        this.currency = currency;
    }

    public MenuType getType() {
        return type;
    }

    public int getBet() {
        return bet;
    }

    public Currency getCurrency() {
        return currency;
    }

    @Override
    public Inventory getInventory() {
        return null;
    }

    public enum MenuType {
        MAIN,
        BET_SELECT,
        INFO
    }

    public enum Currency {
        KRISTALLE,
        GELD;

        public Currency next() {
            return this == KRISTALLE ? GELD : KRISTALLE;
        }
    }
}
