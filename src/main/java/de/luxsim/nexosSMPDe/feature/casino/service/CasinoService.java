package de.luxsim.nexosSMPDe.feature.casino.service;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import de.luxsim.nexosSMPDe.feature.casino.menu.CasinoMenuHolder;
import de.luxsim.nexosSMPDe.message.MessageService;
import de.luxsim.nexosSMPDe.util.ColorUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.block.BlockState;
import org.bukkit.block.TileState;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public final class CasinoService {

    private static final int[] REEL1 = {12, 21, 30};
    private static final int[] REEL2 = {13, 22, 31};
    private static final int[] REEL3 = {14, 23, 32};
    private static final int WIN_LEFT = 20;
    private static final int WIN_MIDDLE_1 = 21;
    private static final int WIN_MIDDLE_2 = 22;
    private static final int WIN_MIDDLE_3 = 23;
    private static final int WIN_RIGHT = 24;

    private final NexosSMPDe plugin;
    private final MessageService messages;
    private final NamespacedKey casinoBlockKey;

    private final List<SlotSymbol> allSymbols;
    private final Map<Material, SlotSymbol> winSymbols;
    private final Set<UUID> runningPlayers;
    private final Map<UUID, CasinoMenuHolder.Currency> waitingCustomBet;

    public CasinoService(NexosSMPDe plugin, MessageService messages) {
        this.plugin = plugin;
        this.messages = messages;
        this.casinoBlockKey = new NamespacedKey(plugin, "casino-block");
        this.runningPlayers = new HashSet<>();
        this.waitingCustomBet = new HashMap<>();

        SlotSymbol neth = new SlotSymbol(Material.NETHERITE_INGOT, cfg().getString("features.casino.winline.items.netherite.name", "&8&lNetherite"), cfg().getDouble("features.casino.winline.items.netherite.multiplier", 10.0), true);
        SlotSymbol dia = new SlotSymbol(Material.DIAMOND, cfg().getString("features.casino.winline.items.diamond.name", "&b&lDiamant"), cfg().getDouble("features.casino.winline.items.diamond.multiplier", 5.0), true);
        SlotSymbol eme = new SlotSymbol(Material.EMERALD, cfg().getString("features.casino.winline.items.emerald.name", "&a&lSmaragd"), cfg().getDouble("features.casino.winline.items.emerald.multiplier", 2.0), true);
        SlotSymbol gold = new SlotSymbol(Material.GOLD_INGOT, cfg().getString("features.casino.winline.items.gold.name", "&6&lGold"), cfg().getDouble("features.casino.winline.items.gold.multiplier", 1.5), true);

        this.winSymbols = Map.of(
                Material.NETHERITE_INGOT, neth,
                Material.DIAMOND, dia,
                Material.EMERALD, eme,
                Material.GOLD_INGOT, gold
        );

        this.allSymbols = List.of(
                neth, neth, neth,
                dia, dia, dia,
                eme, eme, eme,
                gold, gold, gold,
                new SlotSymbol(Material.IRON_INGOT, "&fEisen", 0.0, false),
                new SlotSymbol(Material.COPPER_INGOT, "&6Kupfer", 0.0, false),
                new SlotSymbol(Material.LAPIS_LAZULI, "&9Lapis", 0.0, false),
                new SlotSymbol(Material.COAL, "&8Kohle", 0.0, false),
                new SlotSymbol(Material.STONE, "&7Stein", 0.0, false)
        );
    }

    public void openMainMenu(Player player, int bet, CasinoMenuHolder.Currency currency) {
        int safeBet = normalizeBet(bet, currency);
        Inventory inv = Bukkit.createInventory(new CasinoMenuHolder(CasinoMenuHolder.MenuType.MAIN, safeBet, currency), 45, ColorUtil.colorize("&8&lWinLine Slot"));

        fill(inv, Material.BLACK_STAINED_GLASS_PANE, "&0 ");
        for (int slot : List.of(11, 15, 20, 24, 29, 33)) {
            inv.setItem(slot, createSimpleItem(Material.BLACK_STAINED_GLASS_PANE, "&0 "));
        }
        for (int slot : List.of(39, 40, 41)) {
            inv.setItem(slot, createSimpleItem(Material.BLACK_STAINED_GLASS_PANE, "&0 "));
        }

        renderRandomReels(inv);
        inv.setItem(WIN_LEFT, createArrowHead("&e<== WIN LINE", false));
        inv.setItem(WIN_RIGHT, createArrowHead("&eWIN LINE ==>", true));

        inv.setItem(36, createSimpleItem(Material.RED_WOOL, "&c&lEinsatz ändern", "&7Aktueller Einsatz: &e" + safeBet + " " + currencyLabel(currency), "&7Klick: Stufen/Manuell"));
        inv.setItem(38, createSimpleItem(Material.BOOK, "&b&lGewinn-Info", "&7Klicke für Multiplikatoren"));
        inv.setItem(37, createSimpleItem(Material.SUNFLOWER, "&eAktuell", "&7Einsatz: &f" + safeBet + " " + currencyLabel(currency)));

        Material startMaterial = isRunning(player.getUniqueId()) ? Material.RED_WOOL : Material.LIME_WOOL;
        String startName = isRunning(player.getUniqueId()) ? "&c&lSpiel läuft..." : "&a&lSpiel starten";
        String startLore = isRunning(player.getUniqueId()) ? "&7Bitte warte, bis die Runde beendet ist." : "&7Klicke, um mit aktuellem Einsatz zu spielen.";
        inv.setItem(42, createSimpleItem(startMaterial, startName, startLore));
        inv.setItem(44, createSimpleItem(Material.NETHER_STAR, "&bWährung: &a" + currencyLabel(currency), "&eKlick: Wechseln"));

        player.openInventory(inv);
    }

    public void openBetSelectMenu(Player player, int currentBet, CasinoMenuHolder.Currency currency) {
        int normalized = normalizeBet(currentBet, currency);
        Inventory inv = Bukkit.createInventory(new CasinoMenuHolder(CasinoMenuHolder.MenuType.BET_SELECT, normalized, currency), 27, ColorUtil.colorize("&8&lEinsatz wählen"));
        fill(inv, Material.BLACK_STAINED_GLASS_PANE, "&0 ");

        inv.setItem(4, createSimpleItem(Material.SUNFLOWER, "&eAktueller Einsatz", "&f" + normalized + " " + currencyLabel(currency)));
        inv.setItem(10, createSimpleItem(Material.GOLD_NUGGET, "&e100", "&7Schnellauswahl"));
        inv.setItem(12, createSimpleItem(Material.GOLD_INGOT, "&e500", "&7Schnellauswahl"));
        inv.setItem(14, createSimpleItem(Material.GOLD_BLOCK, "&e1000", "&7Schnellauswahl"));
        inv.setItem(16, createSimpleItem(Material.PAPER, "&bManuell eingeben", "&7Schreibe Zahl in Chat"));
        inv.setItem(22, createSimpleItem(Material.ARROW, "&aZurück"));
        player.openInventory(inv);
    }

    public void openInfoMenu(Player player, int bet, CasinoMenuHolder.Currency currency) {
        Inventory inv = Bukkit.createInventory(new CasinoMenuHolder(CasinoMenuHolder.MenuType.INFO, normalizeBet(bet, currency), currency), 27, ColorUtil.colorize("&8&lWinLine Gewinne"));
        fill(inv, Material.BLACK_STAINED_GLASS_PANE, "&0 ");

        inv.setItem(4, createSimpleItem(Material.BOOK, "&b&lGewinntabelle", "&7Drei gleiche Symbole auf der WinLine"));
        inv.setItem(10, winItem(Material.NETHERITE_INGOT));
        inv.setItem(11, winItem(Material.DIAMOND));
        inv.setItem(12, winItem(Material.EMERALD));
        inv.setItem(13, winItem(Material.GOLD_INGOT));

        inv.setItem(15, createSimpleItem(Material.IRON_INGOT, "&fNiete: Eisen"));
        inv.setItem(16, createSimpleItem(Material.COPPER_INGOT, "&6Niete: Kupfer"));
        inv.setItem(17, createSimpleItem(Material.LAPIS_LAZULI, "&9Niete: Lapis"));

        inv.setItem(22, createSimpleItem(Material.ARROW, "&aZurück"));
        player.openInventory(inv);
    }

    public void startSpin(Player player, int bet, CasinoMenuHolder.Currency currency) {
        UUID uuid = player.getUniqueId();
        if (runningPlayers.contains(uuid)) {
            return;
        }

        int safeBet = normalizeBet(bet, currency);
        if (!takeStake(player, safeBet, currency)) {
            player.sendMessage(messages.withPrefix("casino.not-enough", plugin.getSettings())
                    .replace("%currency%", currencyLabel(currency))
                    .replace("%amount%", String.valueOf(safeBet)));
            return;
        }

        runningPlayers.add(uuid);
        openMainMenu(player, safeBet, currency);

        final SlotSymbol finalA = roll();
        final SlotSymbol finalB = roll();
        final SlotSymbol finalC = roll();

        new BukkitRunnable() {
            int tick = 0;
            boolean stop1 = false;
            boolean stop2 = false;
            boolean stop3 = false;

            @Override
            public void run() {
                if (!player.isOnline()) {
                    runningPlayers.remove(uuid);
                    cancel();
                    return;
                }

                Inventory inv = player.getOpenInventory().getTopInventory();
                if (!(inv.getHolder() instanceof CasinoMenuHolder holder) || holder.getType() != CasinoMenuHolder.MenuType.MAIN) {
                    openMainMenu(player, safeBet, currency);
                    inv = player.getOpenInventory().getTopInventory();
                }

                if (!stop1) spinColumn(inv, REEL1);
                if (!stop2) spinColumn(inv, REEL2);
                if (!stop3) spinColumn(inv, REEL3);

                if (tick == 20) {
                    setColumnFinal(inv, REEL1, finalA);
                    stop1 = true;
                }
                if (tick == 35) {
                    setColumnFinal(inv, REEL2, finalB);
                    stop2 = true;
                }
                if (tick == 50) {
                    setColumnFinal(inv, REEL3, finalC);
                    stop3 = true;
                }

                if (stop1 && stop2 && stop3) {
                    finishRound(player, safeBet, currency, finalA, finalB, finalC);
                    runningPlayers.remove(uuid);
                    cancel();
                }

                tick++;
            }
        }.runTaskTimer(plugin, 0L, 2L);
    }

    private void finishRound(Player player, int bet, CasinoMenuHolder.Currency currency, SlotSymbol a, SlotSymbol b, SlotSymbol c) {
        double multiplier = 0.0;
        boolean consolation = false;

        if (a.material() == b.material() && b.material() == c.material()) {
            SlotSymbol win = winSymbols.get(a.material());
            if (win != null) {
                multiplier = win.multiplier();
            }
        } else {
            Material pairMaterial = null;
            if (a.material() == b.material()) {
                pairMaterial = a.material();
            } else if (b.material() == c.material()) {
                pairMaterial = b.material();
            } else if (a.material() == c.material()) {
                pairMaterial = a.material();
            }

            if (pairMaterial != null && winSymbols.containsKey(pairMaterial)) {
                multiplier = 0.25D;
                consolation = true;
            }
        }

        if (multiplier > 0.0) {
            int payout = Math.max(1, (int) Math.round(bet * multiplier));
            payout(player, payout, currency);
            String actionBar = messages.get(consolation ? "casino.actionbar-consolation" : "casino.actionbar-win")
                    .replace("%amount%", String.valueOf(payout))
                    .replace("%currency%", currencyLabel(currency));
            player.sendActionBar(Component.text(ColorUtil.colorize(actionBar)));
            player.sendMessage(messages.withPrefix("casino.win", plugin.getSettings())
                    .replace("%amount%", String.valueOf(payout))
                    .replace("%currency%", currencyLabel(currency))
                    .replace("%multiplier%", String.valueOf(multiplier)));
            player.playSound(player.getLocation(), consolation ? Sound.ENTITY_EXPERIENCE_ORB_PICKUP : Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
        } else {
            player.sendActionBar(Component.text(ColorUtil.colorize(messages.get("casino.actionbar-lose"))));
            player.sendMessage(messages.withPrefix("casino.lose", plugin.getSettings())
                    .replace("%amount%", String.valueOf(bet))
                    .replace("%currency%", currencyLabel(currency)));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
        }

        openMainMenu(player, bet, currency);
    }

    private void spinColumn(Inventory inv, int[] slots) {
        for (int slot : slots) {
            SlotSymbol random = roll();
            inv.setItem(slot, createSimpleItem(random.material(), random.displayName(), randomLore(random)));
        }
    }

    private void setColumnFinal(Inventory inv, int[] slots, SlotSymbol symbol) {
        for (int slot : slots) {
            inv.setItem(slot, createSimpleItem(symbol.material(), symbol.displayName(), randomLore(symbol)));
        }
    }

    private List<String> randomLore(SlotSymbol symbol) {
        if (symbol.multiplier() > 0) {
            return List.of(ColorUtil.colorize("&7Multiplikator: &a x" + symbol.multiplier()));
        }
        return List.of(ColorUtil.colorize("&7Niete"));
    }

    public void beginCustomBetInput(Player player, CasinoMenuHolder.Currency currency) {
        waitingCustomBet.put(player.getUniqueId(), currency);
        player.closeInventory();
        player.sendMessage(messages.withPrefix("casino.enter-bet-chat", plugin.getSettings()));
    }

    public boolean handleCustomBetChat(Player player, String message) {
        CasinoMenuHolder.Currency currency = waitingCustomBet.remove(player.getUniqueId());
        if (currency == null) {
            return false;
        }

        int value;
        try {
            value = Integer.parseInt(message.trim());
        } catch (NumberFormatException ex) {
            player.sendMessage(messages.withPrefix("casino.invalid-bet", plugin.getSettings()));
            openMainMenu(player, defaultBet(currency), currency);
            return true;
        }

        openMainMenu(player, normalizeBet(value, currency), currency);
        return true;
    }

    public boolean isWaitingCustomBet(UUID uuid) {
        return waitingCustomBet.containsKey(uuid);
    }

    public boolean isRunning(UUID uuid) {
        return runningPlayers.contains(uuid);
    }

    public int normalizeBet(int bet, CasinoMenuHolder.Currency currency) {
        int min = Math.max(1, cfg().getInt("features.casino.min-bet", 100));
        return Math.max(min, Math.min(maxBet(currency), bet));
    }

    public int maxBet(CasinoMenuHolder.Currency currency) {
        if (currency == CasinoMenuHolder.Currency.GELD) {
            return Math.max(1, cfg().getInt("features.casino.max-bet-money", 20000));
        }
        return Math.max(1, cfg().getInt("features.casino.max-bet-kristals", 10000));
    }

    public CasinoMenuHolder.Currency defaultCurrency() {
        String raw = cfg().getString("features.casino.default-currency", "GELD");
        return "KRISTALLE".equalsIgnoreCase(raw) ? CasinoMenuHolder.Currency.KRISTALLE : CasinoMenuHolder.Currency.GELD;
    }

    public int defaultBet(CasinoMenuHolder.Currency currency) {
        return normalizeBet(cfg().getInt("features.casino.base-bet", 100), currency);
    }

    private boolean takeStake(Player player, int amount, CasinoMenuHolder.Currency currency) {
        if (currency == CasinoMenuHolder.Currency.GELD) {
            return plugin.getVaultHook().hasBalance(player, amount) && plugin.getVaultHook().withdraw(player, amount);
        }

        int points = getPlayerPoints(player.getUniqueId());
        return points >= amount && takePlayerPoints(player.getUniqueId(), amount);
    }

    private void payout(Player player, int amount, CasinoMenuHolder.Currency currency) {
        if (currency == CasinoMenuHolder.Currency.GELD) {
            plugin.getVaultHook().deposit(player, amount);
            return;
        }

        givePlayerPoints(player.getUniqueId(), amount);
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

    public ItemStack createCasinoBlockItem() {
        Material material = parseMachineMaterial();
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ColorUtil.colorize(cfg().getString("features.casino.machine-block-name", "&6&lWinLine Block")));
            meta.setLore(List.of(ColorUtil.colorize("&7Rechtsklick öffnet die WinLine Slot-Maschine.")));
            meta.getPersistentDataContainer().set(casinoBlockKey, PersistentDataType.BYTE, (byte) 1);
            item.setItemMeta(meta);
        }
        return item;
    }

    public boolean isCasinoBlockItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        return meta != null && meta.getPersistentDataContainer().has(casinoBlockKey, PersistentDataType.BYTE);
    }

    public void markPlacedCasinoBlock(BlockState state) {
        if (state instanceof TileState tileState) {
            tileState.getPersistentDataContainer().set(casinoBlockKey, PersistentDataType.BYTE, (byte) 1);
            tileState.update(true, false);
        }
    }

    public boolean isCasinoBlock(BlockState state) {
        if (!(state instanceof TileState tileState)) {
            return false;
        }
        Byte value = tileState.getPersistentDataContainer().get(casinoBlockKey, PersistentDataType.BYTE);
        return value != null && value == (byte) 1;
    }

    private SlotSymbol roll() {
        return allSymbols.get(ThreadLocalRandom.current().nextInt(allSymbols.size()));
    }

    private ItemStack winItem(Material material) {
        SlotSymbol s = winSymbols.get(material);
        return createSimpleItem(material, s.displayName(), "&7Multiplikator: &a x" + s.multiplier());
    }

    private ItemStack createArrowHead(String name, boolean left) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        ItemMeta rawMeta = head.getItemMeta();
        if (rawMeta instanceof SkullMeta meta) {
            OfflinePlayer op = Bukkit.getOfflinePlayer(left ? "MHF_ArrowLeft" : "MHF_ArrowRight");
            if (op != null) {
                meta.setOwningPlayer(op);
            }
            meta.setDisplayName(ColorUtil.colorize(name));
            head.setItemMeta(meta);
            return head;
        }
        return createSimpleItem(Material.SPECTRAL_ARROW, name);
    }

    private Material parseMachineMaterial() {
        try {
            return Material.valueOf(cfg().getString("features.casino.machine-block-material", "BARREL").toUpperCase());
        } catch (Exception ignored) {
            return Material.BARREL;
        }
    }

    private String currencyLabel(CasinoMenuHolder.Currency currency) {
        return currency == CasinoMenuHolder.Currency.GELD ? "$" : "Kristalle";
    }

    private void renderRandomReels(Inventory inv) {
        spinColumn(inv, REEL1);
        spinColumn(inv, REEL2);
        spinColumn(inv, REEL3);
    }

    private void fill(Inventory inventory, Material material, String name) {
        for (int i = 0; i < inventory.getSize(); i++) {
            inventory.setItem(i, createSimpleItem(material, name));
        }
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

    private ItemStack createSimpleItem(Material material, String name, List<String> loreLines) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }
        meta.setDisplayName(ColorUtil.colorize(name));
        meta.setLore(loreLines);
        item.setItemMeta(meta);
        return item;
    }

    private FileConfiguration cfg() {
        return plugin.getConfig();
    }

    private record SlotSymbol(Material material, String displayName, double multiplier, boolean win) {
    }
}
