package de.luxsim.nexosSMPDe.feature.player.joinquit;

import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.message.MessageService;
import org.bukkit.entity.Player;

public final class JoinQuitService {

    private final PluginSettings settings;
    private final MessageService messages;

    public JoinQuitService(PluginSettings settings, MessageService messages) {
        this.settings = settings;
        this.messages = messages;
    }

    public String createJoinMessage(Player player) {
        if (!settings.isJoinQuitFeatureEnabled() || !settings.isJoinMessageEnabled()) {
            return null;
        }

        return messages.withPrefix("join-quit.join", settings, player)
                .replace("%player%", player.getName());
    }

    public String createQuitMessage(Player player) {
        if (!settings.isJoinQuitFeatureEnabled() || !settings.isQuitMessageEnabled()) {
            return null;
        }

        return messages.withPrefix("join-quit.quit", settings, player)
                .replace("%player%", player.getName());
    }
}
