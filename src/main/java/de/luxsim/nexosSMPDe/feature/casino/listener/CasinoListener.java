package de.luxsim.nexosSMPDe.feature.casino.listener;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import de.luxsim.nexosSMPDe.feature.casino.menu.CasinoMenuHolder;
import de.luxsim.nexosSMPDe.feature.casino.service.CasinoService;
import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerInteractEvent;

public final class CasinoListener implements Listener {

    private final NexosSMPDe plugin;
    private final CasinoService casinoService;

    public CasinoListener(NexosSMPDe plugin, CasinoService casinoService) {
        this.plugin = plugin;
        this.casinoService = casinoService;
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent event) {
        if (!casinoService.isCasinoBlockItem(event.getItemInHand())) {
            return;
        }
        casinoService.markPlacedCasinoBlock(event.getBlockPlaced().getState());
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        Block clicked = event.getClickedBlock();
        if (clicked == null) {
            return;
        }

        BlockState state = clicked.getState();
        if (!casinoService.isCasinoBlock(state)) {
            return;
        }

        event.setCancelled(true);
        Player player = event.getPlayer();
        CasinoMenuHolder.Currency currency = casinoService.defaultCurrency();
        casinoService.openMainMenu(player, casinoService.defaultBet(currency), currency);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (!(event.getInventory().getHolder() instanceof CasinoMenuHolder holder)) {
            return;
        }

        event.setCancelled(true);
        int slot = event.getRawSlot();

        if (holder.getType() == CasinoMenuHolder.MenuType.MAIN) {
            if (slot == 36) {
                casinoService.openBetSelectMenu(player, holder.getBet(), holder.getCurrency());
                return;
            }
            if (slot == 38) {
                casinoService.openInfoMenu(player, holder.getBet(), holder.getCurrency());
                return;
            }
            if (slot == 42) {
                if (!casinoService.isRunning(player.getUniqueId())) {
                    casinoService.startSpin(player, holder.getBet(), holder.getCurrency());
                }
                return;
            }
            if (slot == 44) {
                CasinoMenuHolder.Currency next = holder.getCurrency().next();
                casinoService.openMainMenu(player, casinoService.normalizeBet(holder.getBet(), next), next);
            }
            return;
        }

        if (holder.getType() == CasinoMenuHolder.MenuType.BET_SELECT) {
            if (slot == 10) {
                casinoService.openMainMenu(player, 100, holder.getCurrency());
            } else if (slot == 12) {
                casinoService.openMainMenu(player, 500, holder.getCurrency());
            } else if (slot == 14) {
                casinoService.openMainMenu(player, 1000, holder.getCurrency());
            } else if (slot == 16) {
                casinoService.beginCustomBetInput(player, holder.getCurrency());
            } else if (slot == 22) {
                casinoService.openMainMenu(player, holder.getBet(), holder.getCurrency());
            }
            return;
        }

        if (holder.getType() == CasinoMenuHolder.MenuType.INFO && slot == 22) {
            casinoService.openMainMenu(player, holder.getBet(), holder.getCurrency());
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }
        if (!(event.getInventory().getHolder() instanceof CasinoMenuHolder holder)) {
            return;
        }

        if (holder.getType() == CasinoMenuHolder.MenuType.MAIN && casinoService.isRunning(player.getUniqueId())) {
            Bukkit.getScheduler().runTaskLater(plugin, () ->
                    casinoService.openMainMenu(player, holder.getBet(), holder.getCurrency()), 1L);
        }
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        if (!casinoService.isWaitingCustomBet(event.getPlayer().getUniqueId())) {
            return;
        }
        event.setCancelled(true);
        Bukkit.getScheduler().runTask(plugin, () ->
                casinoService.handleCustomBetChat(event.getPlayer(), event.getMessage()));
    }
}
