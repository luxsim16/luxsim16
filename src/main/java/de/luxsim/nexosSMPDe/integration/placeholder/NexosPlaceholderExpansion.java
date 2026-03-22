package de.luxsim.nexosSMPDe.integration.placeholder;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import de.luxsim.nexosSMPDe.feature.keyall.KeyallState;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

public final class NexosPlaceholderExpansion extends PlaceholderExpansion {

    private final NexosSMPDe plugin;

    public NexosPlaceholderExpansion(NexosSMPDe plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getIdentifier() {
        return "nexossmp";
    }

    @Override
    public String getAuthor() {
        return "Luxsim";
    }

    @Override
    public String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        if (params.equalsIgnoreCase("next_keyall_formatted") || params.equalsIgnoreCase("keyall_formatted")) {
            return KeyallState.formattedRemaining();
        }
        if (params.equalsIgnoreCase("next_keyall_seconds") || params.equalsIgnoreCase("keyall_seconds")) {
            return String.valueOf(KeyallState.secondsUntilNextRun());
        }
        return "";
    }
}
