package de.luxsim.nexosSMPDe.feature.tablist;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import de.luxsim.nexosSMPDe.feature.keyall.KeyallState;
import de.luxsim.nexosSMPDe.util.ColorUtil;
import de.luxsim.nexosSMPDe.util.PlaceholderUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.List;
import java.util.stream.Collectors;

public final class TablistService {

    private final NexosSMPDe plugin;
    private BukkitTask task;

    public TablistService(NexosSMPDe plugin) {
        this.plugin = plugin;
    }

    public void start() {
        if (!plugin.getConfig().getBoolean("features.tablist.enabled", true)) {
            return;
        }

        long intervalTicks = Math.max(1, plugin.getConfig().getLong("features.tablist.update-seconds", 2)) * 20L;
        this.task = Bukkit.getScheduler().runTaskTimer(plugin, this::updateAll, 20L, intervalTicks);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    private void updateAll() {
        int online = Bukkit.getOnlinePlayers().size();
        for (Player player : Bukkit.getOnlinePlayers()) {
            String header = String.join("\n", toColoredList("features.tablist.header", online, player));
            String footer = String.join("\n", toColoredList("features.tablist.footer", online, player));
            player.setPlayerListHeaderFooter(header, footer);
        }
    }

    private List<String> toColoredList(String path, int online, Player player) {
        return plugin.getConfig().getStringList(path).stream()
                .map(ColorUtil::colorize)
                .map(line -> line.replace("%online_count%", String.valueOf(online)))
                .map(line -> line.replace("%keyall_seconds%", String.valueOf(KeyallState.secondsUntilNextRun())))
                .map(line -> line.replace("%next_keyall_seconds%", String.valueOf(KeyallState.secondsUntilNextRun())))
                .map(line -> line.replace("%keyall_formatted%", KeyallState.formattedRemaining()))
                .map(line -> line.replace("%next_keyall_formatted%", KeyallState.formattedRemaining()))
                .map(line -> PlaceholderUtil.apply(player, line))
                .collect(Collectors.toList());
    }
}
