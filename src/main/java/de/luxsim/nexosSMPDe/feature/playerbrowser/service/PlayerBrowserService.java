package de.luxsim.nexosSMPDe.feature.playerbrowser.service;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import de.luxsim.nexosSMPDe.feature.playerbrowser.menu.PlayerBrowserMenuHolder;
import de.luxsim.nexosSMPDe.util.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Statistic;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public final class PlayerBrowserService {

    private static final int PAGE_SIZE = 45;
    private final NexosSMPDe plugin;

    public PlayerBrowserService(NexosSMPDe plugin) {
        this.plugin = plugin;
    }

    public void openListMenu(Player player, int page, String filter) {
        List<OfflinePlayer> allPlayers = getFilteredPlayers(filter);
        int maxPage = Math.max(0, (allPlayers.size() - 1) / PAGE_SIZE);
        int safePage = Math.max(0, Math.min(page, maxPage));

        PlayerBrowserMenuHolder holder = new PlayerBrowserMenuHolder(PlayerBrowserMenuHolder.MenuType.LIST, safePage, filter, null);
        Inventory inventory = Bukkit.createInventory(holder, 54, ColorUtil.colorize("&3&lSpieler Stats &7(" + (safePage + 1) + "/" + (maxPage + 1) + ")"));

        int start = safePage * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, allPlayers.size());

        for (int i = start; i < end; i++) {
            inventory.setItem(i - start, createPlayerHead(allPlayers.get(i)));
        }

        inventory.setItem(45, createItem(Material.ARROW, "&3&lZurück", "&b&lVorherige Seite"));
        inventory.setItem(46, createItem(Material.BOOK, "&3&lSpieler gesamt", "&b&lInsgesamt: &a&l" + Bukkit.getOfflinePlayers().length));
        inventory.setItem(47, createItem(Material.OAK_SIGN, "&3&lSuche", "&b&lKlick und Name im Chat"));
        inventory.setItem(48, createItem(Material.BARRIER, "&3&lFilter löschen", "&b&lAlle Spieler anzeigen"));
        inventory.setItem(49, createItem(Material.RED_STAINED_GLASS_PANE, "&c&lSchließen", "&b&lMenü schließen"));
        inventory.setItem(53, createItem(Material.ARROW, "&a&lWeiter", "&b&lNächste Seite"));

        player.openInventory(inventory);
    }

    public void openDetailMenu(Player viewer, OfflinePlayer target, int backPage, String backFilter) {
        PlayerBrowserMenuHolder holder = new PlayerBrowserMenuHolder(PlayerBrowserMenuHolder.MenuType.DETAIL, backPage, backFilter, target);
        Inventory inventory = Bukkit.createInventory(holder, 27, ColorUtil.colorize("&3&lStats von &a&l" + safeName(target)));

        inventory.setItem(11, createPlayerHead(target));
        inventory.setItem(13, createStatsItem(target));
        inventory.setItem(15, createEconomyPointsItem(target));
        inventory.setItem(18, createItem(Material.ARROW, "&3&lZurück", "&b&lZur Spielerliste"));
        inventory.setItem(26, createItem(Material.RED_STAINED_GLASS_PANE, "&c&lSchließen", "&b&lMenü schließen"));

        viewer.openInventory(inventory);
    }

    private List<OfflinePlayer> getFilteredPlayers(String filter) {
        return Arrays.stream(Bukkit.getOfflinePlayers())
                .filter(p -> p.getName() != null)
                .filter(p -> filter == null || filter.isBlank() || p.getName().toLowerCase(Locale.ROOT).contains(filter.toLowerCase(Locale.ROOT)))
                .sorted(Comparator.comparing((OfflinePlayer p) -> p.getName().toLowerCase(Locale.ROOT)))
                .collect(Collectors.toList());
    }

    private ItemStack createPlayerHead(OfflinePlayer target) {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) item.getItemMeta();
        if (meta == null) {
            return item;
        }

        meta.setOwningPlayer(target);
        meta.setDisplayName(ColorUtil.colorize("&3&l" + safeName(target)));

        List<String> lore = new ArrayList<>();
        lore.add(ColorUtil.colorize("&b&lUUID: &a&l" + target.getUniqueId()));
        lore.add(ColorUtil.colorize("&b&lKlick für Details"));
        meta.setLore(lore);

        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createStatsItem(OfflinePlayer target) {
        long playtimeTicks = getPlaytimeTicks(target);
        double hours = playtimeTicks / 20.0 / 60.0 / 60.0;

        ItemStack item = createItem(Material.PAPER,
                "&3&lSpieler Stats",
                "&b&lName: &a&l" + safeName(target),
                "&b&lPlaytime: &a&l" + String.format("%.2f", hours) + "h",
                "&b&lKills: &a&l" + getStatistic(target, Statistic.PLAYER_KILLS),
                "&b&lDeaths: &a&l" + getStatistic(target, Statistic.DEATHS),
                "&b&lFirst Join: &a&l" + formatDate(target.getFirstPlayed()),
                "&b&lLast Seen: &a&l" + formatDate(target.getLastPlayed()));

        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.addEnchant(Enchantment.UNBREAKING, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            item.setItemMeta(meta);
        }

        return item;
    }

    private ItemStack createEconomyPointsItem(OfflinePlayer target) {
        String balance = plugin.getVaultHook().getBalanceFormatted(target);
        int kristals = plugin.getPlayerPointsStorage().getPoints(target);

        return createItem(Material.GOLD_INGOT,
                "&3&lWährung",
                "&b&lVault Geld: &a&l" + balance,
                "&b&lKristals: &a&l" + kristals);
    }

    private ItemStack createItem(Material material, String name, String... loreLines) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }

        meta.setDisplayName(ColorUtil.colorize(name));
        meta.setLore(Arrays.stream(loreLines).map(ColorUtil::colorize).collect(Collectors.toList()));
        item.setItemMeta(meta);
        return item;
    }

    private int getStatistic(OfflinePlayer player, Statistic statistic) {
        try {
            return player.getStatistic(statistic);
        } catch (Exception ex) {
            return 0;
        }
    }

    private long getPlaytimeTicks(OfflinePlayer player) {
        try {
            return player.getStatistic(Statistic.PLAY_ONE_MINUTE);
        } catch (Exception ex) {
            return 0L;
        }
    }

    private String formatDate(long millis) {
        if (millis <= 0L) {
            return "Nie";
        }
        return new SimpleDateFormat("dd.MM.yyyy HH:mm").format(new Date(millis));
    }

    private String safeName(OfflinePlayer player) {
        return player.getName() == null ? "Unbekannt" : player.getName();
    }
}
