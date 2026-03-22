package de.luxsim.nexosSMPDe.message;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.util.ColorUtil;
import de.luxsim.nexosSMPDe.util.PlaceholderUtil;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.List;
import java.util.stream.Collectors;

public final class MessageService {

    private final NexosSMPDe plugin;
    private FileConfiguration messages;

    public MessageService(NexosSMPDe plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        if (!plugin.getDataFolder().exists()) {
            //noinspection ResultOfMethodCallIgnored
            plugin.getDataFolder().mkdirs();
        }

        File file = new File(plugin.getDataFolder(), "message.yml");
        if (!file.exists()) {
            plugin.saveResource("message.yml", false);
        }

        messages = YamlConfiguration.loadConfiguration(file);
    }

    public String get(String path) {
        String raw = messages.getString(path, "");
        return ColorUtil.colorize(PlaceholderUtil.applyGlobal(raw));
    }

    public String get(String path, OfflinePlayer player) {
        String raw = messages.getString(path, "");
        return ColorUtil.colorize(PlaceholderUtil.apply(player, raw));
    }

    public List<String> getStringList(String path) {
        return messages.getStringList(path)
                .stream()
                .map(PlaceholderUtil::applyGlobal)
                .map(ColorUtil::colorize)
                .collect(Collectors.toList());
    }

    public String withPrefix(String path, PluginSettings settings) {
        return ColorUtil.colorize(settings.prefix()) + get(path);
    }

    public String withPrefix(String path, PluginSettings settings, Player player) {
        return ColorUtil.colorize(PlaceholderUtil.apply(player, settings.prefix())) + get(path, player);
    }
}
