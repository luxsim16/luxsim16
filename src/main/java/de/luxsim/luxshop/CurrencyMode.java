package de.luxsim.luxshop;

public enum CurrencyMode {
    VAULT,
    PLAYERPOINTS;

    public static CurrencyMode fromConfig(String raw) {
        if (raw == null) {
            return VAULT;
        }
        try {
            return CurrencyMode.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ignored) {
            return VAULT;
        }
    }
}
