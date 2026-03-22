package de.luxsim.nexosSMPDe.feature.vulcan.listener;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.util.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerKickEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class VulcanAutoBanListener implements Listener {

    private final NexosSMPDe plugin;
    private final PluginSettings settings;
    private final Map<UUID, Integer> vulcanKickCounts = new ConcurrentHashMap<>();

    public VulcanAutoBanListener(NexosSMPDe plugin, PluginSettings settings) {
        this.plugin = plugin;
        this.settings = settings;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onKick(PlayerKickEvent event) {
        if (!settings.isVulcanAutoBanEnabled()) {
            return;
        }

        String reason = event.getReason() == null ? "" : event.getReason();
        String mustContain = settings.vulcanReasonContains();
        if (mustContain == null || mustContain.isBlank()) {
            return;
        }

        if (!reason.toLowerCase().contains(mustContain.toLowerCase())) {
            return;
        }

        UUID uuid = event.getPlayer().getUniqueId();
        int current = vulcanKickCounts.merge(uuid, 1, Integer::sum);
        int maxKicks = settings.vulcanMaxKicks();

        if (current < maxKicks) {
            return;
        }

        vulcanKickCounts.remove(uuid);

        String playerName = event.getPlayer().getName();
        String duration = settings.vulcanTempbanDuration();

        String broadcast = settings.vulcanBroadcastMessage()
                .replace("%player%", playerName)
                .replace("%max_kicks%", String.valueOf(maxKicks))
                .replace("%duration%", duration);
        Bukkit.broadcastMessage(ColorUtil.colorize(broadcast));

        String cmd = settings.vulcanTempbanCommand()
                .replace("%player%", playerName)
                .replace("%max_kicks%", String.valueOf(maxKicks))
                .replace("%duration%", duration);
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);

        plugin.getLogger().info("Vulcan AutoBan ausgelöst für " + playerName + " nach " + maxKicks + " Kicks.");
    }
}
