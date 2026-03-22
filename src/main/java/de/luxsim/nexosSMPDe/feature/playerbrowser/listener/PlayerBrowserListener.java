package de.luxsim.nexosSMPDe.feature.playerbrowser.listener;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.feature.playerbrowser.menu.PlayerBrowserMenuHolder;
import de.luxsim.nexosSMPDe.feature.playerbrowser.service.PlayerBrowserService;
import de.luxsim.nexosSMPDe.message.MessageService;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PlayerBrowserListener implements Listener {

    private final NexosSMPDe plugin;
    private final PluginSettings settings;
    private final MessageService messages;
    private final PlayerBrowserService browserService;
    private final Map<UUID, Boolean> searchMode = new HashMap<>();

    public PlayerBrowserListener(NexosSMPDe plugin, PluginSettings settings, MessageService messages, PlayerBrowserService browserService) {
        this.plugin = plugin;
        this.settings = settings;
        this.messages = messages;
        this.browserService = browserService;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (!(event.getInventory().getHolder() instanceof PlayerBrowserMenuHolder holder)) {
            return;
        }

        event.setCancelled(true);

        if (holder.getType() == PlayerBrowserMenuHolder.MenuType.LIST) {
            handleListClick(event, player, holder);
            return;
        }

        if (holder.getType() == PlayerBrowserMenuHolder.MenuType.DETAIL) {
            handleDetailClick(event, player, holder);
        }
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        if (!searchMode.getOrDefault(player.getUniqueId(), false)) {
            return;
        }

        event.setCancelled(true);
        searchMode.remove(player.getUniqueId());
        String filter = event.getMessage();

        plugin.getServer().getScheduler().runTask(plugin, () -> browserService.openListMenu(player, 0, filter));
    }

    private void handleListClick(InventoryClickEvent event, Player player, PlayerBrowserMenuHolder holder) {
        int slot = event.getRawSlot();

        if (slot >= 0 && slot < 45) {
            if (event.getCurrentItem() == null || event.getCurrentItem().getType() != Material.PLAYER_HEAD) {
                return;
            }

            if (!(event.getCurrentItem().getItemMeta() instanceof org.bukkit.inventory.meta.SkullMeta meta)) {
                return;
            }

            OfflinePlayer target = meta.getOwningPlayer();
            if (target == null) {
                return;
            }
            browserService.openDetailMenu(player, target, holder.getPage(), holder.getFilter());
            return;
        }

        if (slot == 45) {
            browserService.openListMenu(player, holder.getPage() - 1, holder.getFilter());
        } else if (slot == 47) {
            searchMode.put(player.getUniqueId(), true);
            player.closeInventory();
            player.sendMessage(messages.withPrefix("player-browser.search-chat", settings));
        } else if (slot == 48) {
            browserService.openListMenu(player, 0, "");
        } else if (slot == 49) {
            player.closeInventory();
        } else if (slot == 53) {
            browserService.openListMenu(player, holder.getPage() + 1, holder.getFilter());
        }
    }

    private void handleDetailClick(InventoryClickEvent event, Player player, PlayerBrowserMenuHolder holder) {
        int slot = event.getRawSlot();
        if (slot == 18) {
            browserService.openListMenu(player, holder.getPage(), holder.getFilter());
        } else if (slot == 26) {
            player.closeInventory();
        }
    }
}
