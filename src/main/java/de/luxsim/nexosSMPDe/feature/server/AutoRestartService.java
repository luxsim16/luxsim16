package de.luxsim.nexosSMPDe.feature.server;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeParseException;
import java.util.HashSet;
import java.util.Set;

public final class AutoRestartService {

    private final NexosSMPDe plugin;
    private BukkitTask task;
    private ZonedDateTime nextRestartAt;
    private final Set<Long> announcedSeconds = new HashSet<>();

    public AutoRestartService(NexosSMPDe plugin) {
        this.plugin = plugin;
    }

    public void start() {
        if (!cfg().getBoolean("features.auto-restart.enabled", true)) {
            return;
        }

        this.nextRestartAt = computeNextRestartAt();
        this.announcedSeconds.clear();

        this.task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
        plugin.getLogger().info("Auto-Restart aktiviert. Nächster Restart um " + nextRestartAt.toLocalTime());
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    private void tick() {
        long remaining = Duration.between(ZonedDateTime.now(), nextRestartAt).getSeconds();

        if (remaining <= 0) {
            announcedSeconds.clear();
            String command = cfg().getString("features.auto-restart.command", "stop");
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
            this.nextRestartAt = computeNextRestartAt();
            return;
        }

        if (remaining == 3600 || remaining == 1800 || remaining == 600) {
            announceMilestone(remaining);
        }

        if (remaining <= 3 && remaining >= 1) {
            announceFinalCountdown((int) remaining);
        }
    }

    private void announceMilestone(long remaining) {
        if (!announcedSeconds.add(remaining)) {
            return;
        }

        String formatted = formatDuration(remaining);
        dispatchBroadcast("chat", "Server restartet in " + formatted + ".");

        if (remaining <= 600) {
            dispatchBroadcast("title", "Restart in " + formatted);
        }
    }

    private void announceFinalCountdown(int seconds) {
        if (!announcedSeconds.add((long) seconds)) {
            return;
        }

        dispatchBroadcast("chat", "Server restartet in " + seconds + "...");
        dispatchBroadcast("title", "Restart in " + seconds + "...");

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.0f);
        }
    }

    private ZonedDateTime computeNextRestartAt() {
        ZonedDateTime now = ZonedDateTime.now();
        String rawTime = cfg().getString("features.auto-restart.time", "01:00");

        LocalTime restartTime;
        try {
            restartTime = LocalTime.parse(rawTime);
        } catch (DateTimeParseException ignored) {
            restartTime = LocalTime.of(1, 0);
        }

        ZonedDateTime candidate = now.withHour(restartTime.getHour())
                .withMinute(restartTime.getMinute())
                .withSecond(0)
                .withNano(0);

        if (!candidate.isAfter(now)) {
            candidate = candidate.plusDays(1);
        }

        return candidate;
    }


    private void dispatchBroadcast(String mode, String message) {
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "broadcast " + mode + " " + message);
    }

    private String formatDuration(long seconds) {
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs = seconds % 60;

        if (hours > 0) {
            return hours + "h" + (minutes > 0 ? " " + minutes + "m" : "");
        }
        if (minutes > 0) {
            return minutes + "m" + (secs > 0 ? " " + secs + "s" : "");
        }
        return secs + "s";
    }

    private FileConfiguration cfg() {
        return plugin.getConfig();
    }
}
