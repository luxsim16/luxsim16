package de.luxsim.nexosSMPDe.feature.player;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.feature.moderation.service.BanService;
import de.luxsim.nexosSMPDe.feature.player.joinquit.JoinQuitService;
import de.luxsim.nexosSMPDe.feature.player.starterkit.StarterKitService;
import de.luxsim.nexosSMPDe.message.MessageService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.net.InetAddress;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class PlayerConnectionListener implements Listener {

    private final NexosSMPDe plugin;
    private final PluginSettings settings;
    private final MessageService messages;
    private final BanService banService;
    private final JoinQuitService joinQuitService;
    private final StarterKitService starterKitService;
    private final Set<UUID> suppressQuitMessage = ConcurrentHashMap.newKeySet();

    public PlayerConnectionListener(NexosSMPDe plugin, PluginSettings settings, MessageService messages,
                                    BanService banService, JoinQuitService joinQuitService,
                                    StarterKitService starterKitService) {
        this.plugin = plugin;
        this.settings = settings;
        this.messages = messages;
        this.banService = banService;
        this.joinQuitService = joinQuitService;
        this.starterKitService = starterKitService;
    }

    @EventHandler
    public void onLogin(PlayerLoginEvent event) {
        Player player = event.getPlayer();
        InetAddress address = event.getAddress();
        if (address == null) {
            return;
        }

        String ipAddress = address.getHostAddress();

        if (plugin.getPlayerModerationStorage().isCurrentlyBanned(player.getUniqueId())) {
            return;
        }

        Optional<de.luxsim.nexosSMPDe.storage.PlayerModerationStorage.ActiveBanMatch> activeBanMatch =
                plugin.getPlayerModerationStorage().findActiveBanByIp(ipAddress, player.getUniqueId());
        if (activeBanMatch.isPresent()) {
            String reason = "Bannumgehung (IP-Übereinstimmung mit " + activeBanMatch.get().playerName() + ")";
            banService.applyBan(player.getUniqueId(), player.getName(), reason, "System", 0L);
            event.disallow(PlayerLoginEvent.Result.KICK_BANNED, banService.createBanScreen(reason, "System", 0L));
            return;
        }

        plugin.getPlayerModerationStorage().findAnyKnownPlayerByIp(ipAddress, player.getUniqueId()).ifPresent(match -> {
            String notify = messages.withPrefix("moderation.ban.ip-match-notify", settings)
                    .replace("%player%", player.getName())
                    .replace("%matched_player%", match.playerName());
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (online.hasPermission(settings.banIpMatchNotifyPermission())) {
                    online.sendMessage(notify);
                }
            }
        });
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (plugin.getPlayerModerationStorage().isCurrentlyBanned(player.getUniqueId())) {
            String reason = plugin.getPlayerModerationStorage().getBanReason(player.getUniqueId());
            String actor = plugin.getPlayerModerationStorage().getBanActor(player.getUniqueId());
            long until = plugin.getPlayerModerationStorage().getBanUntil(player.getUniqueId());
            suppressQuitMessage.add(player.getUniqueId());
            player.kickPlayer(banService.createBanScreen(reason, actor, until));
            event.setJoinMessage(null);
            return;
        }

        plugin.getAdutyService().refreshVisualState(player);
        event.setJoinMessage(joinQuitService.createJoinMessage(player));

        if (starterKitService.shouldGiveOnJoin(player)) {
            starterKitService.giveStarterKit(player);
            if (!player.hasPlayedBefore()) {
                starterKitService.sendFirstJoinMessage(player);
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        if (suppressQuitMessage.remove(event.getPlayer().getUniqueId())) {
            event.setQuitMessage(null);
            return;
        }
        event.setQuitMessage(joinQuitService.createQuitMessage(event.getPlayer()));
    }
}
