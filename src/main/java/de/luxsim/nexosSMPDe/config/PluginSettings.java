package de.luxsim.nexosSMPDe.config;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.Arrays;
import java.util.List;

public final class PluginSettings {

    private final NexosSMPDe plugin;
    private FileConfiguration config;

    public PluginSettings(NexosSMPDe plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        plugin.reloadConfig();
        this.config = plugin.getConfig();
    }

    public String prefix() {
        return config.getString("general.prefix", "&6[&eNexosSMP.de&6] &r");
    }

    public String broadcastPermissionNode() {
        return config.getString("general.permissions.broadcast", "nexossmp.broadcast.use");
    }

    public String muteCommandPermission() {
        return config.getString("general.permissions.mute-command", "nexossmp.moderation.mute");
    }

    public String mutedStaffReceivePermission() {
        return config.getString("general.permissions.muted-staff-receive", "nexossmp.moderation.muted.receive");
    }

    public String banPermission() {
        return config.getString("general.permissions.ban", "nexossmp.moderation.ban");
    }

    public String kickPermission() {
        return config.getString("general.permissions.kick", "nexossmp.moderation.kick");
    }

    public String unbanPermission() {
        return config.getString("general.permissions.unban", "nexossmp.moderation.unban");
    }

    public String banListPermission() {
        return config.getString("general.permissions.banlist", "nexossmp.moderation.banlist");
    }

    public String banNotifyPermission() {
        return config.getString("general.permissions.ban-notify", "nexossmp.moderation.ban.notify");
    }

    public String banIpMatchNotifyPermission() {
        return config.getString("general.permissions.ban-ip-match-notify", "nexossmp.moderation.ban.ipmatch.notify");
    }

    public String reloadPermission() {
        return config.getString("general.permissions.reload", "nexossmp.reload");
    }

    public String feedPermission() {
        return config.getString("general.permissions.feed", "nexossmp.utility.feed");
    }

    public String repairPermission() {
        return config.getString("general.permissions.repair", "nexossmp.utility.repair");
    }

    public String workbenchPermission() {
        return config.getString("general.permissions.workbench", "nexossmp.utility.workbench");
    }

    public String anvilPermission() {
        return config.getString("general.permissions.anvil", "nexossmp.utility.anvil");
    }

    public String smithingTablePermission() {
        return config.getString("general.permissions.smithingtable", "nexossmp.utility.smithingtable");
    }

    public String clearChatPermission() {
        return config.getString("general.permissions.clearchat", "nexossmp.utility.clearchat");
    }

    public String adutyPermission() {
        return config.getString("general.permissions.aduty", "nexossmp.support.aduty");
    }

    public String chatColorPermission() {
        return config.getString("general.permissions.chat-color", "nexossmp.chat.chatcolor");
    }


    public String dupeNotifyPermission() {
        return config.getString("general.permissions.dupe-notify", "nexossmp.security.dupe.notify");
    }


    public String xrayNotifyPermission() {
        return config.getString("general.permissions.xray-notify", "nexossmp.security.xray.notify");
    }

    public boolean isBroadcastFeatureEnabled() {
        return config.getBoolean("features.broadcast.enabled", true);
    }

    public String chatFormat() {
        return config.getString("features.chat.format", "&8%prefix%%player% &8» &f%message%");
    }

    public String adutyChatFormat() {
        return config.getString("features.chat.aduty-format", "&8%prefix%%player% &8(&cSupport-Mode&8) &f%message%");
    }

    public boolean isChatModeEnabled() {
        return config.getBoolean("features.broadcast.modes.chat", true);
    }

    public boolean isTitleModeEnabled() {
        return config.getBoolean("features.broadcast.modes.title", true);
    }

    public boolean isActionbarModeEnabled() {
        return config.getBoolean("features.broadcast.modes.actionbar", true);
    }

    public boolean isSoundEnabled() {
        return config.getBoolean("features.broadcast.sound.enabled", true);
    }

    public String soundName() {
        return config.getString("features.broadcast.sound.type", "ENTITY_EXPERIENCE_ORB_PICKUP");
    }

    public float soundVolume() {
        return (float) config.getDouble("features.broadcast.sound.volume", 1.0D);
    }

    public float soundPitch() {
        return (float) config.getDouble("features.broadcast.sound.pitch", 1.0D);
    }

    public int titleFadeIn() {
        return config.getInt("features.broadcast.title.fade-in", 10);
    }

    public int titleStay() {
        return config.getInt("features.broadcast.title.stay", 70);
    }

    public int titleFadeOut() {
        return config.getInt("features.broadcast.title.fade-out", 20);
    }


    public List<String> banScreenLines() {
        List<String> lines = config.getStringList("features.ban-screen.lines");
        if (lines != null && !lines.isEmpty()) {
            return lines;
        }
        return Arrays.asList(
                "&c&lDU WURDEST GEBANNT!",
                "",
                "&7Grund: &f%reason%",
                "&7Von: &f%actor%",
                "",
                "",
                "&7Verbleibende Zeit: &f%duration%",
                "&7Entbannung: &b%discord%"
        );
    }

    public boolean isJoinQuitFeatureEnabled() {
        return config.getBoolean("features.join-quit.enabled", true);
    }

    public boolean isMuteFeatureEnabled() {
        return config.getBoolean("features.mute.enabled", true);
    }

    public boolean isAutoAfkEnabled() {
        return config.getBoolean("features.auto-afk.enabled", true);
    }

    public int autoAfkTimeoutMinutes() {
        return Math.max(1, config.getInt("features.auto-afk.timeout-minutes", 30));
    }

    public List<String> mutedBlockedCommands() {
        return config.getStringList("features.mute.blocked-commands");
    }

    public String mutedHelpCommandName() {
        return config.getString("features.mute.staff-contact.command", "mutehilfe");
    }

    public boolean isMutedStaffOpCanReceive() {
        return config.getBoolean("features.mute.staff-contact.op-can-receive", true);
    }

    public boolean isMuteAutoFilterEnabled() {
        return config.getBoolean("features.mute.auto-filter.enabled", true);
    }

    public List<String> muteAutoFilterWords() {
        return config.getStringList("features.mute.auto-filter.words");
    }

    public List<String> muteAutoFilterWhitelistContains() {
        return config.getStringList("features.mute.auto-filter.whitelist-contains");
    }

    public long muteAutoFilterDurationMillis() {
        return Math.max(1L, config.getLong("features.mute.auto-filter.duration-days", 7L)) * 86_400_000L;
    }

    public boolean isJoinMessageEnabled() {
        return config.getBoolean("features.join-quit.join-message", true);
    }

    public String discordLink() {
        return config.getString("features.discord.link", "https://discord.gg/deinserver");
    }

    public boolean isQuitMessageEnabled() {
        return config.getBoolean("features.join-quit.quit-message", true);
    }

    public boolean isPlayerBrowserEnabled() {
        return config.getBoolean("features.player-browser.enabled", true);
    }

    public boolean isAuctionHouseEnabled() {
        return config.getBoolean("features.auction-house.enabled", true);
    }

    public boolean isKeyallEnabled() {
        return config.getBoolean("features.keyall.enabled", false);
    }

    public int keyallIntervalMinutes() {
        return Math.max(1, config.getInt("features.keyall.interval-minutes", 60));
    }

    public List<String> keyallCommands() {
        return config.getStringList("features.keyall.commands");
    }

    public boolean isKeyallTitleEnabled() {
        return config.getBoolean("features.keyall.title.enabled", true);
    }

    public String keyallTitleText() {
        return config.getString("features.keyall.title.title", "&6&lKEYALL");
    }

    public String keyallSubtitleText() {
        return config.getString("features.keyall.title.subtitle", "&eDu hast einen Key erhalten!");
    }

    public int keyallTitleFadeIn() {
        return config.getInt("features.keyall.title.fade-in", 10);
    }

    public int keyallTitleStay() {
        return config.getInt("features.keyall.title.stay", 50);
    }

    public int keyallTitleFadeOut() {
        return config.getInt("features.keyall.title.fade-out", 20);
    }

    public boolean isKeyallBroadcastMessageEnabled() {
        return config.getBoolean("features.keyall.broadcast-message.enabled", true);
    }

    public List<String> keyallBroadcastMessages() {
        return config.getStringList("features.keyall.broadcast-message.lines");
    }

    public boolean isStarterKitEnabled() {
        return config.getBoolean("features.starter-kit.enabled", true);
    }

    public boolean isStarterKitOnFirstJoinEnabled() {
        return config.getBoolean("features.starter-kit.first-join-only", true);
    }

    public int starterKitSteakAmount() {
        return config.getInt("features.starter-kit.items.steak-amount", 32);
    }

    public boolean isStarterKitCrateCommandEnabled() {
        return config.getBoolean("features.starter-kit.crate-command.enabled", true);
    }

    public String starterKitCrateCommand() {
        return config.getString("features.starter-kit.crate-command.command", "crate key give %player% common_key");
    }

    public long autoMessageMinSeconds() {
        return Math.max(1L, config.getLong("features.auto-message.interval-seconds-min", 120L));
    }

    public long autoMessageMaxSeconds() {
        long min = autoMessageMinSeconds();
        return Math.max(min, config.getLong("features.auto-message.interval-seconds-max", min));
    }

    public boolean isVulcanAutoBanEnabled() {
        return config.getBoolean("features.vulcan.enabled", false);
    }

    public String vulcanReasonContains() {
        return config.getString("features.vulcan.reason-contains", "[Vulcan] Unfair Advantage");
    }

    public int vulcanMaxKicks() {
        return Math.max(1, config.getInt("features.vulcan.max-kicks", 3));
    }

    public String vulcanTempbanDuration() {
        return config.getString("features.vulcan.tempban-duration", "30d");
    }

    public String vulcanTempbanCommand() {
        return config.getString("features.vulcan.tempban-command", "tempban %player% %duration% Vulcan");
    }

    public String vulcanBroadcastMessage() {
        return config.getString("features.vulcan.broadcast-message", "&c%player% wurde nach %max_kicks% Vulcan-Kicks für %duration% gebannt.");
    }


    public boolean isDupeDetectorEnabled() {
        return config.getBoolean("features.dupe-detector.enabled", true);
    }


    public boolean isXrayDetectorEnabled() {
        return config.getBoolean("features.xray-detector.enabled", true);
    }

    public boolean isXrayFakeOreEnabled() {
        return config.getBoolean("features.xray-detector.fake-ores.enabled", true);
    }

    public double xrayFakeOreChance() {
        return Math.max(0.0D, Math.min(1.0D, config.getDouble("features.xray-detector.fake-ores.spawn-chance", 0.15D)));
    }

    public long xrayFakeOreRevertTicks() {
        return Math.max(20L, config.getLong("features.xray-detector.fake-ores.revert-seconds", 300L) * 20L);
    }

    public int xrayFakeOreBanThreshold() {
        return Math.max(1, config.getInt("features.xray-detector.fake-ores.ban-after-mined", 5));
    }

    public int xrayFakeOreMinVeinSize() {
        return Math.max(1, config.getInt("features.xray-detector.fake-ores.vein-size.min", 2));
    }

    public int xrayFakeOreMaxVeinSize() {
        int min = xrayFakeOreMinVeinSize();
        return Math.max(min, config.getInt("features.xray-detector.fake-ores.vein-size.max", 4));
    }

    public int xrayFakeOreMinDistance() {
        return Math.max(1, config.getInt("features.xray-detector.fake-ores.distance.min", 10));
    }

    public int xrayFakeOreMaxDistance() {
        int min = xrayFakeOreMinDistance();
        return Math.max(min, config.getInt("features.xray-detector.fake-ores.distance.max", 16));
    }

    public int xrayFakeOreMaxActiveVeins() {
        return Math.max(1, config.getInt("features.xray-detector.fake-ores.max-active-veins", 6));
    }

    public int xrayFakeOreMaxNearbyVeins() {
        return Math.max(0, config.getInt("features.xray-detector.fake-ores.max-nearby-veins", 1));
    }

    public int xrayOreThreshold() {
        return Math.max(1, config.getInt("features.xray-detector.ore-rate.threshold", 150));
    }

    public long xrayOreWindowMillis() {
        return Math.max(60_000L, config.getLong("features.xray-detector.ore-rate.window-seconds", 600L) * 1000L);
    }

    public long xrayNotifyCooldownMillis() {
        return Math.max(30_000L, config.getLong("features.xray-detector.ore-rate.notify-cooldown-seconds", 120L) * 1000L);
    }

    public boolean isCasinoEnabled() {
        return config.getBoolean("features.casino.enabled", true);
    }

    public int commandCooldownMinutes(String commandName) {
        return Math.max(0, config.getInt("features.command-cooldowns." + commandName.toLowerCase(), 0));
    }

    public boolean isCommandEnabled(String commandName) {
        return config.getBoolean("features.command-enabled." + commandName.toLowerCase(), true);
    }

}
