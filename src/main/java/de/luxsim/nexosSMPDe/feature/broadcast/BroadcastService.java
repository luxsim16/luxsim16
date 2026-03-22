package de.luxsim.nexosSMPDe.feature.broadcast;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.message.MessageService;
import de.luxsim.nexosSMPDe.util.ColorUtil;
import de.luxsim.nexosSMPDe.util.PlaceholderUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

public final class BroadcastService {

    private final NexosSMPDe plugin;
    private final PluginSettings settings;
    private final MessageService messages;

    public BroadcastService(NexosSMPDe plugin, PluginSettings settings, MessageService messages) {
        this.plugin = plugin;
        this.settings = settings;
        this.messages = messages;
    }

    public void broadcast(BroadcastRequest request) {
        String coloredMessage = ColorUtil.colorize(request.message());

        switch (request.mode()) {
            case CHAT -> sendChat(coloredMessage, request.announcer());
            case TITLE -> sendTitle(coloredMessage);
            case ACTIONBAR -> sendActionbar(coloredMessage);
        }

        playSound();
        plugin.getLogger().info("Broadcast (" + request.mode().getInput() + ") von " + request.announcer() + ": " + request.message());
    }

    private void sendChat(String message, String announcer) {
        String topLine = messages.get("broadcast.chat.design.top-line");
        String bottomLine = messages.get("broadcast.chat.design.bottom-line");

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendMessage(PlaceholderUtil.apply(player, topLine));
            player.sendMessage(PlaceholderUtil.apply(player, format(messages.get("broadcast.chat.main"), message, announcer)));
            player.sendMessage(PlaceholderUtil.apply(player, format(messages.get("broadcast.chat.announcer"), message, announcer)));
            player.sendMessage(PlaceholderUtil.apply(player, bottomLine));
        }
        Bukkit.getConsoleSender().sendMessage(topLine);
        Bukkit.getConsoleSender().sendMessage(format(messages.get("broadcast.chat.main"), message, announcer));
        Bukkit.getConsoleSender().sendMessage(format(messages.get("broadcast.chat.announcer"), message, announcer));
        Bukkit.getConsoleSender().sendMessage(bottomLine);
    }

    private void sendTitle(String message) {
        String title = messages.get("broadcast.title.title");
        String subtitle = format(messages.get("broadcast.title.subtitle"), message, "");

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendTitle(
                    PlaceholderUtil.apply(player, title),
                    PlaceholderUtil.apply(player, subtitle),
                    settings.titleFadeIn(),
                    settings.titleStay(),
                    settings.titleFadeOut()
            );
        }
    }

    private void sendActionbar(String message) {
        String raw = format(messages.get("broadcast.actionbar.content"), message, "");

        for (Player player : Bukkit.getOnlinePlayers()) {
            Component component = LegacyComponentSerializer.legacySection()
                    .deserialize(PlaceholderUtil.apply(player, raw));
            player.sendActionBar(component);
        }
    }

    private void playSound() {
        if (!settings.isSoundEnabled()) {
            return;
        }

        Sound sound;
        try {
            sound = Sound.valueOf(settings.soundName().toUpperCase());
        } catch (IllegalArgumentException ex) {
            plugin.getLogger().warning("Ungültiger Sound in config.yml: " + settings.soundName() + " (nutze ENTITY_EXPERIENCE_ORB_PICKUP)");
            sound = Sound.ENTITY_EXPERIENCE_ORB_PICKUP;
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.playSound(player.getLocation(), sound, settings.soundVolume(), settings.soundPitch());
        }
    }

    private String format(String template, String message, String announcer) {
        return template
                .replace("{message}", message)
                .replace("{announcer}", announcer);
    }
}
