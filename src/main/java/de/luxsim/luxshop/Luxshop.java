package de.luxsim.luxshop;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

public class Luxshop extends JavaPlugin {

    private static final String LOG_DIVIDER = "#############################################";

    private final Map<String, Map<String, Double>> categoryPrices = new LinkedHashMap<>();
    private final Map<String, Double> allPrices = new LinkedHashMap<>();
    private Economy economy;
    private Object playerPointsApi;
    private File messagesFile;
    private FileConfiguration messagesConfig;
    private File logsFile;
    private File sellPriceListFile;
    private FileConfiguration sellPriceConfig;
    private final Map<Material, Double> sellPrices = new HashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        ensureSupportFiles();

        if (!setupCurrency()) {
            getLogger().severe("No valid currency backend found. Check config currency.mode and install Vault/PlayerPoints.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        loadPrices();

        ShopCommand shopCommand = new ShopCommand(this);
        if (getCommand("shop") != null) {
            getCommand("shop").setExecutor(shopCommand);
            getCommand("shop").setTabCompleter(shopCommand);
            getServer().getPluginManager().registerEvents(shopCommand, this);
        } else {
            getLogger().warning("Failed to register /shop command. Check plugin.yml.");
        }

        SellCommand sellCommand = new SellCommand(this);
        if (getCommand("sell") != null) {
            getCommand("sell").setExecutor(sellCommand);
            getServer().getPluginManager().registerEvents(sellCommand, this);
        } else {
            getLogger().warning("Failed to register /sell command. Check plugin.yml.");
        }


        getLogger().info("luxshop enabled with " + categoryPrices.size() + " categories and " + allPrices.size() + " unique item(s).");
    }

    public Map<String, Map<String, Double>> getCategoryPrices() {
        Map<String, Map<String, Double>> copy = new LinkedHashMap<>();
        for (Map.Entry<String, Map<String, Double>> entry : categoryPrices.entrySet()) {
            copy.put(entry.getKey(), Collections.unmodifiableMap(entry.getValue()));
        }
        return Collections.unmodifiableMap(copy);
    }

    public Double getPriceFor(String itemId) {
        return allPrices.get(itemId);
    }

    public String formatItem(Material material) {
        return ChatColor.YELLOW + material.name().toLowerCase().replace('_', ' ');
    }

    public CurrencyMode getDefaultCurrencyMode() {
        return CurrencyMode.fromConfig(getConfig().getString("currency.mode", "VAULT"));
    }

    public CurrencyMode getCategoryCurrencyMode(String categoryKey) {
        String raw = getConfig().getString("categories." + categoryKey + ".currency-mode", null);
        if (raw == null || raw.isBlank()) {
            return getDefaultCurrencyMode();
        }
        return CurrencyMode.fromConfig(raw);
    }

    public String formatPrice(double price) {
        return formatPrice(price, getDefaultCurrencyMode());
    }

    public String formatPriceForCategory(String categoryKey, double price) {
        return formatPrice(price, getCategoryCurrencyMode(categoryKey));
    }

    private String formatPrice(double price, CurrencyMode mode) {
        if (mode == CurrencyMode.PLAYERPOINTS) {
            String symbol = getConfig().getString("currency.playerpoints.currency-name", "Kristalle");
            return Math.round(price) + " " + symbol;
        }
        if (economy != null) {
            return economy.format(price);
        }
        return String.valueOf(Math.round(price));
    }

    public double getBalance(Player player) {
        return getBalance(player, getDefaultCurrencyMode());
    }

    public double getBalance(Player player, String categoryKey) {
        return getBalance(player, getCategoryCurrencyMode(categoryKey));
    }

    private double getBalance(Player player, CurrencyMode mode) {
        if (mode == CurrencyMode.PLAYERPOINTS) {
            return invokePlayerPointsDouble(player);
        }
        return economy == null ? 0 : economy.getBalance(player);
    }

    public boolean hasBalance(Player player, double amount) {
        return hasBalance(player, amount, getDefaultCurrencyMode());
    }

    public boolean hasBalance(Player player, double amount, String categoryKey) {
        return hasBalance(player, amount, getCategoryCurrencyMode(categoryKey));
    }

    private boolean hasBalance(Player player, double amount, CurrencyMode mode) {
        if (mode == CurrencyMode.PLAYERPOINTS) {
            return getBalance(player, mode) >= amount;
        }
        return economy != null && economy.has(player, amount);
    }

    public String withdrawBalance(Player player, double amount) {
        return withdrawBalance(player, amount, getDefaultCurrencyMode());
    }

    public String withdrawBalance(Player player, double amount, String categoryKey) {
        return withdrawBalance(player, amount, getCategoryCurrencyMode(categoryKey));
    }

    private String withdrawBalance(Player player, double amount, CurrencyMode mode) {
        if (mode == CurrencyMode.PLAYERPOINTS) {
            boolean ok = invokePlayerPointsTake(player, (int) Math.round(amount));
            return ok ? null : "Could not remove PlayerPoints";
        }
        if (economy == null) {
            return "Vault economy unavailable";
        }
        net.milkbowl.vault.economy.EconomyResponse response = economy.withdrawPlayer(player, amount);
        return response.transactionSuccess() ? null : (response.errorMessage == null ? "unknown" : response.errorMessage);
    }

    public String depositBalance(Player player, double amount) {
        return depositBalance(player, amount, getDefaultCurrencyMode());
    }

    public String depositBalance(Player player, double amount, String categoryKey) {
        return depositBalance(player, amount, getCategoryCurrencyMode(categoryKey));
    }

    private String depositBalance(Player player, double amount, CurrencyMode mode) {
        if (mode == CurrencyMode.PLAYERPOINTS) {
            boolean ok = invokePlayerPointsGive(player, (int) Math.round(amount));
            return ok ? null : "Could not add PlayerPoints";
        }
        if (economy == null) {
            return "Vault economy unavailable";
        }
        net.milkbowl.vault.economy.EconomyResponse response = economy.depositPlayer(player, amount);
        return response.transactionSuccess() ? null : (response.errorMessage == null ? "unknown" : response.errorMessage);
    }

    public List<String> getPurchaseCommands(String categoryKey, String itemId) {
        List<String> commands = new ArrayList<>();

        ConfigurationSection itemSection = getConfig().getConfigurationSection("categories." + categoryKey + ".items." + itemId);
        if (itemSection == null) {
            return commands;
        }

        String single = itemSection.getString("purchase-command", "").trim();
        if (!single.isEmpty()) {
            commands.add(single);
        }

        List<String> multi = itemSection.getStringList("purchase-commands");
        for (String cmd : multi) {
            String normalized = cmd == null ? "" : cmd.trim();
            if (!normalized.isEmpty()) {
                commands.add(normalized);
            }
        }

        return commands;
    }


    public Double getItemPrice(String categoryKey, String itemId) {
        ConfigurationSection itemSection = getConfig().getConfigurationSection("categories." + categoryKey + ".items." + itemId);
        if (itemSection == null) {
            return null;
        }

        double price = itemSection.getDouble("price", -1);
        return price > 0 ? price : null;
    }

    public String getConfiguredItemName(String categoryKey, String itemId) {
        ConfigurationSection itemSection = getConfig().getConfigurationSection("categories." + categoryKey + ".items." + itemId);
        if (itemSection == null) {
            return itemId.toLowerCase().replace('_', ' ');
        }
        return itemSection.getString("name", itemId.toLowerCase().replace('_', ' '));
    }

    public Material getDisplayItemMaterial(String categoryKey, String itemId) {
        ConfigurationSection itemSection = getConfig().getConfigurationSection("categories." + categoryKey + ".items." + itemId);
        if (itemSection == null) {
            return Material.CHEST;
        }

        String raw = itemSection.getString("display-item", itemId);
        Material parsed = Material.matchMaterial(raw == null ? "" : raw);
        return parsed == null ? Material.CHEST : parsed;
    }

    public Material getRewardItemMaterial(String categoryKey, String itemId) {
        ConfigurationSection itemSection = getConfig().getConfigurationSection("categories." + categoryKey + ".items." + itemId);
        if (itemSection == null) {
            return null;
        }

        String raw = itemSection.getString("reward-item", "");
        if (raw == null || raw.isBlank()) {
            return null;
        }

        return Material.matchMaterial(raw);
    }


    public double getSellPrice(Material material) {
        return sellPrices.getOrDefault(material, 0.0D);
    }

    public boolean shouldShowSellLore() {
        return getConfig().getBoolean("sell-gui.show-price-lore", true);
    }

    public String getSellLoreFormat() {
        return getConfig().getString("sell-gui.price-lore-format", "&7Sellpreis: &a%price%");
    }

    public void sendMessage(CommandSender sender, String key) {
        sendMessage(sender, key, Map.of());
    }

    public void sendMessage(CommandSender sender, String key, Map<String, String> placeholders) {
        String template = messagesConfig.getString("messages." + key, "");
        if (template == null || template.isBlank()) {
            return;
        }

        String prefix = colorize(messagesConfig.getString("prefix", "&6[LuxShop]&r "));
        String msg = template;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            msg = msg.replace("%" + entry.getKey() + "%", entry.getValue());
        }
        sender.sendMessage(prefix + colorize(msg));
    }

    public synchronized void logPurchase(String playerName, String categoryKey, String itemId, int amount, double spent) {
        LocalDateTime now = LocalDateTime.now();
        LocalDate date = now.toLocalDate();

        String entry = LOG_DIVIDER + "\n"
                + "- time: " + now.format(DateTimeFormatter.ofPattern("HH:mm:ss")) + "\n"
                + "  day: " + now.getDayOfWeek() + "\n"
                + "  date: '" + date + "'\n"
                + "  category: " + categoryKey + "\n"
                + "  item: " + itemId + "\n"
                + "  amount: " + amount + "\n"
                + "  spent: '" + formatPrice(spent) + "'\n"
                + "  player: " + playerName + "\n";

        try {
            String content = Files.exists(logsFile.toPath())
                    ? Files.readString(logsFile.toPath(), StandardCharsets.UTF_8)
                    : "purchases:\n";

            if (!content.startsWith("purchases:")) {
                content = "purchases:\n";
            }

            if (content.trim().equals("purchases:")) {
                content = "purchases:\n" + entry;
            } else {
                if (!content.endsWith("\n")) {
                    content = content + "\n";
                }
                content = content + entry;
            }

            Files.writeString(logsFile.toPath(), content, StandardCharsets.UTF_8);
        } catch (IOException e) {
            getLogger().log(Level.WARNING, "Could not save logs.yml", e);
        }
    }

    public void reloadShopPrices() {
        reloadConfig();
        reloadSupportFiles();

        if (!setupCurrency()) {
            getLogger().severe("Currency backend not found after reload. Disabling plugin.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        loadPrices();
    }

    private boolean setupCurrency() {
        economy = null;
        playerPointsApi = null;

        if (getServer().getPluginManager().getPlugin("Vault") != null) {
            RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
            if (rsp != null && rsp.getProvider() != null) {
                economy = rsp.getProvider();
            }
        }

        org.bukkit.plugin.Plugin ppPlugin = getServer().getPluginManager().getPlugin("PlayerPoints");
        if (ppPlugin != null) {
            try {
                java.lang.reflect.Method getApi = ppPlugin.getClass().getMethod("getAPI");
                playerPointsApi = getApi.invoke(ppPlugin);
            } catch (Exception e) {
                getLogger().log(Level.WARNING, "Could not hook PlayerPoints API", e);
            }
        }

        CurrencyMode defaultMode = getDefaultCurrencyMode();
        if (defaultMode == CurrencyMode.PLAYERPOINTS && playerPointsApi == null) {
            return false;
        }
        if (defaultMode == CurrencyMode.VAULT && economy == null) {
            return false;
        }

        ConfigurationSection categories = getConfig().getConfigurationSection("categories");
        if (categories != null) {
            for (String categoryKey : categories.getKeys(false)) {
                CurrencyMode mode = getCategoryCurrencyMode(categoryKey);
                if (mode == CurrencyMode.PLAYERPOINTS && playerPointsApi == null) {
                    getLogger().warning("Category '" + categoryKey + "' uses PLAYERPOINTS but PlayerPoints is not available.");
                    return false;
                }
                if (mode == CurrencyMode.VAULT && economy == null) {
                    getLogger().warning("Category '" + categoryKey + "' uses VAULT but Vault economy is not available.");
                    return false;
                }
            }
        }

        return economy != null || playerPointsApi != null;
    }

    private void loadPrices() {
        categoryPrices.clear();
        allPrices.clear();

        ConfigurationSection categoriesSection = getConfig().getConfigurationSection("categories");
        if (categoriesSection == null) {
            getLogger().warning("No categories section found in config.yml. Add categories under 'categories:'.");
            return;
        }

        for (String categoryKey : categoriesSection.getKeys(false)) {
            ConfigurationSection category = categoriesSection.getConfigurationSection(categoryKey);
            if (category == null) {
                continue;
            }

            ConfigurationSection items = category.getConfigurationSection("items");
            if (items == null) {
                getLogger().log(Level.WARNING, "Category {0} has no items section.", categoryKey);
                continue;
            }

            Map<String, Double> categoryMap = new LinkedHashMap<>();

            for (String itemId : items.getKeys(false)) {
                ConfigurationSection item = items.getConfigurationSection(itemId);

                if (item == null) {
                    getLogger().log(Level.WARNING, "Skipping item {0} in category {1}: expected section with price/slot.", new Object[]{itemId, categoryKey});
                    continue;
                }

                double price = item.getDouble("price", -1);
                if (price <= 0) {
                    getLogger().log(Level.WARNING, "Skipping invalid price for {0} in category {1}: {2}", new Object[]{itemId, categoryKey, price});
                    continue;
                }

                categoryMap.put(itemId, price);
                allPrices.put(itemId, price);
            }

            if (!categoryMap.isEmpty()) {
                categoryPrices.put(categoryKey, categoryMap);
            }
        }
    }

    private void ensureSupportFiles() {
        messagesFile = new File(getDataFolder(), "message.yml");
        if (!messagesFile.exists()) {
            saveResource("message.yml", false);
        }
        messagesConfig = YamlConfiguration.loadConfiguration(messagesFile);

        logsFile = new File(getDataFolder(), "logs.yml");
        if (!logsFile.exists()) {
            saveResource("logs.yml", false);
        }

        try {
            String content = Files.readString(logsFile.toPath(), StandardCharsets.UTF_8);
            if (!content.startsWith("purchases:")) {
                Files.writeString(logsFile.toPath(), "purchases:\n", StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            getLogger().log(Level.WARNING, "Could not initialize logs.yml", e);
        }

        File legacySellPriceFile = new File(getDataFolder(), "sellprice.yml");
        sellPriceListFile = new File(getDataFolder(), "sellpricelist.yml");

        if (!sellPriceListFile.exists()) {
            if (legacySellPriceFile.exists()) {
                try {
                    Files.copy(legacySellPriceFile.toPath(), sellPriceListFile.toPath());
                } catch (IOException e) {
                    getLogger().log(Level.WARNING, "Could not migrate sellprice.yml to sellpricelist.yml", e);
                }
            } else {
                createDefaultSellPriceFile();
            }
        }

        sellPriceConfig = YamlConfiguration.loadConfiguration(sellPriceListFile);
        loadSellPrices();
    }

    private void reloadSupportFiles() {
        messagesConfig = YamlConfiguration.loadConfiguration(messagesFile);
        sellPriceConfig = YamlConfiguration.loadConfiguration(sellPriceListFile);
        loadSellPrices();
    }


    private void loadSellPrices() {
        sellPrices.clear();
        if (sellPriceConfig == null) {
            return;
        }

        for (String key : sellPriceConfig.getKeys(false)) {
            Material material = Material.matchMaterial(key);
            if (material == null || material.isAir()) {
                continue;
            }
            sellPrices.put(material, Math.max(0.0D, sellPriceConfig.getDouble(key, 0.0D)));
        }
    }

    private void createDefaultSellPriceFile() {
        StringBuilder sb = new StringBuilder();
        sb.append("# Sell prices for /sell GUI\n");
        sb.append("# Change prices as needed\n");
        for (Material material : Material.values()) {
            if (material.isAir()) {
                continue;
            }
            sb.append(material.name()).append(": 1.0\n");
        }

        try {
            Files.writeString(sellPriceListFile.toPath(), sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            getLogger().log(Level.WARNING, "Could not create sellpricelist.yml", e);
        }
    }

    private double invokePlayerPointsDouble(Player player) {
        if (playerPointsApi == null) {
            return 0;
        }
        try {
            java.lang.reflect.Method look = playerPointsApi.getClass().getMethod("look", java.util.UUID.class);
            Object result = look.invoke(playerPointsApi, player.getUniqueId());
            if (result instanceof Number n) {
                return n.doubleValue();
            }
            return 0;
        } catch (Exception ignored) {
            return 0;
        }
    }

    private boolean invokePlayerPointsTake(Player player, int amount) {
        if (playerPointsApi == null) {
            return false;
        }
        try {
            java.lang.reflect.Method take = playerPointsApi.getClass().getMethod("take", java.util.UUID.class, int.class);
            Object result = take.invoke(playerPointsApi, player.getUniqueId(), Math.max(0, amount));
            return result instanceof Boolean b && b;
        } catch (Exception ignored) {
            return false;
        }
    }

    private boolean invokePlayerPointsGive(Player player, int amount) {
        if (playerPointsApi == null) {
            return false;
        }
        try {
            java.lang.reflect.Method give = playerPointsApi.getClass().getMethod("give", java.util.UUID.class, int.class);
            Object result = give.invoke(playerPointsApi, player.getUniqueId(), Math.max(0, amount));
            return result instanceof Boolean b && b;
        } catch (Exception ignored) {
            return false;
        }
    }

    private String colorize(String text) {
        return ChatColor.translateAlternateColorCodes('&', text == null ? "" : text);
    }
}
