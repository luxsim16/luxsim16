package de.luxsim.nexosSMPDe.feature.moderation.service;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.feature.moderation.menu.BanListMenuHolder;
import de.luxsim.nexosSMPDe.feature.moderation.model.BanEntry;
import de.luxsim.nexosSMPDe.message.MessageService;
import de.luxsim.nexosSMPDe.storage.PlayerModerationStorage;
import de.luxsim.nexosSMPDe.util.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

public final class BanService {

    private static final int PAGE_SIZE = 45;

    private final NexosSMPDe plugin;
    private final PluginSettings settings;
    private final MessageService messages;
    private final Map<UUID, List<BanEntry>> currentView;

    public BanService(NexosSMPDe plugin, PluginSettings settings, MessageService messages) {
        this.plugin = plugin;
        this.settings = settings;
        this.messages = messages;
        this.currentView = new HashMap<>();
    }

    public void openMenu(Player player, int page, BanListMenuHolder.Filter filter) {
        openMenu(player, page, filter, "");
    }

    public void openMenu(Player player, int page, BanListMenuHolder.Filter filter, String searchQuery) {
        String query = searchQuery == null ? "" : searchQuery.trim();
        List<BanEntry> filtered = plugin.getPlayerModerationStorage().getBanEntries().stream()
                .filter(entry -> matchesFilter(entry, filter))
                .filter(entry -> matchesSearch(entry, query))
                .sorted(Comparator.comparingLong(BanEntry::banAt).reversed())
                .collect(Collectors.toList());

        int maxPage = Math.max(0, (filtered.size() - 1) / PAGE_SIZE);
        int safePage = Math.max(0, Math.min(page, maxPage));

        BanListMenuHolder holder = new BanListMenuHolder(safePage, filter, query);
        Inventory inventory = Bukkit.createInventory(holder, 54, ColorUtil.colorize("&8&lBanList &7(" + (safePage + 1) + "/" + (maxPage + 1) + ")"));

        int start = safePage * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, filtered.size());
        List<BanEntry> visible = new ArrayList<>();
        for (int i = start; i < end; i++) {
            BanEntry entry = filtered.get(i);
            visible.add(entry);
            inventory.setItem(i - start, createBanItem(entry));
        }

        currentView.put(player.getUniqueId(), visible);
        String searchLabel = query.isBlank() ? "&7Kein Suchbegriff" : "&f" + query;
        inventory.setItem(45, createSimpleItem(Material.HOPPER, "&3Filter", "&7Aktiv: &a" + filter.name(), "&bKlick: Nächster Filter"));
        inventory.setItem(47, createSimpleItem(Material.NAME_TAG, "&bSuche", "&7Suche: " + searchLabel, "&7Nutze: &f/banlistgui search <text>"));
        inventory.setItem(48, createSimpleItem(Material.ARROW, "&3Seite zurück", safePage > 0 ? "&aVerfügbar" : "&cNicht möglich"));
        inventory.setItem(49, createSimpleItem(Material.SUNFLOWER, "&aGUI neu laden", "&7Aktualisiert die Banliste"));
        inventory.setItem(50, createSimpleItem(Material.ARROW, "&3Seite weiter", safePage < maxPage ? "&aVerfügbar" : "&cNicht möglich"));
        inventory.setItem(53, createSimpleItem(Material.BARRIER, "&cSchließen"));

        player.openInventory(inventory);
        player.playSound(player.getLocation(), Sound.BLOCK_CHEST_OPEN, 0.7f, 1f);
    }

    public void handleClick(Player player, BanListMenuHolder holder, int slot, boolean shiftClick) {
        if (slot >= 0 && slot < PAGE_SIZE) {
            List<BanEntry> visible = currentView.getOrDefault(player.getUniqueId(), List.of());
            if (slot < visible.size()) {
                BanEntry entry = visible.get(slot);
                if (shiftClick && entry.active() && player.hasPermission(settings.unbanPermission())) {
                    plugin.getPlayerModerationStorage().setBanned(entry.playerUuid(), false, null, player.getName(), 0L);
                    player.sendMessage(messages.withPrefix("moderation.ban.unbanned", settings)
                            .replace("%player%", entry.playerName()));
                    openMenu(player, holder.getPage(), holder.getFilter(), holder.getSearchQuery());
                }
            }
            return;
        }

        switch (slot) {
            case 45 -> openMenu(player, 0, holder.getFilter().next(), holder.getSearchQuery());
            case 47 -> player.sendMessage(messages.withPrefix("moderation.ban.search-usage", settings));
            case 48 -> openMenu(player, holder.getPage() - 1, holder.getFilter(), holder.getSearchQuery());
            case 49 -> openMenu(player, holder.getPage(), holder.getFilter(), holder.getSearchQuery());
            case 50 -> openMenu(player, holder.getPage() + 1, holder.getFilter(), holder.getSearchQuery());
            case 53 -> player.closeInventory();
            default -> {
            }
        }
    }

    public void applyBan(UUID uuid, String playerName, String reason, String actor, long until) {
        PlayerModerationStorage storage = plugin.getPlayerModerationStorage();
        storage.setBanned(uuid, true, reason, actor, until);

        OfflinePlayer target = Bukkit.getOfflinePlayer(uuid);
        Player online = target.getPlayer();
        String durationText = until <= 0L ? "permanent" : formatRemaining(until);

        if (online != null && online.getAddress() != null) {
            storage.setLastKnownIp(uuid, online.getAddress().getAddress().getHostAddress());
        }

        if (online != null) {
            online.kickPlayer(createBanScreen(reason, actor, until));
        }

        String notify = messages.withPrefix("moderation.ban.notify", settings)
                .replace("%player%", playerName)
                .replace("%reason%", reason)
                .replace("%duration%", durationText)
                .replace("%actor%", actor);
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            if (onlinePlayer.hasPermission(settings.banNotifyPermission())) {
                onlinePlayer.sendMessage(notify);
            }
        }
    }

    private boolean matchesFilter(BanEntry entry, BanListMenuHolder.Filter filter) {
        return switch (filter) {
            case ACTIVE -> entry.active();
            case TEMP -> entry.active() && entry.banUntil() > 0L;
            case PERM -> entry.active() && entry.banUntil() <= 0L;
            case ALL -> true;
        };
    }


    private boolean matchesSearch(BanEntry entry, String query) {
        if (query == null || query.isBlank()) {
            return true;
        }
        String q = query.toLowerCase();
        return entry.playerName().toLowerCase().contains(q)
                || entry.reason().toLowerCase().contains(q)
                || entry.actor().toLowerCase().contains(q)
                || entry.playerUuid().toString().toLowerCase().contains(q);
    }

    private ItemStack createBanItem(BanEntry entry) {
        Material mat = entry.active() ? Material.RED_CONCRETE : Material.GRAY_DYE;
        String status = entry.active() ? "&cAKTIV" : "&7INAKTIV";

        String until = entry.banUntil() <= 0L ? "Permanent" : new SimpleDateFormat("dd.MM.yyyy HH:mm").format(new Date(entry.banUntil()));
        String at = entry.banAt() <= 0L ? "Unbekannt" : new SimpleDateFormat("dd.MM.yyyy HH:mm").format(new Date(entry.banAt()));

        return createSimpleItem(mat,
                "&c" + entry.playerName() + " &8(" + status + "&8)",
                "&7Grund: &f" + entry.reason(),
                "&7Von: &f" + entry.actor(),
                "&7Gebannt am: &f" + at,
                "&7Bis: &f" + until,
                entry.active() ? "&eSHIFT+Klick: Entbannen" : "&7Nicht aktiv"
        );
    }

    public String createBanScreen(String reason, String actor, long until) {
        String durationText = until <= 0L ? "Permanent" : formatRemainingFull(until);
        List<String> lines = settings.banScreenLines();
        List<String> rendered = new ArrayList<>();
        for (String line : lines) {
            rendered.add(ColorUtil.colorize(line
                    .replace("%reason%", reason)
                    .replace("%actor%", actor == null || actor.isBlank() ? "System" : actor)
                    .replace("%duration%", durationText)
                    .replace("%discord%", settings.discordLink())));
        }
        return String.join("\n", rendered);
    }

    public String createKickScreen(String reason, String actor) {
        List<String> lines = List.of(
                "&c&lDU WURDEST GEKICKT!",
                "",
                "&7Grund: &f%reason%",
                "&7Von: &f%actor%"
        );

        List<String> rendered = new ArrayList<>();
        for (String line : lines) {
            rendered.add(ColorUtil.colorize(line
                    .replace("%reason%", reason)
                    .replace("%actor%", actor == null || actor.isBlank() ? "System" : actor)));
        }
        return String.join("\n", rendered);
    }

    private String formatRemainingFull(long until) {
        long sec = Math.max(0L, (until - System.currentTimeMillis()) / 1000L);
        long d = sec / 86400L;
        sec %= 86400L;
        long h = sec / 3600L;
        sec %= 3600L;
        long m = sec / 60L;
        sec %= 60L;

        List<String> parts = new ArrayList<>();
        if (d > 0) {
            parts.add(d + (d == 1 ? " Tag" : " Tage"));
        }
        if (h > 0) {
            parts.add(h + (h == 1 ? " Stunde" : " Stunden"));
        }
        if (m > 0) {
            parts.add(m + (m == 1 ? " Minute" : " Minuten"));
        }
        if (sec > 0 || parts.isEmpty()) {
            parts.add(sec + (sec == 1 ? " Sekunde" : " Sekunden"));
        }
        return String.join(" ", parts);
    }

    private String formatRemaining(long until) {
        long sec = Math.max(0L, (until - System.currentTimeMillis()) / 1000L);
        long d = sec / 86400L;
        sec %= 86400L;
        long h = sec / 3600L;
        sec %= 3600L;
        long m = sec / 60L;
        return (d > 0 ? d + "d " : "") + (h > 0 ? h + "h " : "") + m + "m";
    }

    private ItemStack createSimpleItem(Material material, String name, String... loreLines) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }

        meta.setDisplayName(ColorUtil.colorize(name));
        List<String> lore = new ArrayList<>();
        for (String line : loreLines) {
            lore.add(ColorUtil.colorize(line));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }
}
