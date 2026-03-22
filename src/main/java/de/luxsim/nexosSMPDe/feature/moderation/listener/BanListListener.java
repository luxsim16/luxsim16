package de.luxsim.nexosSMPDe.feature.moderation.listener;

import de.luxsim.nexosSMPDe.feature.moderation.menu.BanListMenuHolder;
import de.luxsim.nexosSMPDe.feature.moderation.service.BanService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;

public final class BanListListener implements Listener {

    private final BanService banService;

    public BanListListener(BanService banService) {
        this.banService = banService;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (!(event.getInventory().getHolder() instanceof BanListMenuHolder holder)) {
            return;
        }

        event.setCancelled(true);
        banService.handleClick(player, holder, event.getRawSlot(), event.isShiftClick());
    }
}
