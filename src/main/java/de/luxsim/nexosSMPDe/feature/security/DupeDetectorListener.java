package de.luxsim.nexosSMPDe.feature.security;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.message.MessageService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;

public final class DupeDetectorListener implements Listener {

    private final NexosSMPDe plugin;
    private final PluginSettings settings;
    private final MessageService messages;

    public DupeDetectorListener(NexosSMPDe plugin, PluginSettings settings, MessageService messages) {
        this.plugin = plugin;
        this.settings = settings;
        this.messages = messages;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        if (!settings.isDupeDetectorEnabled()) {
            return;
        }
        scan(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (!settings.isDupeDetectorEnabled()) {
            return;
        }
        if (event.getWhoClicked() instanceof Player player) {
            Bukkit.getScheduler().runTask(plugin, () -> scan(player));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (!settings.isDupeDetectorEnabled()) {
            return;
        }
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        Bukkit.getScheduler().runTask(plugin, () -> scan(player));
    }

    private void scan(Player player) {
        ItemStack[] contents = player.getInventory().getContents();
        boolean detected = false;

        for (ItemStack item : contents) {
            if (item == null || item.getType().isAir()) {
                continue;
            }
            int max = item.getMaxStackSize();
            if (max <= 0) {
                continue;
            }
            if (item.getAmount() > max) {
                item.setAmount(max);
                detected = true;
            }
        }

        if (!detected) {
            return;
        }

        String staffMessage = messages.withPrefix("security.dupe.detected", settings)
                .replace("%player%", player.getName());

        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.hasPermission(settings.dupeNotifyPermission())) {
                online.sendMessage(staffMessage);
            }
        }
        plugin.getLogger().warning("DupeDetector: Verdächtiger Overstack bei " + player.getName() + " wurde bereinigt.");
    }
}
