package de.luxsim.nexosSMPDe.feature.chat.listener;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.storage.PlayerModerationStorage;
import de.luxsim.nexosSMPDe.util.ColorUtil;
import de.luxsim.nexosSMPDe.util.PlaceholderUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

public final class ChatFormatListener implements Listener {

    private final NexosSMPDe plugin;

    public ChatFormatListener(NexosSMPDe plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        PlayerModerationStorage storage = plugin.getPlayerModerationStorage();
        PluginSettings settings = plugin.getSettings();
        if (storage.isMuted(player.getUniqueId())) {
            return;
        }

        event.setCancelled(true);

        String msg = event.getMessage();
        if (player.hasPermission(settings.chatColorPermission())) {
            msg = ColorUtil.colorize(msg);
        }

        String prefix = plugin.getVaultHook().getChatPrefix(player).trim();
        String spacedPrefix = prefix.isBlank() ? "" : prefix + " ";

        String format = plugin.getAdutyService().isOnDuty(player.getUniqueId())
                ? settings.adutyChatFormat()
                : settings.chatFormat();

        String line = ColorUtil.colorize(format
                .replace("%prefix%", spacedPrefix)
                .replace("%player%", player.getName())
                .replace("%message%", msg));
        line = PlaceholderUtil.apply(player, line);

        Bukkit.getServer().broadcastMessage(line);
        Bukkit.getConsoleSender().sendMessage(line);
    }
}
