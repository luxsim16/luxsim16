package de.luxsim.nexosSMPDe.feature.automessage;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import de.luxsim.nexosSMPDe.feature.keyall.KeyallState;
import de.luxsim.nexosSMPDe.util.ColorUtil;
import de.luxsim.nexosSMPDe.util.PlaceholderUtil;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class AutoMessageService {

    private final NexosSMPDe plugin;
    private final List<BukkitTask> tasks = new ArrayList<>();

    public AutoMessageService(NexosSMPDe plugin) {
        this.plugin = plugin;
    }

    public void start() {
        if (!plugin.getConfig().getBoolean("features.auto-message.enabled", true)) {
            return;
        }

        ConfigurationSection section = plugin.getConfig().getConfigurationSection("features.auto-message.messages");
        if (section == null) {
            return;
        }

        for (String key : section.getKeys(false)) {
            ConfigurationSection entry = section.getConfigurationSection(key);
            if (entry == null || !entry.getBoolean("enabled", true)) {
                continue;
            }

            long intervalMinutes = Math.max(1L, entry.getLong("interval-minutes", 5L));
            long ticks = intervalMinutes * 60L * 20L;
            BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> sendEntry(entry), ticks, ticks);
            tasks.add(task);
        }

        plugin.getLogger().info("AutoMessage aktiviert mit " + tasks.size() + " Zeitplan-Einträgen.");
    }

    public void stop() {
        for (BukkitTask task : tasks) {
            task.cancel();
        }
        tasks.clear();
    }

    private void sendEntry(ConfigurationSection entry) {
        boolean soundEnabled = entry.getBoolean("sound.enabled", false);
        String soundName = entry.getString("sound.type", "ENTITY_EXPERIENCE_ORB_PICKUP");
        float volume = (float) entry.getDouble("sound.volume", 1.0);
        float pitch = (float) entry.getDouble("sound.pitch", 1.0);

        boolean titleEnabled = entry.getBoolean("title.enabled", false);
        String title = entry.getString("title.title", "");
        String subtitle = entry.getString("title.subtitle", "");
        int fadeIn = entry.getInt("title.fade-in", 10);
        int stay = entry.getInt("title.stay", 40);
        int fadeOut = entry.getInt("title.fade-out", 20);

        boolean actionbarEnabled = entry.getBoolean("actionbar.enabled", false);
        String actionbar = entry.getString("actionbar.content", "");

        Sound sound = null;
        if (soundEnabled) {
            try {
                sound = Sound.valueOf(soundName.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                sound = Sound.ENTITY_EXPERIENCE_ORB_PICKUP;
            }
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            for (String line : entry.getStringList("chat-lines")) {
                player.sendMessage(PlaceholderUtil.apply(player, applyPlaceholders(ColorUtil.colorize(line))));
            }

            if (soundEnabled && sound != null) {
                player.playSound(player.getLocation(), sound, volume, pitch);
            }

            if (titleEnabled) {
                String parsedTitle = PlaceholderUtil.apply(player, applyPlaceholders(ColorUtil.colorize(title)));
                String parsedSub = PlaceholderUtil.apply(player, applyPlaceholders(ColorUtil.colorize(subtitle)));
                if (parsedSub.isBlank()) {
                    player.sendTitle(parsedTitle, "", fadeIn, stay, fadeOut);
                } else {
                    player.sendTitle(parsedTitle, parsedSub, fadeIn, stay, fadeOut);
                }
            }

            if (actionbarEnabled) {
                player.sendActionBar(PlaceholderUtil.apply(player, applyPlaceholders(ColorUtil.colorize(actionbar))));
            }
        }
    }

    private String applyPlaceholders(String text) {
        return text
                .replace("%discord_link%", plugin.getConfig().getString("features.discord.link", "https://discord.gg/example"))
                .replace("%keyall_formatted%", KeyallState.formattedRemaining())
                .replace("%next_keyall_formatted%", KeyallState.formattedRemaining())
                .replace("%keyall_seconds%", String.valueOf(KeyallState.secondsUntilNextRun()))
                .replace("%next_keyall_seconds%", String.valueOf(KeyallState.secondsUntilNextRun()));
    }
}
