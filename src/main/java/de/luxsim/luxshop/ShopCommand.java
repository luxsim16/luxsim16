package de.luxsim.luxshop;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class ShopCommand implements CommandExecutor, TabCompleter, Listener {
    private static final List<String> SUBCOMMANDS = List.of("reload");

    private final Luxshop plugin;
    private final NamespacedKey itemKey;
    private final NamespacedKey backKey;
    private final NamespacedKey closeKey;
    private final NamespacedKey amountKey;
    private final NamespacedKey adjustKey;

    public ShopCommand(Luxshop plugin) {
        this.plugin = plugin;
        this.itemKey = new NamespacedKey(plugin, "shop_item");
        this.backKey = new NamespacedKey(plugin, "shop_back");
        this.closeKey = new NamespacedKey(plugin, "shop_close");
        this.amountKey = new NamespacedKey(plugin, "shop_amount");
        this.adjustKey = new NamespacedKey(plugin, "shop_adjust");

        Bukkit.getScheduler().runTaskTimer(plugin, this::refreshOpenMoneyDisplays, 20L, 20L);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                plugin.sendMessage(sender, "only-players");
                return true;
            }
            openMainShopGui(player);
            return true;
        }

        if (args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("shop.admin")) {
                plugin.sendMessage(sender, "no-permission");
                return true;
            }
            plugin.reloadShopPrices();
            plugin.sendMessage(sender, "shop-reloaded");
            return true;
        }

        plugin.sendMessage(sender, "unknown-subcommand");
        return true;
    }

    private void openMainShopGui(Player player) {
        ConfigurationSection guiMain = plugin.getConfig().getConfigurationSection("shop-gui.main");
        if (guiMain == null) {
            plugin.sendMessage(player, "missing-main-gui");
            return;
        }

        int rows = clampRows(guiMain.getInt("rows", 3));
        String title = colorize(guiMain.getString("title", "&8Shop"));
        Inventory inv = Bukkit.createInventory(new MainShopHolder(), rows * 9, title);

        applyFillItem(inv, guiMain.getConfigurationSection("fill-item"));

        ConfigurationSection categories = plugin.getConfig().getConfigurationSection("categories");
        if (categories != null) {
            for (String categoryKey : categories.getKeys(false)) {
                ConfigurationSection category = categories.getConfigurationSection(categoryKey);
                if (category == null) {
                    continue;
                }

                int slot = category.getInt("gui-slot", -1);
                if (slot < 0 || slot >= inv.getSize()) {
                    continue;
                }

                Material iconMaterial = parseMaterial(category.getString("icon-material", "CHEST"), Material.CHEST);
                String displayName = colorize(category.getString("name", "&e" + categoryKey));
                List<String> lore = colorizeList(category.getStringList("icon-lore"));

                ItemStack icon = createItem(iconMaterial, displayName, lore);
                ItemMeta meta = icon.getItemMeta();
                if (meta != null) {
                    meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, "category:" + categoryKey);
                    icon.setItemMeta(meta);
                }

                inv.setItem(slot, icon);
            }
        }

        placeMainControls(inv, guiMain, player);
        player.openInventory(inv);
    }

    private void openCategoryGui(Player player, String categoryKey) {
        ConfigurationSection category = plugin.getConfig().getConfigurationSection("categories." + categoryKey);
        ConfigurationSection categoryGui = plugin.getConfig().getConfigurationSection("shop-gui.category");
        if (category == null || categoryGui == null) {
            plugin.sendMessage(player, "missing-category-gui", Map.of("category", categoryKey));
            return;
        }

        int rows = clampRows(categoryGui.getInt("rows", 3));
        String rawTitle = categoryGui.getString("title", "&8%category_name%");
        String categoryName = colorize(category.getString("name", categoryKey));
        String cleanCategoryName = ChatColor.stripColor(categoryName) == null ? categoryKey : ChatColor.stripColor(categoryName);
        String title = colorize(rawTitle.replace("%category_key%", categoryKey).replace("%category_name%", cleanCategoryName));

        Inventory inv = Bukkit.createInventory(new CategoryShopHolder(categoryKey), rows * 9, title);
        applyFillItem(inv, categoryGui.getConfigurationSection("fill-item"));

        ConfigurationSection items = category.getConfigurationSection("items");
        if (items != null) {
            for (String itemId : items.getKeys(false)) {
                ConfigurationSection itemCfg = items.getConfigurationSection(itemId);
                if (itemCfg == null) {
                    continue;
                }

                int slot = itemCfg.getInt("slot", -1);
                if (slot < 0 || slot >= inv.getSize()) {
                    continue;
                }

                double price = itemCfg.getDouble("price", -1);
                if (price <= 0) {
                    continue;
                }

                Material displayMaterial = plugin.getDisplayItemMaterial(categoryKey, itemId);
                int amount = Math.max(1, Math.min(displayMaterial.getMaxStackSize(), itemCfg.getInt("amount", 1)));
                String itemName = colorize(itemCfg.getString("name", plugin.getConfiguredItemName(categoryKey, itemId)));
                List<String> lore = buildCategoryItemLore(categoryKey, itemCfg, price);

                ItemStack icon = createItem(displayMaterial, itemName, lore);
                icon.setAmount(amount);
                ItemMeta meta = icon.getItemMeta();
                if (meta != null) {
                    meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, "item:" + itemId);
                    icon.setItemMeta(meta);
                }

                inv.setItem(slot, icon);
            }
        }

        placeMoneyItem(inv, categoryGui.getConfigurationSection("money-item"), player);

        ConfigurationSection back = categoryGui.getConfigurationSection("back-item");
        if (back != null) {
            int backSlot = resolveUserSlot(back.getInt("slot", inv.getSize()), inv.getSize());
            if (backSlot >= 0 && backSlot < inv.getSize()) {
                Material mat = parseMaterial(back.getString("material", "ARROW"), Material.ARROW);
                String name = colorize(back.getString("name", "&cZurück"));
                List<String> lore = colorizeList(back.getStringList("lore"));
                ItemStack backItem = createItem(mat, name, lore);
                ItemMeta meta = backItem.getItemMeta();
                if (meta != null) {
                    meta.getPersistentDataContainer().set(backKey, PersistentDataType.BYTE, (byte) 1);
                    backItem.setItemMeta(meta);
                }
                inv.setItem(backSlot, backItem);
            }
        }

        player.openInventory(inv);
        playConfiguredSound(player, "sounds.category-open", Sound.UI_BUTTON_CLICK, 1.0f, 1.1f);
    }

    private void openAmountGui(Player player, String categoryKey, String itemId, int selectedAmount) {
        ConfigurationSection amountGui = plugin.getConfig().getConfigurationSection("shop-gui.amount");
        if (amountGui == null) {
            plugin.sendMessage(player, "missing-amount-gui");
            return;
        }

        int rows = clampRows(amountGui.getInt("rows", 3));
        String rawTitle = amountGui.getString("title", "&8Menge: %item%");
        String configuredName = plugin.getConfiguredItemName(categoryKey, itemId);
        String plainName = ChatColor.stripColor(colorize(configuredName));
        String title = colorize(rawTitle.replace("%item%", plainName == null ? itemId.toLowerCase().replace('_', ' ') : plainName));

        Material previewMaterial = plugin.getDisplayItemMaterial(categoryKey, itemId);
        int maxBuy = Math.max(1, Math.min(64, previewMaterial.getMaxStackSize() * 4));
        int amount = Math.max(1, Math.min(maxBuy, selectedAmount));

        Inventory inv = Bukkit.createInventory(new AmountShopHolder(categoryKey, itemId, amount), rows * 9, title);
        applyFillItem(inv, amountGui.getConfigurationSection("fill-item"));
        placeMoneyItem(inv, amountGui.getConfigurationSection("money-item"), player);

        int centerSlot = resolveUserSlot(14, inv.getSize());
        Double unitPrice = plugin.getItemPrice(categoryKey, itemId);
        double totalPrice = unitPrice == null ? 0 : unitPrice * amount;

        
        ItemStack centerItem = new ItemStack(previewMaterial, Math.max(1, Math.min(previewMaterial.getMaxStackSize(), amount)));
        ItemMeta centerMeta = centerItem.getItemMeta();
        if (centerMeta != null) {
            
            centerMeta.setDisplayName(colorize(amountGui.getString("buy-item.name", "&eKaufe %amount%x %item%")
                    .replace("%amount%", String.valueOf(amount))
                    .replace("%item%", configuredName)));
            centerMeta.setLore(List.of(
                    colorize("&7Ausgewählte Menge: &f" + amount),
                    colorize("&7Gesamtpreis: &a" + plugin.formatPriceForCategory(categoryKey, totalPrice)),
                    colorize("&8"),
                    colorize("&e▶ Klicken zum Kaufen")
            ));
            centerMeta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, "amount_item:" + itemId);
            centerMeta.getPersistentDataContainer().set(amountKey, PersistentDataType.INTEGER, amount);
            centerItem.setItemMeta(centerMeta);
        }
        inv.setItem(centerSlot, centerItem);

        placeAdjustButton(inv, 10, -64, amount);
        placeAdjustButton(inv, 11, -10, amount);
        placeAdjustButton(inv, 12, -1, amount);
        placeAdjustButton(inv, 16, 1, amount);
        placeAdjustButton(inv, 17, 10, amount);
        placeAdjustButton(inv, 18, 64, amount);

        ConfigurationSection back = amountGui.getConfigurationSection("back-item");
        if (back != null) {
            int backSlot = resolveUserSlot(back.getInt("slot", inv.getSize()), inv.getSize());
            if (backSlot >= 0 && backSlot < inv.getSize()) {
                Material mat = parseMaterial(back.getString("material", "RED_STAINED_GLASS_PANE"), Material.RED_STAINED_GLASS_PANE);
                String name = colorize(back.getString("name", "&cZurück"));
                List<String> lore = colorizeList(back.getStringList("lore"));
                ItemStack backItem = createItem(mat, name, lore);
                ItemMeta meta = backItem.getItemMeta();
                if (meta != null) {
                    meta.getPersistentDataContainer().set(backKey, PersistentDataType.BYTE, (byte) 1);
                    backItem.setItemMeta(meta);
                }
                inv.setItem(backSlot, backItem);
            }
        }

        player.openInventory(inv);
    }

    private void placeAdjustButton(Inventory inv, int userSlot, int delta, int currentAmount) {
        int slot = resolveUserSlot(userSlot, inv.getSize());
        if (slot < 0 || slot >= inv.getSize()) {
            return;
        }

        boolean positive = delta > 0;
        Material mat = positive ? Material.LIME_STAINED_GLASS_PANE : Material.RED_STAINED_GLASS_PANE;
        String prefix = positive ? "+" : "";
        ItemStack button = createItem(mat,
                colorize((positive ? "&a" : "&c") + prefix + delta),
                List.of(
                        colorize("&7Aktuell: &f" + currentAmount),
                        colorize("&7Klicken zum Ändern")
                ));

        ItemMeta meta = button.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, "amount_adjust");
            meta.getPersistentDataContainer().set(adjustKey, PersistentDataType.INTEGER, delta);
            button.setItemMeta(meta);
        }

        inv.setItem(slot, button);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        InventoryHolder holder = event.getInventory().getHolder();
        if (!(holder instanceof MainShopHolder) && !(holder instanceof CategoryShopHolder) && !(holder instanceof AmountShopHolder)) {
            return;
        }

        event.setCancelled(true);

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType().isAir()) {
            return;
        }

        ItemMeta meta = clicked.getItemMeta();
        if (meta == null) {
            return;
        }

        if (meta.getPersistentDataContainer().has(closeKey, PersistentDataType.BYTE)) {
            player.closeInventory();
            return;
        }

        if (meta.getPersistentDataContainer().has(backKey, PersistentDataType.BYTE)) {
            if (holder instanceof AmountShopHolder amountHolder) {
                openCategoryGui(player, amountHolder.getCategory());
            } else {
                openMainShopGui(player);
                playConfiguredSound(player, "sounds.category-open", Sound.UI_BUTTON_CLICK, 1.0f, 1.1f);
            }
            return;
        }

        if (holder instanceof MainShopHolder) {
            String data = meta.getPersistentDataContainer().get(itemKey, PersistentDataType.STRING);
            if (data != null && data.startsWith("category:")) {
                openCategoryGui(player, data.substring("category:".length()));
            }
            return;
        }

        if (holder instanceof CategoryShopHolder categoryHolder) {
            String data = meta.getPersistentDataContainer().get(itemKey, PersistentDataType.STRING);
            if (data != null && data.startsWith("item:")) {
                String itemId = data.substring("item:".length());
                if (!itemId.isBlank()) {
                    openAmountGui(player, categoryHolder.getCategory(), itemId, 1);
                }
            }
            return;
        }

        if (holder instanceof AmountShopHolder amountHolder) {
            String data = meta.getPersistentDataContainer().get(itemKey, PersistentDataType.STRING);
            if (data == null) {
                return;
            }

            if (data.equals("amount_adjust")) {
                Integer delta = meta.getPersistentDataContainer().get(adjustKey, PersistentDataType.INTEGER);
                if (delta == null) {
                    return;
                }
                openAmountGui(player, amountHolder.getCategory(), amountHolder.getItemId(), amountHolder.getSelectedAmount() + delta);
                return;
            }

            Integer amount = meta.getPersistentDataContainer().get(amountKey, PersistentDataType.INTEGER);
            if (!data.startsWith("amount_item:") || amount == null) {
                return;
            }

            String itemId = data.substring("amount_item:".length());
            if (itemId.isBlank()) {
                return;
            }

            handleBuy(player, amountHolder.getCategory(), itemId, amount);
            refreshMoneyDisplayFor(player, event.getInventory(), holder);
            openAmountGui(player, amountHolder.getCategory(), amountHolder.getItemId(), amount);
        }
    }

    private void refreshOpenMoneyDisplays() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            Inventory top = player.getOpenInventory().getTopInventory();
            if (top == null) {
                continue;
            }

            InventoryHolder holder = top.getHolder();
            refreshMoneyDisplayFor(player, top, holder);
        }
    }

    private void refreshMoneyDisplayFor(Player player, Inventory inventory, InventoryHolder holder) {
        if (holder instanceof MainShopHolder) {
            ConfigurationSection guiMain = plugin.getConfig().getConfigurationSection("shop-gui.main");
            if (guiMain != null) {
                placeMoneyItem(inventory, guiMain.getConfigurationSection("money-item"), player);
            }
            return;
        }

        if (holder instanceof CategoryShopHolder) {
            ConfigurationSection categoryGui = plugin.getConfig().getConfigurationSection("shop-gui.category");
            if (categoryGui != null) {
                placeMoneyItem(inventory, categoryGui.getConfigurationSection("money-item"), player);
            }
            return;
        }

        if (holder instanceof AmountShopHolder) {
            ConfigurationSection amountGui = plugin.getConfig().getConfigurationSection("shop-gui.amount");
            if (amountGui != null) {
                placeMoneyItem(inventory, amountGui.getConfigurationSection("money-item"), player);
            }
        }
    }

    private void handleBuy(Player player, String categoryKey, String itemId, int amount) {
        Material previewMaterial = plugin.getDisplayItemMaterial(categoryKey, itemId);
        int maxBuy = Math.max(1, Math.min(64, previewMaterial.getMaxStackSize() * 4));
        if (amount < 1 || amount > maxBuy) {
            plugin.sendMessage(player, "amount-range", Map.of("min", "1", "max", String.valueOf(maxBuy)));
            return;
        }

        Double unitPrice = plugin.getItemPrice(categoryKey, itemId);
        if (unitPrice == null) {
            plugin.sendMessage(player, "item-not-sold");
            return;
        }

        double totalCost = unitPrice * amount;

        if (!plugin.hasBalance(player, totalCost, categoryKey)) {
            plugin.sendMessage(player, "not-enough-money", Map.of(
                    "required", plugin.formatPriceForCategory(categoryKey, totalCost),
                    "balance", plugin.formatPriceForCategory(categoryKey, plugin.getBalance(player, categoryKey))
            ));
            return;
        }

        List<String> commands = plugin.getPurchaseCommands(categoryKey, itemId);
        Material rewardMaterial = plugin.getRewardItemMaterial(categoryKey, itemId);
        if (rewardMaterial == null && commands.isEmpty()) {
            plugin.sendMessage(player, "nothing-configured");
            return;
        }

        if (rewardMaterial != null) {
            Map<Integer, ItemStack> leftovers = player.getInventory().addItem(new ItemStack(rewardMaterial, amount));
            if (!leftovers.isEmpty()) {
                plugin.sendMessage(player, "inventory-full");
                return;
            }
        }

        String withdrawError = plugin.withdrawBalance(player, totalCost, categoryKey);
        if (withdrawError != null) {
            if (rewardMaterial != null) {
                player.getInventory().removeItem(new ItemStack(rewardMaterial, amount));
            }
            plugin.sendMessage(player, "payment-failed", Map.of("error", withdrawError));
            return;
        }

        String configuredName = ChatColor.stripColor(colorize(plugin.getConfiguredItemName(categoryKey, itemId)));
        plugin.sendMessage(player, "purchase-success", Map.of(
                "amount", String.valueOf(amount),
                "item", configuredName == null ? itemId : configuredName,
                "price", plugin.formatPriceForCategory(categoryKey, totalCost)
        ));
        plugin.logPurchase(player.getName(), categoryKey, itemId, amount, totalCost);
        executePurchaseCommands(player, itemId, amount, totalCost, commands);
        playConfiguredSound(player, "sounds.purchase-success", Sound.ENTITY_PLAYER_LEVELUP, 0.35f, 1.2f);
    }

    private void executePurchaseCommands(Player player, String itemId, int amount, double totalCost, List<String> commands) {
        if (commands.isEmpty()) {
            return;
        }

        String playerName = player.getName();
        String item = itemId;
        String amountText = String.valueOf(amount);
        String totalPrice = String.format(java.util.Locale.ROOT, "%.2f", totalCost);

        for (String rawCommand : commands) {
            String command = rawCommand
                    .replace("%player%", playerName)
                    .replace("%item%", item)
                    .replace("%amount%", amountText)
                    .replace("%total_price%", totalPrice)
                    .trim();

            if (command.startsWith("/")) {
                command = command.substring(1);
            }
            if (command.isEmpty()) {
                continue;
            }

            command = scaleLastNumericToken(command, amount);
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
        }
    }

    private String scaleLastNumericToken(String command, int amount) {
        if (amount <= 1 || command.isBlank()) {
            return command;
        }

        Matcher matcher = Pattern.compile("-?\\d+(?:\\.\\d+)?").matcher(command);
        int start = -1;
        int end = -1;
        String token = null;

        while (matcher.find()) {
            start = matcher.start();
            end = matcher.end();
            token = matcher.group();
        }

        if (token == null) {
            return command;
        }

        try {
            BigDecimal base = new BigDecimal(token);
            BigDecimal scaled = base.multiply(BigDecimal.valueOf(amount));
            String replacement = scaled.stripTrailingZeros().toPlainString();
            return command.substring(0, start) + replacement + command.substring(end);
        } catch (NumberFormatException ignored) {
            return command;
        }
    }

    private List<String> buildCategoryItemLore(String categoryKey, ConfigurationSection itemCfg, double price) {
        List<String> lore = new ArrayList<>();
        List<String> configuredLore = itemCfg.getStringList("lore");

        lore.add(colorize("&7Preis: &a" + plugin.formatPriceForCategory(categoryKey, price)));
        if (!configuredLore.isEmpty()) {
            for (String line : configuredLore) {
                lore.add(colorize(line.replace("%price%", plugin.formatPriceForCategory(categoryKey, price))));
            }
        }

        lore.add(colorize("&8"));
        lore.add(colorize("&e▶ Klicke für Mengenauswahl"));
        lore.add(colorize("&7Bis zu &f64&7 pro Kauf möglich"));
        return lore;
    }

    private void playConfiguredSound(Player player, String path, Sound fallback, float defaultVolume, float defaultPitch) {
        String raw = plugin.getConfig().getString(path + ".name", fallback.name());
        float volume = (float) plugin.getConfig().getDouble(path + ".volume", defaultVolume);
        float pitch = (float) plugin.getConfig().getDouble(path + ".pitch", defaultPitch);

        Sound sound;
        try {
            sound = Sound.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException ignored) {
            sound = fallback;
        }

        player.playSound(player.getLocation(), sound, volume, pitch);
    }


    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return SUBCOMMANDS.stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }

        return List.of();
    }

    private void placeMainControls(Inventory inv, ConfigurationSection guiMain, Player player) {
        placeMoneyItem(inv, guiMain.getConfigurationSection("money-item"), player);

        ConfigurationSection closeCfg = guiMain.getConfigurationSection("close-item");
        if (closeCfg == null || !closeCfg.getBoolean("enabled", false)) {
            return;
        }

        int slot = resolveUserSlot(closeCfg.getInt("slot", inv.getSize()), inv.getSize());
        if (slot < 0 || slot >= inv.getSize()) {
            return;
        }

        Material material = parseMaterial(closeCfg.getString("material", "BARRIER"), Material.BARRIER);
        String name = colorize(closeCfg.getString("name", "&cSchließen"));
        List<String> lore = colorizeList(closeCfg.getStringList("lore"));

        ItemStack closeItem = createItem(material, name, lore);
        ItemMeta meta = closeItem.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(closeKey, PersistentDataType.BYTE, (byte) 1);
            closeItem.setItemMeta(meta);
        }

        inv.setItem(slot, closeItem);
    }

    private void placeMoneyItem(Inventory inv, ConfigurationSection moneyCfg, Player player) {
        if (moneyCfg == null || !moneyCfg.getBoolean("enabled", false)) {
            return;
        }

        int slot = resolveUserSlot(moneyCfg.getInt("slot", inv.getSize() - 1), inv.getSize());
        if (slot < 0 || slot >= inv.getSize()) {
            return;
        }

        Material material = parseMaterial(moneyCfg.getString("material", "SUNFLOWER"), Material.SUNFLOWER);
        double balance = plugin.getBalance(player);
        String money = plugin.formatPrice(balance);
        String name = colorize(moneyCfg.getString("name", "&6&lDein Kontostand").replace("%money%", money));

        List<String> lore = new ArrayList<>();
        for (String line : moneyCfg.getStringList("lore")) {
            lore.add(colorize(line.replace("%money%", money)));
        }

        ItemStack moneyItem = createItem(material, name, lore);
        inv.setItem(slot, moneyItem);
    }

    private int resolveUserSlot(int configuredSlot, int inventorySize) {
        if (configuredSlot >= 1 && configuredSlot <= inventorySize) {
            return configuredSlot - 1;
        }
        if (configuredSlot >= 0 && configuredSlot < inventorySize) {
            return configuredSlot;
        }
        return -1;
    }

    private void applyFillItem(Inventory inv, ConfigurationSection fillCfg) {
        Material material = Material.GRAY_STAINED_GLASS_PANE;
        String name = " ";
        List<String> lore = List.of();

        if (fillCfg != null) {
            material = parseMaterial(fillCfg.getString("material", "GRAY_STAINED_GLASS_PANE"), Material.GRAY_STAINED_GLASS_PANE);
            name = fillCfg.getString("name", " ");
            lore = fillCfg.getStringList("lore");
        }

        ItemStack filler = createItem(material, colorize(name), colorizeList(lore));
        for (int i = 0; i < inv.getSize(); i++) {
            if (inv.getItem(i) == null || inv.getItem(i).getType().isAir()) {
                inv.setItem(i, filler);
            }
        }
    }

    private ItemStack createItem(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            if (!lore.isEmpty()) {
                meta.setLore(lore);
            }
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            item.setItemMeta(meta);
        }
        return item;
    }

    private Material parseMaterial(String input, Material fallback) {
        Material material = Material.matchMaterial(input == null ? "" : input);
        return material == null ? fallback : material;
    }

    private int clampRows(int rows) {
        return Math.max(1, Math.min(6, rows));
    }

    private String colorize(String text) {
        return ChatColor.translateAlternateColorCodes('&', text == null ? "" : text);
    }

    private List<String> colorizeList(List<String> input) {
        return input.stream().map(this::colorize).collect(Collectors.toList());
    }

    private static final class MainShopHolder implements InventoryHolder {
        @Override
        public Inventory getInventory() {
            return null;
        }
    }

    private static final class CategoryShopHolder implements InventoryHolder {
        private final String category;

        private CategoryShopHolder(String category) {
            this.category = category;
        }

        @Override
        public Inventory getInventory() {
            return null;
        }

        public String getCategory() {
            return category;
        }
    }

    private static final class AmountShopHolder implements InventoryHolder {
        private final String category;
        private final String itemId;
        private final int selectedAmount;

        private AmountShopHolder(String category, String itemId, int selectedAmount) {
            this.category = category;
            this.itemId = itemId;
            this.selectedAmount = selectedAmount;
        }

        @Override
        public Inventory getInventory() {
            return null;
        }

        public String getCategory() {
            return category;
        }

        public String getItemId() {
            return itemId;
        }

        public int getSelectedAmount() {
            return selectedAmount;
        }
    }
}
