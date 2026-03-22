package de.luxsim.nexosSMPDe.feature.moderation.listener;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.message.MessageService;
import de.luxsim.nexosSMPDe.storage.PlayerModerationStorage;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public final class MutedChatListener implements Listener {

    private final NexosSMPDe plugin;
    private final PluginSettings settings;
    private final MessageService messages;

    public MutedChatListener(NexosSMPDe plugin, PluginSettings settings, MessageService messages) {
        this.plugin = plugin;
        this.settings = settings;
        this.messages = messages;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onLegacyChat(AsyncPlayerChatEvent event) {
        handleChatMessage(event.getPlayer(), event.getMessage(), event::setCancelled);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPaperChat(AsyncChatEvent event) {
        String plain = PlainTextComponentSerializer.plainText().serialize(event.message());
        handleChatMessage(event.getPlayer(), plain, event::setCancelled);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        if (!settings.isMuteFeatureEnabled()) {
            return;
        }

        Player player = event.getPlayer();
        PlayerModerationStorage storage = plugin.getPlayerModerationStorage();
        if (!isPlayerMuted(player, storage)) {
            return;
        }

        String raw = event.getMessage();
        String withoutSlash = raw.startsWith("/") ? raw.substring(1) : raw;
        String base = withoutSlash.split(" ")[0].toLowerCase(Locale.ROOT);

        if (base.equals(settings.mutedHelpCommandName().toLowerCase(Locale.ROOT))) {
            return;
        }

        List<String> blocked = settings.mutedBlockedCommands();
        boolean denied = blocked.stream()
                .map(s -> s.toLowerCase(Locale.ROOT))
                .anyMatch(s -> s.equals(base));

        if (denied) {
            event.setCancelled(true);
            player.sendMessage(messages.withPrefix("moderation.mute.command-blocked", settings)
                    .replace("%reason%", storage.getMuteReason(player.getUniqueId()))
                    .replace("%help_command%", settings.mutedHelpCommandName())
                    .replace("%remaining%", formatRemaining(storage.getMuteUntil(player.getUniqueId()))));
        }
    }

    private void handleChatMessage(Player player, String rawMessage, java.util.function.Consumer<Boolean> cancelSetter) {
        if (!settings.isMuteFeatureEnabled()) {
            return;
        }

        PlayerModerationStorage storage = plugin.getPlayerModerationStorage();
        if (isPlayerMuted(player, storage)) {
            cancelSetter.accept(true);
            player.sendMessage(messages.withPrefix("moderation.mute.chat-blocked", settings)
                    .replace("%reason%", storage.getMuteReason(player.getUniqueId()))
                    .replace("%help_command%", settings.mutedHelpCommandName())
                    .replace("%remaining%", formatRemaining(storage.getMuteUntil(player.getUniqueId()))));
            return;
        }

        if (!settings.isMuteAutoFilterEnabled()) {
            return;
        }

        String normalized = normalize(rawMessage);
        if (isWhitelistedMessage(normalized) || !containsBlockedWord(normalized, settings.muteAutoFilterWords())) {
            return;
        }

        long until = System.currentTimeMillis() + settings.muteAutoFilterDurationMillis();
        storage.setMuted(player.getUniqueId(), true, "Beleidigung", "AutoMod", until);
        cancelSetter.accept(true);
        player.sendMessage(messages.withPrefix("moderation.mute.auto-muted", settings)
                .replace("%remaining%", formatRemaining(until))
                .replace("%help_command%", settings.mutedHelpCommandName()));
        notifyStaffAutoMute(player, rawMessage, until);
    }

    private boolean isWhitelistedMessage(String normalizedMessage) {
        for (String allowed : settings.muteAutoFilterWhitelistContains()) {
            String normalizedAllowed = normalize(allowed);
            if (!normalizedAllowed.isBlank() && normalizedMessage.contains(normalizedAllowed)) {
                return true;
            }
        }
        return false;
    }

    private boolean containsBlockedWord(String normalizedMessage, List<String> configuredWords) {
        Set<String> tokens = Set.of(normalizedMessage.split("\\s+"));
        for (String configured : configuredWords) {
            String word = normalize(configured).trim();
            if (word.isBlank()) {
                continue;
            }
            if (tokens.contains(word)) {
                return true;
            }
        }
        return false;
    }

    private void notifyStaffAutoMute(Player mutedPlayer, String originalMessage, long until) {
        String staffMessage = messages.withPrefix("moderation.mute.auto-muted-staff", settings)
                .replace("%player%", mutedPlayer.getName())
                .replace("%message%", originalMessage)
                .replace("%remaining%", formatRemaining(until));

        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.isOp() && settings.isMutedStaffOpCanReceive()) {
                online.sendMessage(staffMessage);
                continue;
            }
            if (online.hasPermission(settings.mutedStaffReceivePermission())) {
                online.sendMessage(staffMessage);
            }
        }
    }

    private boolean isPlayerMuted(Player player, PlayerModerationStorage storage) {
        UUID uuid = player.getUniqueId();
        if (!storage.isMuted(uuid)) {
            return false;
        }

        long until = storage.getMuteUntil(uuid);
        if (until > 0L && System.currentTimeMillis() > until) {
            storage.setMuted(uuid, false, null, "System", 0L);
            player.sendMessage(messages.withPrefix("moderation.mute.you-are-unmuted", settings));
            return false;
        }

        return true;
    }

    private String normalize(String input) {
        return input.toLowerCase(Locale.ROOT)
                .replace("0", "o")
                .replace("1", "i")
                .replace("3", "e")
                .replace("4", "a")
                .replace("5", "s")
                .replace("7", "t")
                .replaceAll("[^a-zäöüß ]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private String formatRemaining(long until) {
        if (until <= 0L) {
            return "unbekannt";
        }
        long sec = Math.max(0L, (until - System.currentTimeMillis()) / 1000L);
        long d = sec / 86400L;
        sec %= 86400L;
        long h = sec / 3600L;
        sec %= 3600L;
        long m = sec / 60L;
        long s = sec % 60L;

        return (d > 0 ? d + "d " : "")
                + (h > 0 ? h + "h " : "")
                + (m > 0 ? m + "m " : "")
                + s + "s";
    }
}
