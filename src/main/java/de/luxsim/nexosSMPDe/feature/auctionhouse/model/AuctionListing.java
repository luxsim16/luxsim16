package de.luxsim.nexosSMPDe.feature.auctionhouse.model;

import org.bukkit.inventory.ItemStack;

import java.util.UUID;

public final class AuctionListing {

    private final UUID id;
    private final UUID sellerUuid;
    private final String sellerName;
    private final ItemStack item;
    private final double vaultPrice;
    private final int kristalsPrice;
    private final long createdAt;

    public AuctionListing(UUID id, UUID sellerUuid, String sellerName, ItemStack item, double vaultPrice, int kristalsPrice, long createdAt) {
        this.id = id;
        this.sellerUuid = sellerUuid;
        this.sellerName = sellerName;
        this.item = item;
        this.vaultPrice = vaultPrice;
        this.kristalsPrice = kristalsPrice;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getSellerUuid() {
        return sellerUuid;
    }

    public String getSellerName() {
        return sellerName;
    }

    public ItemStack getItem() {
        return item;
    }

    public double getVaultPrice() {
        return vaultPrice;
    }

    public int getKristalsPrice() {
        return kristalsPrice;
    }

    public long getCreatedAt() {
        return createdAt;
    }
}
