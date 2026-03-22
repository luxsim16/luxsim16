package de.luxsim.nexosSMPDe.feature.keyall;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import de.luxsim.nexosSMPDe.util.ColorUtil;
import de.luxsim.nexosSMPDe.util.PlaceholderUtil;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.List;

public final class KeyallService {

    private final NexosSMPDe plugin;
    private BukkitTask task;
    private long nextRunAt = -1L;

    public KeyallService(NexosSMPDe plugin) {
        this.plugin = plugin;
    }

    public void start() {
        if (!isEnabled()) {
            return;
        }

        long now = System.currentTimeMillis();
        this.nextRunAt = now + (intervalMinutes() * 60L * 1000L);
        KeyallState.update(this.nextRunAt, intervalMinutes());

        this.task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            long current = System.currentTimeMillis();
            if (current >= nextRunAt) {
                executeKeyall(current);
            } else {
                KeyallState.update(this.nextRunAt, intervalMinutes());
            }
        }, 20L, 20L);

        plugin.getLogger().info("Keyall Scheduler aktiviert (alle " + intervalMinutes() + " Minuten). Nächster Lauf in " + intervalMinutes() + " Minuten.");
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        KeyallState.update(-1L, intervalMinutes());
    }

    private void executeKeyall(long now) {
        List<String> commands = cfg().getStringList("features.keyall.commands");
        if (commands.isEmpty()) {
            plugin.getLogger().warning("Keyall ist aktiviert, aber es sind keine Commands in config.yml gesetzt.");
            this.nextRunAt = now + (intervalMinutes() * 60L * 1000L);
            KeyallState.update(this.nextRunAt, intervalMinutes());
            return;
        }

        int onlineCount = Bukkit.getOnlinePlayers().size();

        for (Player target : Bukkit.getOnlinePlayers()) {
            for (String rawCommand : commands) {
                String parsedCommand = applyPlaceholders(rawCommand, target, onlineCount);
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), parsedCommand);
            }

            if (cfg().getBoolean("features.keyall.title.enabled", true)) {
                target.sendTitle(
                        PlaceholderUtil.apply(target, ColorUtil.colorize(applyPlaceholders(cfg().getString("features.keyall.title.title", "&6&lKEYALL"), target, onlineCount))),
                        PlaceholderUtil.apply(target, ColorUtil.colorize(applyPlaceholders(cfg().getString("features.keyall.title.subtitle", "&eDu hast einen Key erhalten!"), target, onlineCount))),
                        cfg().getInt("features.keyall.title.fade-in", 10),
                        cfg().getInt("features.keyall.title.stay", 50),
                        cfg().getInt("features.keyall.title.fade-out", 20)
                );
            }
        }

        if (cfg().getBoolean("features.keyall.broadcast-message.enabled", true)) {
            for (String line : cfg().getStringList("features.keyall.broadcast-message.lines")) {
                String colored = applyGlobalPlaceholders(ColorUtil.colorize(line), onlineCount);
                for (Player player : Bukkit.getOnlinePlayers()) {
                    player.sendMessage(PlaceholderUtil.apply(player, colored));
                }
                Bukkit.getConsoleSender().sendMessage(colored);
            }
        }

        this.nextRunAt = now + (intervalMinutes() * 60L * 1000L);
        KeyallState.update(this.nextRunAt, intervalMinutes());
    }

    private String applyPlaceholders(String input, Player player, int onlineCount) {
        return PlaceholderUtil.apply(player, input
                .replace("%player%", player.getName())
                .replace("%online_count%", String.valueOf(onlineCount))
                .replace("%interval_minutes%", String.valueOf(intervalMinutes()))
                .replace("%keyall_seconds%", String.valueOf(secondsUntilNextKeyall()))
                .replace("%next_keyall_seconds%", String.valueOf(secondsUntilNextKeyall()))
                .replace("%keyall_formatted%", formatRemaining())
                .replace("%next_keyall_formatted%", formatRemaining()));
    }

    private String applyGlobalPlaceholders(String input, int onlineCount) {
        return input
                .replace("%online_count%", String.valueOf(onlineCount))
                .replace("%interval_minutes%", String.valueOf(intervalMinutes()))
                .replace("%keyall_seconds%", String.valueOf(secondsUntilNextKeyall()))
                .replace("%next_keyall_seconds%", String.valueOf(secondsUntilNextKeyall()))
                .replace("%keyall_formatted%", formatRemaining())
                .replace("%next_keyall_formatted%", formatRemaining());
    }

    private boolean isEnabled() {
        return cfg().getBoolean("features.keyall.enabled", false);
    }

    private int intervalMinutes() {
        return Math.max(1, cfg().getInt("features.keyall.interval-minutes", 45));
    }

    private long secondsUntilNextKeyall() {
        if (nextRunAt <= 0L) {
            return intervalMinutes() * 60L;
        }
        return Math.max(0L, (nextRunAt - System.currentTimeMillis()) / 1000L);
    }

    private String formatRemaining() {
        return KeyallState.formattedRemaining();
    }

    private FileConfiguration cfg() {
        return plugin.getConfig();
    }
}
