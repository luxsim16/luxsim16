package de.luxsim.nexosSMPDe.feature.auctionhouse.model;

import org.bukkit.Material;

import java.util.UUID;

public final class AuctionHistoryEntry {

    private final UUID sellerUuid;
    private final String itemName;
    private final Material material;
    private final double vaultEarned;
    private final int kristalsEarned;
    private final String buyerName;
    private final long soldAt;

    public AuctionHistoryEntry(UUID sellerUuid, String itemName, Material material, double vaultEarned, int kristalsEarned, String buyerName, long soldAt) {
        this.sellerUuid = sellerUuid;
        this.itemName = itemName;
        this.material = material;
        this.vaultEarned = vaultEarned;
        this.kristalsEarned = kristalsEarned;
        this.buyerName = buyerName;
        this.soldAt = soldAt;
    }

    public UUID getSellerUuid() {
        return sellerUuid;
    }

    public String getItemName() {
        return itemName;
    }

    public Material getMaterial() {
        return material;
    }

    public double getVaultEarned() {
        return vaultEarned;
    }

    public int getKristalsEarned() {
        return kristalsEarned;
    }

    public String getBuyerName() {
        return buyerName;
    }

    public long getSoldAt() {
        return soldAt;
    }
}
