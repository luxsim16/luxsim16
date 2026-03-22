package de.luxsim.nexosSMPDe.feature.auctionhouse.storage;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import de.luxsim.nexosSMPDe.feature.auctionhouse.model.AuctionHistoryEntry;
import de.luxsim.nexosSMPDe.feature.auctionhouse.model.AuctionListing;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class AuctionHouseStorage {

    private final NexosSMPDe plugin;
    private File file;
    private FileConfiguration config;

    public AuctionHouseStorage(NexosSMPDe plugin) {
        this.plugin = plugin;
    }

    public void load() {
        if (!plugin.getDataFolder().exists()) {
            //noinspection ResultOfMethodCallIgnored
            plugin.getDataFolder().mkdirs();
        }

        file = new File(plugin.getDataFolder(), "auction-house.yml");
        if (!file.exists()) {
            try {
                //noinspection ResultOfMethodCallIgnored
                file.createNewFile();
            } catch (IOException ex) {
                plugin.getLogger().warning("Konnte auction-house.yml nicht erstellen: " + ex.getMessage());
            }
        }

        config = YamlConfiguration.loadConfiguration(file);
    }

    public List<AuctionListing> loadListings() {
        List<AuctionListing> result = new ArrayList<>();
        ConfigurationSection section = config.getConfigurationSection("listings");
        if (section == null) {
            return result;
        }

        for (String key : section.getKeys(false)) {
            ConfigurationSection listingSection = section.getConfigurationSection(key);
            if (listingSection == null) {
                continue;
            }

            ItemStack item = listingSection.getItemStack("item");
            if (item == null) {
                continue;
            }

            try {
                result.add(new AuctionListing(
                        UUID.fromString(key),
                        UUID.fromString(listingSection.getString("seller-uuid", "00000000-0000-0000-0000-000000000000")),
                        listingSection.getString("seller-name", "Unknown"),
                        item,
                        listingSection.getDouble("vault-price", 0.0D),
                        listingSection.getInt("kristals-price", 0),
                        listingSection.getLong("created-at", System.currentTimeMillis())
                ));
            } catch (IllegalArgumentException ignored) {
            }
        }

        return result;
    }

    public List<AuctionHistoryEntry> loadHistory() {
        List<AuctionHistoryEntry> result = new ArrayList<>();
        ConfigurationSection section = config.getConfigurationSection("history");
        if (section == null) {
            return result;
        }

        for (String key : section.getKeys(false)) {
            ConfigurationSection entry = section.getConfigurationSection(key);
            if (entry == null) {
                continue;
            }

            try {
                UUID sellerUuid = UUID.fromString(entry.getString("seller-uuid", "00000000-0000-0000-0000-000000000000"));
                String itemName = entry.getString("item-name", "Item");
                Material material = Material.valueOf(entry.getString("material", "STONE"));
                double vault = entry.getDouble("vault-earned", 0.0D);
                int kristals = entry.getInt("kristals-earned", 0);
                String buyerName = entry.getString("buyer-name", "Unbekannt");
                long soldAt = entry.getLong("sold-at", System.currentTimeMillis());
                result.add(new AuctionHistoryEntry(sellerUuid, itemName, material, vault, kristals, buyerName, soldAt));
            } catch (Exception ignored) {
            }
        }

        return result;
    }

    public void saveListings(List<AuctionListing> listings) {
        config.set("listings", null);
        for (AuctionListing listing : listings) {
            String path = "listings." + listing.getId();
            config.set(path + ".seller-uuid", listing.getSellerUuid().toString());
            config.set(path + ".seller-name", listing.getSellerName());
            config.set(path + ".item", listing.getItem());
            config.set(path + ".vault-price", listing.getVaultPrice());
            config.set(path + ".kristals-price", listing.getKristalsPrice());
            config.set(path + ".created-at", listing.getCreatedAt());
        }
        save();
    }

    public void saveHistory(List<AuctionHistoryEntry> history) {
        config.set("history", null);
        int index = 0;
        for (AuctionHistoryEntry entry : history) {
            String path = "history." + index++;
            config.set(path + ".seller-uuid", entry.getSellerUuid().toString());
            config.set(path + ".item-name", entry.getItemName());
            config.set(path + ".material", entry.getMaterial().name());
            config.set(path + ".vault-earned", entry.getVaultEarned());
            config.set(path + ".kristals-earned", entry.getKristalsEarned());
            config.set(path + ".buyer-name", entry.getBuyerName());
            config.set(path + ".sold-at", entry.getSoldAt());
        }
        save();
    }


    public void addPendingNotification(UUID uuid, String message) {
        String path = "notifications." + uuid;
        List<String> list = config.getStringList(path);
        list.add(message);
        config.set(path, list);
        save();
    }

    public List<String> consumePendingNotifications(UUID uuid) {
        String path = "notifications." + uuid;
        List<String> list = new ArrayList<>(config.getStringList(path));
        config.set(path, null);
        save();
        return list;
    }

    private void save() {
        try {
            config.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("Konnte auction-house.yml nicht speichern: " + ex.getMessage());
        }
    }
}
