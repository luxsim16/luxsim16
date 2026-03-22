package de.luxsim.nexosSMPDe.feature.player.afk;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import de.luxsim.nexosSMPDe.config.PluginSettings;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AutoAfkService implements Listener {

    private final NexosSMPDe plugin;
    private final PluginSettings settings;
    private final ConcurrentHashMap<UUID, Long> lastActivityByPlayer;
    private final Set<UUID> afkTriggered;
    private BukkitTask task;

    public AutoAfkService(NexosSMPDe plugin, PluginSettings settings) {
        this.plugin = plugin;
        this.settings = settings;
        this.lastActivityByPlayer = new ConcurrentHashMap<>();
        this.afkTriggered = ConcurrentHashMap.newKeySet();
    }

    public void start() {
        long now = System.currentTimeMillis();
        for (Player online : Bukkit.getOnlinePlayers()) {
            lastActivityByPlayer.put(online.getUniqueId(), now);
        }

        task = Bukkit.getScheduler().runTaskTimer(plugin, this::checkInactivePlayers, 20L * 60L, 20L * 60L);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        lastActivityByPlayer.clear();
        afkTriggered.clear();
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        markActive(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        lastActivityByPlayer.remove(uuid);
        afkTriggered.remove(uuid);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onMove(PlayerMoveEvent event) {
        if (!hasMovedBlock(event.getFrom(), event.getTo())) {
            return;
        }
        markActive(event.getPlayer());
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onInteract(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action == Action.PHYSICAL || action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK || action == Action.LEFT_CLICK_AIR || action == Action.LEFT_CLICK_BLOCK) {
            markActive(event.getPlayer());
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player) {
            markActive(player);
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        markActive(event.getPlayer());
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onChat(AsyncPlayerChatEvent event) {
        markActive(event.getPlayer());
    }

    private void checkInactivePlayers() {
        if (!settings.isAutoAfkEnabled()) {
            return;
        }

        long timeoutMillis = settings.autoAfkTimeoutMinutes() * 60_000L;
        long now = System.currentTimeMillis();

        for (Player player : Bukkit.getOnlinePlayers()) {
            UUID uuid = player.getUniqueId();
            long last = lastActivityByPlayer.getOrDefault(uuid, now);
            if (now - last < timeoutMillis || afkTriggered.contains(uuid)) {
                continue;
            }

            boolean ran = Bukkit.dispatchCommand(player, "afk");
            if (!ran) {
                ran = Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "afk " + player.getName());
            }

            if (ran) {
                afkTriggered.add(uuid);
            }
        }
    }

    private void markActive(Player player) {
        UUID uuid = player.getUniqueId();
        lastActivityByPlayer.put(uuid, System.currentTimeMillis());
        afkTriggered.remove(uuid);
    }

    private boolean hasMovedBlock(Location from, Location to) {
        if (to == null) {
            return false;
        }

        return from.getBlockX() != to.getBlockX()
                || from.getBlockY() != to.getBlockY()
                || from.getBlockZ() != to.getBlockZ();
    }
}
