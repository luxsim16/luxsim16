package de.luxsim.nexosSMPDe.feature.support;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AdutyService {

    private static final String TEAM_NAME = "nexossmp_aduty";

    private final Set<UUID> onDuty = ConcurrentHashMap.newKeySet();

    public AdutyService(NexosSMPDe plugin) {
    }

    public boolean enable(UUID uuid) {
        boolean changed = onDuty.add(uuid);
        Player player = Bukkit.getPlayer(uuid);
        if (player != null) {
            applyVisualState(player, true);
        }
        return changed;
    }

    public boolean disable(UUID uuid) {
        boolean changed = onDuty.remove(uuid);
        Player player = Bukkit.getPlayer(uuid);
        if (player != null) {
            applyVisualState(player, false);
        }
        return changed;
    }

    public boolean isOnDuty(UUID uuid) {
        return onDuty.contains(uuid);
    }

    public void refreshVisualState(Player player) {
        applyVisualState(player, isOnDuty(player.getUniqueId()));
    }

    private void applyVisualState(Player player, boolean enabled) {
        player.setGlowing(enabled);
        if (enabled) {
            Component redName = Component.text(player.getName(), NamedTextColor.RED);
            player.displayName(redName);
            player.playerListName(redName);
            player.customName(redName);
            player.setCustomNameVisible(true);
        } else {
            player.displayName(Component.text(player.getName()));
            player.playerListName(null);
            player.customName(null);
            player.setCustomNameVisible(false);
        }

        for (Player viewer : Bukkit.getOnlinePlayers()) {
            Scoreboard scoreboard = viewer.getScoreboard();
            if (scoreboard == null) {
                continue;
            }

            Team team = scoreboard.getTeam(TEAM_NAME);
            if (team == null) {
                team = scoreboard.registerNewTeam(TEAM_NAME);
            }
            team.color(NamedTextColor.RED);

            for (Team other : scoreboard.getTeams()) {
                if (other.getName().equals(TEAM_NAME)) {
                    continue;
                }
                if (other.hasEntry(player.getName())) {
                    other.removeEntry(player.getName());
                }
            }

            if (enabled) {
                team.addEntry(player.getName());
            } else {
                team.removeEntry(player.getName());
            }
        }
    }
}
