package de.luxsim.luxshop;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SellCommand implements CommandExecutor, Listener {

    private static final int GUI_SIZE = 54;

    private final Luxshop plugin;
    private final NamespacedKey sellButtonKey;
    private final NamespacedKey borderKey;

    public SellCommand(Luxshop plugin) {
        this.plugin = plugin;
        this.sellButtonKey = new NamespacedKey(plugin, "sell_button");
        this.borderKey = new NamespacedKey(plugin, "sell_border");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.sendMessage(sender, "only-players");
            return true;
        }

        openSellGui(player);
        return true;
    }

    private void openSellGui(Player player) {
        String title = colorize(plugin.getConfig().getString("sell-gui.title", "&8&lVerkaufen"));
        Inventory inventory = Bukkit.createInventory(new SellHolder(), GUI_SIZE, title);

        fillBorder(inventory);
        placeMoneyItem(inventory, player);
        placeSellButton(inventory);

        player.openInventory(inventory);
    }

    private void fillBorder(Inventory inventory) {
        ItemStack border = createSimpleItem(Material.GRAY_STAINED_GLASS_PANE, " ", List.of());
        ItemMeta meta = border.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(borderKey, PersistentDataType.BYTE, (byte) 1);
            border.setItemMeta(meta);
        }

        for (int slot = 0; slot < GUI_SIZE; slot++) {
            if (isBorderSlot(slot) || slot == 45 || slot == 53) {
                inventory.setItem(slot, border);
            }
        }
    }

    private void placeMoneyItem(Inventory inventory, Player player) {
        String money = plugin.formatPrice(plugin.getBalance(player));
        String name = colorize(plugin.getConfig().getString("sell-gui.money-item.name", "&6&lDein Kontostand").replace("%money%", money));

        List<String> lore = new ArrayList<>();
        for (String line : plugin.getConfig().getStringList("sell-gui.money-item.lore")) {
            lore.add(colorize(line.replace("%money%", money)));
        }

        inventory.setItem(45, createSimpleItem(Material.SUNFLOWER, name, lore));
    }

    private void placeSellButton(Inventory inventory) {
        String name = colorize(plugin.getConfig().getString("sell-gui.sell-button.name", "&aAlles verkaufen"));
        List<String> lore = colorizeList(plugin.getConfig().getStringList("sell-gui.sell-button.lore"));

        ItemStack item = createSimpleItem(Material.LIME_STAINED_GLASS_PANE, name, lore);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(sellButtonKey, PersistentDataType.BYTE, (byte) 1);
            item.setItemMeta(meta);
        }
        inventory.setItem(53, item);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (!(event.getInventory().getHolder() instanceof SellHolder)) {
            return;
        }

        ItemStack current = event.getCurrentItem();
        if (current != null && current.hasItemMeta()) {
            ItemMeta currentMeta = current.getItemMeta();
            if (currentMeta != null && currentMeta.getPersistentDataContainer().has(sellButtonKey, PersistentDataType.BYTE)) {
                event.setCancelled(true);
                stripDynamicLoreFromInventory(event.getInventory());
                sellAll(event.getInventory(), player);
                placeMoneyItem(event.getInventory(), player);
                return;
            }

            if (currentMeta != null && currentMeta.getPersistentDataContainer().has(borderKey, PersistentDataType.BYTE)) {
                event.setCancelled(true);
                return;
            }
        }

        if (event.getClickedInventory() == null) {
            return;
        }

        if (event.getClickedInventory().equals(event.getInventory())) {
            int slot = event.getSlot();
            if (!isSellSlot(slot)) {
                event.setCancelled(true);
                return;
            }

            Bukkit.getScheduler().runTask(plugin, () -> {
                showHoverLore(event.getCurrentItem(), event.getInventory());
                placeMoneyItem(event.getInventory(), player);
            });
            return;
        }

        if (event.getClickedInventory().equals(player.getInventory()) && event.isShiftClick()) {
            event.setCancelled(true);
            moveShiftItemToSell(event.getInventory(), current);
            showHoverLore(event.getCurrentItem(), event.getInventory());
            placeMoneyItem(event.getInventory(), player);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }
        if (!(event.getInventory().getHolder() instanceof SellHolder)) {
            return;
        }

        stripDynamicLoreFromInventory(event.getInventory());
        sellAll(event.getInventory(), player);
    }

    private void moveShiftItemToSell(Inventory sellInventory, ItemStack stack) {
        if (stack == null || stack.getType().isAir()) {
            return;
        }

        int remaining = stack.getAmount();
        for (int slot = 0; slot < GUI_SIZE; slot++) {
            if (!isSellSlot(slot) || remaining <= 0) {
                continue;
            }

            ItemStack target = sellInventory.getItem(slot);
            if (target == null || target.getType().isAir()) {
                int put = Math.min(stack.getMaxStackSize(), remaining);
                ItemStack toPlace = stack.clone();
                toPlace.setAmount(put);
                sellInventory.setItem(slot, toPlace);
                remaining -= put;
                continue;
            }

            if (target.isSimilar(stack) && target.getAmount() < target.getMaxStackSize()) {
                int space = target.getMaxStackSize() - target.getAmount();
                int move = Math.min(space, remaining);
                target.setAmount(target.getAmount() + move);
                remaining -= move;
            }
        }

        stack.setAmount(remaining);
    }

    private void sellAll(Inventory inventory, Player player) {
        double total = 0.0D;

        for (int slot = 0; slot < GUI_SIZE; slot++) {
            if (!isSellSlot(slot)) {
                continue;
            }

            ItemStack stack = inventory.getItem(slot);
            if (stack == null || stack.getType().isAir()) {
                continue;
            }

            total += plugin.getSellPrice(stack.getType()) * stack.getAmount();
            inventory.setItem(slot, null);
        }

        if (total <= 0.0D) {
            plugin.sendMessage(player, "sell-nothing");
            return;
        }

        String depositError = plugin.depositBalance(player, total);
        if (depositError != null) {
            plugin.sendMessage(player, "payment-failed", Map.of("error", depositError));
            return;
        }

        plugin.sendMessage(player, "sell-success", Map.of("price", plugin.formatPrice(total)));
    }

    private void showHoverLore(ItemStack hoveredItem, Inventory inventory) {
        if (!plugin.shouldShowSellLore()) {
            return;
        }

        stripDynamicLoreFromInventory(inventory);
        applySellLore(hoveredItem);
    }

    private void stripDynamicLoreFromInventory(Inventory inventory) {
        for (int slot = 0; slot < GUI_SIZE; slot++) {
            ItemStack stack = inventory.getItem(slot);
            stripDynamicSellLore(stack);
        }
    }

    private void applySellLore(ItemStack stack) {
        if (stack == null || stack.getType().isAir()) {
            return;
        }

        double singlePriceValue = plugin.getSellPrice(stack.getType());
        double totalPriceValue = singlePriceValue * stack.getAmount();
        String singlePrice = plugin.formatPrice(singlePriceValue);
        String totalPrice = plugin.formatPrice(totalPriceValue);

        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return;
        }

        List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
        lore.removeIf(line -> {
            String stripped = ChatColor.stripColor(line);
            return stripped != null && (stripped.startsWith("Einzelpreis:") || stripped.startsWith("Gesamtwert:"));
        });

        String singleLine = plugin.getConfig().getString("sell-gui.price-lore.single", "&7Einzelpreis: &a%single%");
        String totalLine = plugin.getConfig().getString("sell-gui.price-lore.total", "&7Gesamtwert: &a%total%");
        lore.add(colorize(singleLine.replace("%single%", singlePrice).replace("%price%", singlePrice)));
        lore.add(colorize(totalLine.replace("%total%", totalPrice).replace("%price%", totalPrice)));

        meta.setLore(lore);
        stack.setItemMeta(meta);
    }

    private void stripDynamicSellLore(ItemStack stack) {
        if (stack == null || stack.getType().isAir()) {
            return;
        }

        ItemMeta meta = stack.getItemMeta();
        if (meta == null || !meta.hasLore()) {
            return;
        }

        List<String> lore = new ArrayList<>(meta.getLore());
        lore.removeIf(line -> {
            String stripped = ChatColor.stripColor(line);
            return stripped != null && (stripped.startsWith("Einzelpreis:") || stripped.startsWith("Gesamtwert:"));
        });

        if (lore.isEmpty()) {
            meta.setLore(null);
        } else {
            meta.setLore(lore);
        }
        stack.setItemMeta(meta);
    }

    private boolean isBorderSlot(int slot) {
        int row = slot / 9;
        int col = slot % 9;
        return row == 0 || row == 5 || col == 0 || col == 8;
    }

    private boolean isSellSlot(int slot) {
        if (slot < 0 || slot >= GUI_SIZE) {
            return false;
        }
        if (slot == 45 || slot == 53) {
            return false;
        }
        return !isBorderSlot(slot);
    }

    private ItemStack createSimpleItem(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            if (!lore.isEmpty()) {
                meta.setLore(lore);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    private String colorize(String text) {
        return ChatColor.translateAlternateColorCodes('&', text == null ? "" : text);
    }

    private List<String> colorizeList(List<String> lines) {
        List<String> out = new ArrayList<>();
        for (String line : lines) {
            out.add(colorize(line));
        }
        return out;
    }

    private static final class SellHolder implements InventoryHolder {
        @Override
        public Inventory getInventory() {
            return null;
        }
    }
}
