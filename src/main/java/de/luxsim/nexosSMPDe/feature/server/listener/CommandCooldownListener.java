package de.luxsim.nexosSMPDe.feature.server.listener;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.message.MessageService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class CommandCooldownListener implements Listener {

    private final NexosSMPDe plugin;
    private final PluginSettings settings;
    private final MessageService messages;
    private final Map<UUID, Map<String, Long>> lastUse = new HashMap<>();

    public CommandCooldownListener(NexosSMPDe plugin, PluginSettings settings, MessageService messages) {
        this.plugin = plugin;
        this.settings = settings;
        this.messages = messages;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();

        String raw = event.getMessage();
        String noSlash = raw.startsWith("/") ? raw.substring(1) : raw;
        String base = noSlash.split(" ")[0].toLowerCase(Locale.ROOT);

        if (!settings.isCommandEnabled(base)) {
            event.setCancelled(true);
            player.sendMessage(messages.withPrefix("global.command-disabled", settings)
                    .replace("%command%", base));
            return;
        }

        int minutes = settings.commandCooldownMinutes(base);
        if (minutes <= 0) {
            return;
        }

        long now = System.currentTimeMillis();
        long requiredMillis = minutes * 60L * 1000L;

        Map<String, Long> playerMap = lastUse.computeIfAbsent(player.getUniqueId(), k -> new HashMap<>());
        long last = playerMap.getOrDefault(base, 0L);

        if (now - last < requiredMillis) {
            long remain = (requiredMillis - (now - last)) / 1000L;
            event.setCancelled(true);
            player.sendMessage(messages.withPrefix("global.command-cooldown", settings)
                    .replace("%command%", base)
                    .replace("%seconds%", String.valueOf(remain))
                    .replace("%minutes%", String.valueOf(minutes)));
            return;
        }

        playerMap.put(base, now);
    }
}
