package de.luxsim.nexosSMPDe.feature.auctionhouse.service;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import de.luxsim.nexosSMPDe.feature.auctionhouse.menu.AuctionHouseMenuHolder;
import de.luxsim.nexosSMPDe.feature.auctionhouse.model.AuctionHistoryEntry;
import de.luxsim.nexosSMPDe.feature.auctionhouse.model.AuctionListing;
import de.luxsim.nexosSMPDe.feature.auctionhouse.storage.AuctionHouseStorage;
import de.luxsim.nexosSMPDe.util.ColorUtil;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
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
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

public final class AuctionHouseService {

    private static final int PAGE_SIZE = 45;

    private final NexosSMPDe plugin;
    private final AuctionHouseStorage storage;
    private final List<AuctionListing> listings;
    private final List<AuctionHistoryEntry> history;
    private final Map<UUID, PendingSell> pendingSellByPlayer;

    public AuctionHouseService(NexosSMPDe plugin, AuctionHouseStorage storage) {
        this.plugin = plugin;
        this.storage = storage;
        this.storage.load();
        this.listings = new ArrayList<>(storage.loadListings());
        this.history = new ArrayList<>(storage.loadHistory());
        this.pendingSellByPlayer = new HashMap<>();
    }

    public void openMenu(Player player, int page, boolean ownOnly, String search,
                         AuctionHouseMenuHolder.CategoryFilter categoryFilter,
                         AuctionHouseMenuHolder.PaymentFilter paymentFilter) {
        List<AuctionListing> filtered = getFilteredListings(player, ownOnly, search, categoryFilter, paymentFilter);
        int maxPage = Math.max(0, (filtered.size() - 1) / PAGE_SIZE);
        int safePage = Math.max(0, Math.min(page, maxPage));

        AuctionHouseMenuHolder holder = new AuctionHouseMenuHolder(
                AuctionHouseMenuHolder.MenuView.LIST,
                safePage,
                ownOnly,
                search,
                categoryFilter,
                AuctionHouseMenuHolder.SortMode.NEWEST,
                paymentFilter,
                0,
                null
        );

        Inventory inventory = Bukkit.createInventory(holder, 54,
                ColorUtil.colorize("&8&lAuction House &7(" + (safePage + 1) + "/" + (maxPage + 1) + ")"));

        int start = safePage * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, filtered.size());
        for (int i = start; i < end; i++) {
            inventory.setItem(i - start, createListingItem(filtered.get(i), player));
        }

        inventory.setItem(45, createSimpleItem(Material.ENDER_CHEST, ownOnly ? "&3Meine Items" : "&3Alle Items", "&bKlick: Umschalten"));
        inventory.setItem(46, createSimpleItem(Material.HOPPER, "&3Kategorie", "&bAktiv: &a" + categoryFilter.name(), "&bKlick: nächste Kategorie"));
        inventory.setItem(47, createSimpleItem(Material.GRAY_STAINED_GLASS_PANE, "&7", "&7"));
        inventory.setItem(48, createSimpleItem(Material.ARROW, "&3Seite zurück", safePage > 0 ? "&aVerfügbar" : "&cNicht möglich"));
        inventory.setItem(49, createSimpleItem(Material.SUNFLOWER, "&3Reload", "&bKlick zum Aktualisieren"));
        inventory.setItem(50, createSimpleItem(Material.ARROW, "&3Seite weiter", safePage < maxPage ? "&aVerfügbar" : "&cNicht möglich"));
        inventory.setItem(51, createSimpleItem(Material.GRAY_STAINED_GLASS_PANE, "&7", "&7"));
        inventory.setItem(52, createSimpleItem(Material.BLAZE_POWDER, "&3Währungsfilter", "&bAktiv: &a" + paymentFilterLabel(paymentFilter), "&bAll | Geld | Kristalle"));
        inventory.setItem(53, createSimpleItem(Material.BARRIER, "&cSchließen", "&bKlick zum Schließen"));

        player.openInventory(inventory);
        play(player, Sound.BLOCK_CHEST_OPEN);
    }

    public void openHistoryMenu(Player player, int page) {
        List<AuctionHistoryEntry> own = history.stream()
                .filter(h -> h.getSellerUuid().equals(player.getUniqueId()))
                .sorted(Comparator.comparingLong(AuctionHistoryEntry::getSoldAt).reversed())
                .collect(Collectors.toList());

        int maxPage = Math.max(0, (own.size() - 1) / PAGE_SIZE);
        int safePage = Math.max(0, Math.min(page, maxPage));

        AuctionHouseMenuHolder holder = new AuctionHouseMenuHolder(
                AuctionHouseMenuHolder.MenuView.HISTORY,
                safePage,
                true,
                "",
                AuctionHouseMenuHolder.CategoryFilter.ALL,
                AuctionHouseMenuHolder.SortMode.NEWEST,
                AuctionHouseMenuHolder.PaymentFilter.ALL,
                0,
                null
        );

        Inventory inventory = Bukkit.createInventory(holder, 54, ColorUtil.colorize("&8AH History &7(" + (safePage + 1) + "/" + (maxPage + 1) + ")"));

        int start = safePage * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, own.size());
        for (int i = start; i < end; i++) {
            inventory.setItem(i - start, createHistoryItem(own.get(i)));
        }

        double totalVault = own.stream().mapToDouble(AuctionHistoryEntry::getVaultEarned).sum();
        int totalKristals = own.stream().mapToInt(AuctionHistoryEntry::getKristalsEarned).sum();

        inventory.setItem(45, createSimpleItem(Material.BOOK, "&3Gesamt verdient", "&bVault: &a" + formatCompact(totalVault), "&bKristalle: &a" + formatCompact(totalKristals)));
        inventory.setItem(46, createSimpleItem(Material.GRAY_STAINED_GLASS_PANE, "&7", "&7"));
        inventory.setItem(47, createSimpleItem(Material.GRAY_STAINED_GLASS_PANE, "&7", "&7"));
        inventory.setItem(48, createSimpleItem(Material.ARROW, "&3Seite zurück", safePage > 0 ? "&aVerfügbar" : "&cNicht möglich"));
        inventory.setItem(49, createSimpleItem(Material.GRAY_STAINED_GLASS_PANE, "&7", "&7"));
        inventory.setItem(50, createSimpleItem(Material.ARROW, "&3Seite weiter", safePage < maxPage ? "&aVerfügbar" : "&cNicht möglich"));
        inventory.setItem(51, createSimpleItem(Material.GRAY_STAINED_GLASS_PANE, "&7", "&7"));
        inventory.setItem(52, createSimpleItem(Material.GRAY_STAINED_GLASS_PANE, "&7", "&7"));
        inventory.setItem(53, createSimpleItem(Material.BARRIER, "&cSchließen", "&bKlick zum Schließen"));

        player.openInventory(inventory);
        play(player, Sound.BLOCK_CHEST_OPEN);
    }

    public void openSellCurrencyMenu(Player player, double price, ItemStack itemInHand) {
        pendingSellByPlayer.put(player.getUniqueId(), new PendingSell(price, itemInHand.clone()));

        AuctionHouseMenuHolder holder = new AuctionHouseMenuHolder(
                AuctionHouseMenuHolder.MenuView.SELL_CURRENCY,
                0,
                false,
                "",
                AuctionHouseMenuHolder.CategoryFilter.ALL,
                AuctionHouseMenuHolder.SortMode.NEWEST,
                AuctionHouseMenuHolder.PaymentFilter.ALL,
                price,
                null
        );

        Inventory inventory = Bukkit.createInventory(holder, 27, ColorUtil.colorize("&8AH Sell Auswahl"));
        inventory.setItem(11, createSimpleItem(Material.SUNFLOWER, "&3Mit Geld verkaufen", "&bPreis: &a" + formatCompact(price)));
        inventory.setItem(13, createSimpleItem(Material.GRAY_STAINED_GLASS_PANE, "&7", "&bWähle eine Währung"));
        inventory.setItem(15, createSimpleItem(Material.AMETHYST_SHARD, "&3Mit Kristallen verkaufen", "&bPreis: &a" + formatCompact((int) Math.round(price))));
        inventory.setItem(22, createSimpleItem(Material.BARRIER, "&cAbbrechen", "&bVerkauf abbrechen"));

        player.openInventory(inventory);
        play(player, Sound.UI_BUTTON_CLICK);
    }

    public void openBuyConfirmMenu(Player player, AuctionListing listing, AuctionHouseMenuHolder source) {
        AuctionHouseMenuHolder holder = new AuctionHouseMenuHolder(
                AuctionHouseMenuHolder.MenuView.CONFIRM_BUY,
                source.getPage(),
                source.isOwnOnly(),
                source.getSearch(),
                source.getCategoryFilter(),
                source.getSortMode(),
                source.getPaymentFilter(),
                0,
                listing.getId()
        );

        Inventory inventory = Bukkit.createInventory(holder, 27, ColorUtil.colorize("&8Kauf bestätigen"));
        inventory.setItem(11, createSimpleItem(Material.LIME_CONCRETE, "&aKaufen", "&bKlick zum Bestätigen"));
        inventory.setItem(13, createListingItem(listing, player));
        inventory.setItem(15, createSimpleItem(Material.RED_CONCRETE, "&cAbbrechen", "&bZurück zum AH"));
        player.openInventory(inventory);
        play(player, Sound.UI_BUTTON_CLICK);
    }

    public AuctionListing getListingById(UUID id) {
        if (id == null) {
            return null;
        }
        return listings.stream().filter(l -> l.getId().equals(id)).findFirst().orElse(null);
    }

    public boolean confirmSell(Player player, boolean vaultCurrency) {
        PendingSell pending = pendingSellByPlayer.remove(player.getUniqueId());
        if (pending == null) {
            return false;
        }

        if (getPlayerSlotLimit(player) <= countActiveListingsBy(player.getUniqueId())) {
            return false;
        }

        ItemStack inHand = player.getInventory().getItemInMainHand();
        if (inHand.getType() == Material.AIR || !inHand.isSimilar(pending.item()) || inHand.getAmount() < pending.item().getAmount()) {
            return false;
        }

        player.getInventory().setItemInMainHand(new ItemStack(Material.AIR));

        double vaultPrice = vaultCurrency ? pending.price() : 0.0D;
        int kristalsPrice = vaultCurrency ? 0 : (int) Math.round(pending.price());
        addListing(player, pending.item(), vaultPrice, kristalsPrice);
        play(player, Sound.ENTITY_EXPERIENCE_ORB_PICKUP);
        return true;
    }

    public void cancelSell(Player player) {
        pendingSellByPlayer.remove(player.getUniqueId());
    }

    public AuctionListing getListingAtPageSlot(Player player, int page, int slot, boolean ownOnly, String search,
                                               AuctionHouseMenuHolder.CategoryFilter categoryFilter,
                                               AuctionHouseMenuHolder.PaymentFilter paymentFilter) {
        if (slot < 0 || slot >= PAGE_SIZE) {
            return null;
        }

        List<AuctionListing> filtered = getFilteredListings(player, ownOnly, search, categoryFilter, paymentFilter);
        int index = (page * PAGE_SIZE) + slot;
        if (index < 0 || index >= filtered.size()) {
            return null;
        }

        return filtered.get(index);
    }

    public void addListing(Player seller, ItemStack item, double vaultPrice, int kristalsPrice) {
        listings.add(new AuctionListing(UUID.randomUUID(), seller.getUniqueId(), seller.getName(), item, vaultPrice, kristalsPrice, System.currentTimeMillis()));
        persistListings();
    }

    public boolean updateOwnListingPrice(Player player, AuctionListing listing, boolean increase) {
        if (listing == null || !listing.getSellerUuid().equals(player.getUniqueId())) {
            return false;
        }

        double factor = increase ? 1.1D : 0.9D;
        AuctionListing updated = new AuctionListing(
                listing.getId(), listing.getSellerUuid(), listing.getSellerName(), listing.getItem(),
                Math.max(0.0D, listing.getVaultPrice() * factor),
                Math.max(0, (int) Math.round(listing.getKristalsPrice() * factor)), listing.getCreatedAt()
        );

        listings.remove(listing);
        listings.add(updated);
        persistListings();
        return true;
    }

    public boolean removeOwnListing(Player player, AuctionListing listing) {
        if (listing == null || !listing.getSellerUuid().equals(player.getUniqueId())) {
            return false;
        }

        player.getInventory().addItem(listing.getItem().clone());
        listings.remove(listing);
        persistListings();
        return true;
    }

    public boolean adminRemoveListing(Player admin, AuctionListing listing) {
        if (listing == null) {
            return false;
        }

        OfflinePlayer seller = Bukkit.getOfflinePlayer(listing.getSellerUuid());
        Player online = seller.getPlayer();
        if (online != null) {
            online.getInventory().addItem(listing.getItem().clone());
            online.sendMessage(ColorUtil.colorize("&cDeine Auktion wurde von einem Admin entfernt."));
        } else {
            storage.addPendingNotification(listing.getSellerUuid(), "&cDeine Auktion wurde von einem Admin entfernt.");
        }

        listings.remove(listing);
        persistListings();
        play(admin, Sound.ENTITY_VILLAGER_NO);
        return true;
    }

    public BuyResult buyListing(Player buyer, AuctionListing listing) {
        if (listing == null || !listings.contains(listing)) {
            return BuyResult.LISTING_UNAVAILABLE;
        }

        if (listing.getSellerUuid().equals(buyer.getUniqueId())) {
            return BuyResult.OWN_LISTING;
        }

        if (!canFitItem(buyer, listing.getItem())) {
            return BuyResult.INVENTORY_FULL;
        }

        if (listing.getVaultPrice() > 0) {
            if (!plugin.getVaultHook().hasBalance(buyer, listing.getVaultPrice()) || !plugin.getVaultHook().withdraw(buyer, listing.getVaultPrice())) {
                return BuyResult.NOT_ENOUGH_VAULT;
            }
        }

        if (listing.getKristalsPrice() > 0) {
            int price = listing.getKristalsPrice();
            int points = getPlayerPoints(buyer.getUniqueId());
            if (points < price || !takePlayerPoints(buyer.getUniqueId(), price)) {
                if (listing.getVaultPrice() > 0) {
                    plugin.getVaultHook().deposit(buyer, listing.getVaultPrice());
                }
                return BuyResult.NOT_ENOUGH_KRISTALS;
            }
        }

        OfflinePlayer seller = Bukkit.getOfflinePlayer(listing.getSellerUuid());
        if (listing.getVaultPrice() > 0 && !plugin.getVaultHook().deposit(seller, listing.getVaultPrice())) {
            rollbackBuyerFunds(buyer, listing.getVaultPrice(), listing.getKristalsPrice());
            return BuyResult.FAILED;
        }

        if (listing.getKristalsPrice() > 0 && !givePlayerPoints(listing.getSellerUuid(), listing.getKristalsPrice())) {
            if (listing.getVaultPrice() > 0) {
                plugin.getVaultHook().withdraw(seller, listing.getVaultPrice());
            }
            rollbackBuyerFunds(buyer, listing.getVaultPrice(), listing.getKristalsPrice());
            return BuyResult.FAILED;
        }

        Player sellerOnline = seller.getPlayer();
        String soldMessage = "&aDein Item wurde verkauft an &e" + buyer.getName() + "&a: " + listing.getItem().getType().name() + " (&b" + formatCompact(listing.getVaultPrice()) + " Geld &7/ &d" + formatCompact(listing.getKristalsPrice()) + " Kristalle&a)";
        if (sellerOnline != null) {
            sellerOnline.sendMessage(ColorUtil.colorize(soldMessage));
        } else {
            storage.addPendingNotification(listing.getSellerUuid(), soldMessage);
        }

        buyer.getInventory().addItem(listing.getItem().clone());
        listings.remove(listing);
        history.add(new AuctionHistoryEntry(
                listing.getSellerUuid(),
                listing.getItem().getType().name(),
                listing.getItem().getType(),
                listing.getVaultPrice(),
                listing.getKristalsPrice(),
                buyer.getName(),
                System.currentTimeMillis()
        ));

        persistListings();
        persistHistory();
        play(buyer, Sound.ENTITY_PLAYER_LEVELUP);
        return BuyResult.SUCCESS;
    }

    private boolean canFitItem(Player player, ItemStack item) {
        ItemStack clone = item.clone();
        int remaining = clone.getAmount();

        for (ItemStack content : player.getInventory().getStorageContents()) {
            if (content == null || content.getType().isAir()) {
                return true;
            }
            if (content.isSimilar(clone)) {
                int free = content.getMaxStackSize() - content.getAmount();
                remaining -= Math.max(0, free);
                if (remaining <= 0) {
                    return true;
                }
            }
        }

        return false;
    }

    public void sendPendingNotifications(Player player) {
        List<String> notifications = storage.consumePendingNotifications(player.getUniqueId());
        for (String notification : notifications) {
            player.sendMessage(ColorUtil.colorize(notification));
        }
    }

    private int countActiveListingsBy(UUID uuid) {
        return (int) listings.stream().filter(l -> l.getSellerUuid().equals(uuid)).count();
    }

    private int getPlayerSlotLimit(Player player) {
        int max = 3;
        for (org.bukkit.permissions.PermissionAttachmentInfo info : player.getEffectivePermissions()) {
            String node = info.getPermission().toLowerCase(Locale.ROOT);
            if (info.getValue() && node.startsWith("nexossmp.auction.platz.")) {
                try {
                    max = Math.max(max, Integer.parseInt(node.substring("nexossmp.auction.platz.".length())));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return max;
    }

    private List<AuctionListing> getFilteredListings(Player viewer, boolean ownOnly, String search,
                                                     AuctionHouseMenuHolder.CategoryFilter categoryFilter,
                                                     AuctionHouseMenuHolder.PaymentFilter paymentFilter) {
        String needle = search == null ? "" : search.toLowerCase(Locale.ROOT);

        return listings.stream()
                .filter(l -> !ownOnly || l.getSellerUuid().equals(viewer.getUniqueId()))
                .filter(l -> needle.isBlank() || l.getItem().getType().name().toLowerCase(Locale.ROOT).contains(needle))
                .filter(l -> matchCategory(l.getItem().getType(), categoryFilter))
                .filter(l -> paymentFilter == AuctionHouseMenuHolder.PaymentFilter.ALL
                        || (paymentFilter == AuctionHouseMenuHolder.PaymentFilter.GELD && l.getVaultPrice() > 0)
                        || (paymentFilter == AuctionHouseMenuHolder.PaymentFilter.KRISTALLE && l.getKristalsPrice() > 0))
                .sorted(Comparator.comparingLong(AuctionListing::getCreatedAt).reversed())
                .collect(Collectors.toList());
    }

    private String paymentFilterLabel(AuctionHouseMenuHolder.PaymentFilter filter) {
        return switch (filter) {
            case ALL -> "All";
            case GELD -> "Geld";
            case KRISTALLE -> "Kristalle";
        };
    }

    private boolean matchCategory(Material material, AuctionHouseMenuHolder.CategoryFilter categoryFilter) {
        return switch (categoryFilter) {
            case ALL -> true;
            case BLOCKS -> material.isBlock();
            case ARMOR -> material.name().contains("HELMET") || material.name().contains("CHESTPLATE") || material.name().contains("LEGGINGS") || material.name().contains("BOOTS");
            case TOOLS -> material.name().contains("SWORD") || material.name().contains("PICKAXE") || material.name().contains("AXE") || material.name().contains("SHOVEL") || material.name().contains("HOE") || material.name().contains("BOW") || material.name().contains("CROSSBOW") || material.name().contains("TRIDENT");
            case FOOD -> material.isEdible();
            case ITEMS -> !material.isBlock();
        };
    }

    private ItemStack createListingItem(AuctionListing listing, Player viewer) {
        ItemStack item = listing.getItem().clone();
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }

        List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
        lore.add(ColorUtil.colorize("&8&m---------------------"));
        lore.add(ColorUtil.colorize("&bVerkäufer: &a" + listing.getSellerName()));
        lore.add(ColorUtil.colorize("&bGeld: &a" + formatCompact(listing.getVaultPrice())));
        lore.add(ColorUtil.colorize("&bKristalle: &a" + formatCompact(listing.getKristalsPrice())));
        lore.add(ColorUtil.colorize("&3Klick: Kaufen"));

        if (listing.getSellerUuid().equals(viewer.getUniqueId())) {
            lore.add(ColorUtil.colorize("&aSHIFT+Links: Entfernen"));
            lore.add(ColorUtil.colorize("&aSHIFT+Rechts: Preis +10%"));
            lore.add(ColorUtil.colorize("&aRechts: Preis -10%"));
        }

        if (viewer.hasPermission("nexossmp.auctionhouse.admin.remove")) {
            lore.add(ColorUtil.colorize("&c&lADMIN ENTFERNUNG"));
            lore.add(ColorUtil.colorize("&cSTRG + Q für Admin-Entfernung"));
        }

        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createHistoryItem(AuctionHistoryEntry entry) {
        ItemStack item = new ItemStack(entry.getMaterial());
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }

        meta.setDisplayName(ColorUtil.colorize("&3" + entry.getItemName()));
        meta.setLore(List.of(
                ColorUtil.colorize("&bGeld: &a" + formatCompact(entry.getVaultEarned())),
                ColorUtil.colorize("&bKristalle: &a" + formatCompact(entry.getKristalsEarned())),
                ColorUtil.colorize("&bKäufer: &a" + entry.getBuyerName()),
                ColorUtil.colorize("&bVerkauft am: &a" + new SimpleDateFormat("dd.MM.yyyy HH:mm").format(new Date(entry.getSoldAt())))
        ));
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createSimpleItem(Material material, String name, String... loreLines) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }

        meta.setDisplayName(ColorUtil.colorize(name));
        List<String> lore = new ArrayList<>();
        for (String loreLine : loreLines) {
            lore.add(ColorUtil.colorize(loreLine));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private int getPlayerPoints(UUID playerUuid) {
        Integer fromApi = invokePlayerPointsLook(playerUuid);
        return fromApi != null ? fromApi : plugin.getPlayerPointsStorage().getPoints(playerUuid);
    }

    private boolean takePlayerPoints(UUID playerUuid, int amount) {
        Boolean fromApi = invokePlayerPointsTake(playerUuid, amount);
        return fromApi != null ? fromApi : plugin.getPlayerPointsStorage().takePoints(playerUuid, amount);
    }

    private boolean givePlayerPoints(UUID playerUuid, int amount) {
        Boolean fromApi = invokePlayerPointsGive(playerUuid, amount);
        if (fromApi != null) {
            return fromApi;
        }
        plugin.getPlayerPointsStorage().addPoints(playerUuid, amount);
        return true;
    }

    private Integer invokePlayerPointsLook(UUID playerUuid) {
        Object api = getPlayerPointsApi();
        if (api == null) {
            return null;
        }

        try {
            Method look = api.getClass().getMethod("look", UUID.class);
            Object value = look.invoke(api, playerUuid);
            return value instanceof Number n ? n.intValue() : null;
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }

    private Boolean invokePlayerPointsTake(UUID playerUuid, int amount) {
        Object api = getPlayerPointsApi();
        if (api == null) {
            return null;
        }

        try {
            Method take = api.getClass().getMethod("take", UUID.class, int.class);
            Object value = take.invoke(api, playerUuid, amount);
            return value instanceof Boolean b ? b : null;
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }

    private Boolean invokePlayerPointsGive(UUID playerUuid, int amount) {
        Object api = getPlayerPointsApi();
        if (api == null) {
            return null;
        }

        try {
            Method give = api.getClass().getMethod("give", UUID.class, int.class);
            Object value = give.invoke(api, playerUuid, amount);
            return value instanceof Boolean b ? b : null;
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }

    private Object getPlayerPointsApi() {
        Plugin playerPointsPlugin = Bukkit.getPluginManager().getPlugin("PlayerPoints");
        if (playerPointsPlugin == null || !playerPointsPlugin.isEnabled()) {
            return null;
        }

        try {
            Method getApi = playerPointsPlugin.getClass().getMethod("getAPI");
            return getApi.invoke(playerPointsPlugin);
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }

    private void rollbackBuyerFunds(Player buyer, double vaultAmount, int kristalsAmount) {
        if (vaultAmount > 0) {
            plugin.getVaultHook().deposit(buyer, vaultAmount);
        }
        if (kristalsAmount > 0) {
            givePlayerPoints(buyer.getUniqueId(), kristalsAmount);
        }
    }


    private String formatCompact(double value) {
        double abs = Math.abs(value);
        double sign = value < 0 ? -1D : 1D;
        if (abs >= 1_000_000_000D) {
            return trim((abs / 1_000_000_000D) * sign) + "b";
        }
        if (abs >= 1_000_000D) {
            return trim((abs / 1_000_000D) * sign) + "m";
        }
        if (abs >= 1_000D) {
            return trim((abs / 1_000D) * sign) + "k";
        }

        if (Math.abs(value - Math.rint(value)) < 0.0001D) {
            return String.valueOf((long) Math.rint(value));
        }
        return String.format("%.2f", value);
    }

    private String trim(double value) {
        String out = String.format("%.1f", value);
        return out.endsWith(".0") ? out.substring(0, out.length() - 2) : out;
    }

    private void persistListings() {
        storage.saveListings(listings);
    }

    private void persistHistory() {
        storage.saveHistory(history);
    }

    private void play(Player player, Sound sound) {
        player.playSound(player.getLocation(), sound, 0.8f, 1.0f);
    }

    public enum BuyResult {
        SUCCESS,
        NOT_ENOUGH_VAULT,
        NOT_ENOUGH_KRISTALS,
        INVENTORY_FULL,
        OWN_LISTING,
        LISTING_UNAVAILABLE,
        FAILED
    }

    private record PendingSell(double price, ItemStack item) {
    }
}
