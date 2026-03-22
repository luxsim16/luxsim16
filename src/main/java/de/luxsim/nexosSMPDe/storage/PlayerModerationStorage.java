package de.luxsim.nexosSMPDe.storage;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import de.luxsim.nexosSMPDe.feature.moderation.model.BanEntry;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

public final class PlayerModerationStorage {

    private final NexosSMPDe plugin;
    private FileConfiguration data;
    private File file;

    public PlayerModerationStorage(NexosSMPDe plugin) {
        this.plugin = plugin;
    }

    public void load() {
        if (!plugin.getDataFolder().exists()) {
            //noinspection ResultOfMethodCallIgnored
            plugin.getDataFolder().mkdirs();
        }

        this.file = new File(plugin.getDataFolder(), "player-moderation.yml");
        if (!file.exists()) {
            try {
                //noinspection ResultOfMethodCallIgnored
                file.createNewFile();
            } catch (Exception ex) {
                plugin.getLogger().warning("Konnte player-moderation.yml nicht erstellen: " + ex.getMessage());
            }
        }

        this.data = YamlConfiguration.loadConfiguration(file);
    }

    public int getBanCount(OfflinePlayer player) {
        return data.getInt("players." + player.getUniqueId() + ".ban-count", 0);
    }

    public boolean isCurrentlyBanned(OfflinePlayer player) {
        return isCurrentlyBanned(player.getUniqueId());
    }

    public boolean isCurrentlyBanned(UUID playerUuid) {
        if (!data.getBoolean("players." + playerUuid + ".ban.active", false)) {
            return false;
        }

        long until = getBanUntil(playerUuid);
        if (until > 0L && System.currentTimeMillis() > until) {
            setBanned(playerUuid, false, null, "System", 0L);
            return false;
        }

        return true;
    }

    public void setBanned(UUID playerUuid, boolean banned, String reason, String actor, long banUntil) {
        String path = "players." + playerUuid;
        data.set(path + ".ban.active", banned);

        if (banned) {
            data.set(path + ".ban.reason", reason == null || reason.isBlank() ? "Kein Grund" : reason);
            data.set(path + ".ban.by", actor == null ? "System" : actor);
            data.set(path + ".ban.at", System.currentTimeMillis());
            data.set(path + ".ban.until", Math.max(0L, banUntil));
            data.set(path + ".ban-count", data.getInt(path + ".ban-count", 0) + 1);
        } else {
            data.set(path + ".ban.active", false);
            data.set(path + ".ban.unbanned-at", System.currentTimeMillis());
            data.set(path + ".ban.unbanned-by", actor == null ? "System" : actor);
        }

        save();
    }

    public void setLastKnownIp(UUID playerUuid, String ipAddress) {
        if (ipAddress == null || ipAddress.isBlank()) {
            return;
        }
        data.set("players." + playerUuid + ".last-ip", ipAddress.toLowerCase(Locale.ROOT));
        save();
    }

    public Optional<ActiveBanMatch> findActiveBanByIp(String ipAddress, UUID excludedUuid) {
        if (ipAddress == null || ipAddress.isBlank()) {
            return Optional.empty();
        }

        String searchedIp = ipAddress.toLowerCase(Locale.ROOT);
        ConfigurationSection section = data.getConfigurationSection("players");
        if (section == null) {
            return Optional.empty();
        }

        for (String key : section.getKeys(false)) {
            try {
                UUID candidateUuid = UUID.fromString(key);
                if (candidateUuid.equals(excludedUuid)) {
                    continue;
                }

                String candidateIp = data.getString("players." + key + ".last-ip", "").toLowerCase(Locale.ROOT);
                if (!candidateIp.equals(searchedIp)) {
                    continue;
                }

                if (!isCurrentlyBanned(candidateUuid)) {
                    continue;
                }

                OfflinePlayer offline = plugin.getServer().getOfflinePlayer(candidateUuid);
                String playerName = offline.getName() != null ? offline.getName() : candidateUuid.toString();
                return Optional.of(new ActiveBanMatch(candidateUuid, playerName));
            } catch (IllegalArgumentException ignored) {
            }
        }

        return Optional.empty();
    }


    public Optional<IpMatch> findAnyKnownPlayerByIp(String ipAddress, UUID excludedUuid) {
        if (ipAddress == null || ipAddress.isBlank()) {
            return Optional.empty();
        }

        String searchedIp = ipAddress.toLowerCase(Locale.ROOT);
        ConfigurationSection section = data.getConfigurationSection("players");
        if (section == null) {
            return Optional.empty();
        }

        for (String key : section.getKeys(false)) {
            try {
                UUID candidateUuid = UUID.fromString(key);
                if (candidateUuid.equals(excludedUuid)) {
                    continue;
                }
                String candidateIp = data.getString("players." + key + ".last-ip", "").toLowerCase(Locale.ROOT);
                if (!candidateIp.equals(searchedIp)) {
                    continue;
                }
                OfflinePlayer offline = plugin.getServer().getOfflinePlayer(candidateUuid);
                String playerName = offline.getName() != null ? offline.getName() : candidateUuid.toString();
                return Optional.of(new IpMatch(candidateUuid, playerName));
            } catch (IllegalArgumentException ignored) {
            }
        }

        return Optional.empty();
    }

    public String getBanReason(UUID playerUuid) {
        return data.getString("players." + playerUuid + ".ban.reason", "Kein Grund");
    }

    public String getBanActor(UUID playerUuid) {
        return data.getString("players." + playerUuid + ".ban.by", "System");
    }

    public long getBanAt(UUID playerUuid) {
        return data.getLong("players." + playerUuid + ".ban.at", 0L);
    }

    public long getBanUntil(UUID playerUuid) {
        return data.getLong("players." + playerUuid + ".ban.until", 0L);
    }

    public List<BanEntry> getBanEntries() {
        List<BanEntry> out = new ArrayList<>();
        ConfigurationSection section = data.getConfigurationSection("players");
        if (section == null) {
            return out;
        }

        for (String key : section.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                String base = "players." + key + ".ban";
                String reason = data.getString(base + ".reason", "");
                String actor = data.getString(base + ".by", "");
                if (reason.isBlank() && actor.isBlank()) {
                    continue;
                }

                OfflinePlayer offline = plugin.getServer().getOfflinePlayer(uuid);
                String name = offline.getName() != null ? offline.getName() : key;
                out.add(new BanEntry(
                        uuid,
                        name,
                        data.getBoolean(base + ".active", false),
                        data.getString(base + ".reason", "Kein Grund"),
                        data.getString(base + ".by", "System"),
                        data.getLong(base + ".at", 0L),
                        data.getLong(base + ".until", 0L)
                ));
            } catch (IllegalArgumentException ignored) {
            }
        }

        return out;
    }

    public boolean isMuted(OfflinePlayer player) {
        return isMuted(player.getUniqueId());
    }

    public boolean isMuted(UUID playerUuid) {
        return data.getBoolean("players." + playerUuid + ".muted", false);
    }

    public void setMuted(UUID playerUuid, boolean muted, String reason, String actor, long muteUntil) {
        String path = "players." + playerUuid;
        data.set(path + ".muted", muted);
        if (muted) {
            data.set(path + ".mute-reason", reason == null || reason.isBlank() ? "Kein Grund" : reason);
            data.set(path + ".mute-by", actor == null ? "System" : actor);
            data.set(path + ".mute-at", System.currentTimeMillis());
            data.set(path + ".mute-until", Math.max(0L, muteUntil));
        } else {
            data.set(path + ".mute-reason", null);
            data.set(path + ".mute-by", null);
            data.set(path + ".mute-at", null);
            data.set(path + ".mute-until", null);
        }
        save();
    }

    public String getMuteReason(UUID playerUuid) {
        return data.getString("players." + playerUuid + ".mute-reason", "Kein Grund");
    }

    public long getMuteUntil(UUID playerUuid) {
        return data.getLong("players." + playerUuid + ".mute-until", 0L);
    }

    private void save() {
        try {
            data.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("Konnte player-moderation.yml nicht speichern: " + ex.getMessage());
        }
    }

    public record ActiveBanMatch(UUID playerUuid, String playerName) {
    }

    public record IpMatch(UUID playerUuid, String playerName) {
    }
}
