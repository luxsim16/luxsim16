package de.luxsim.nexosSMPDe.storage;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

public final class PlayerPointsStorage {

    private final NexosSMPDe plugin;
    private FileConfiguration data;
    private File file;

    public PlayerPointsStorage(NexosSMPDe plugin) {
        this.plugin = plugin;
    }

    public void load() {
        if (!plugin.getDataFolder().exists()) {
            //noinspection ResultOfMethodCallIgnored
            plugin.getDataFolder().mkdirs();
        }

        this.file = new File(plugin.getDataFolder(), "player-points.yml");
        if (!file.exists()) {
            try {
                //noinspection ResultOfMethodCallIgnored
                file.createNewFile();
            } catch (Exception ex) {
                plugin.getLogger().warning("Konnte player-points.yml nicht erstellen: " + ex.getMessage());
            }
        }

        this.data = YamlConfiguration.loadConfiguration(file);
    }

    public int getPoints(OfflinePlayer player) {
        return getPoints(player.getUniqueId());
    }

    public int getPoints(UUID uuid) {
        return data.getInt("points." + uuid, 0);
    }

    public void setPoints(UUID uuid, int amount) {
        data.set("points." + uuid, Math.max(0, amount));
        save();
    }

    public void addPoints(UUID uuid, int amount) {
        setPoints(uuid, getPoints(uuid) + Math.max(0, amount));
    }

    public boolean takePoints(UUID uuid, int amount) {
        int safeAmount = Math.max(0, amount);
        int current = getPoints(uuid);
        if (current < safeAmount) {
            return false;
        }

        setPoints(uuid, current - safeAmount);
        return true;
    }

    private void save() {
        try {
            data.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("Konnte player-points.yml nicht speichern: " + ex.getMessage());
        }
    }
}
