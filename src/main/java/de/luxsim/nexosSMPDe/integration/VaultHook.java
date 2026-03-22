package de.luxsim.nexosSMPDe.integration;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Method;

public final class VaultHook {

    private Object economyProvider;
    private Method getBalanceMethod;
    private Method withdrawMethod;
    private Method depositMethod;

    private Object chatProvider;
    private Method chatPrefixMethod;
    private ChatPrefixMode chatPrefixMode = ChatPrefixMode.NONE;

    public void setup(JavaPlugin plugin) {
        if (Bukkit.getPluginManager().getPlugin("Vault") == null) {
            return;
        }

        RegisteredServiceProvider<?> registration = Bukkit.getServicesManager().getRegistration(getEconomyClass());
        if (registration == null) {
            return;
        }

        this.economyProvider = registration.getProvider();
        if (this.economyProvider == null) {
            return;
        }

        RegisteredServiceProvider<?> chatRegistration = Bukkit.getServicesManager().getRegistration(getChatClass());
        if (chatRegistration != null) {
            this.chatProvider = chatRegistration.getProvider();
            resolveChatPrefixMethod();
        }

        try {
            this.getBalanceMethod = economyProvider.getClass().getMethod("getBalance", OfflinePlayer.class);
            this.withdrawMethod = economyProvider.getClass().getMethod("withdrawPlayer", OfflinePlayer.class, double.class);
            this.depositMethod = economyProvider.getClass().getMethod("depositPlayer", OfflinePlayer.class, double.class);
            plugin.getLogger().info("Vault Economy wurde gefunden.");
        } catch (NoSuchMethodException ignored) {
            clear();
            plugin.getLogger().warning("Vault gefunden, aber Economy-Methoden sind nicht kompatibel.");
        }
    }

    public boolean isAvailable() {
        return economyProvider != null && getBalanceMethod != null;
    }

    public String getBalanceFormatted(OfflinePlayer player) {
        Double value = getBalance(player);
        if (value == null) {
            return "N/A";
        }

        return String.format("%.2f", value);
    }

    public boolean hasBalance(OfflinePlayer player, double amount) {
        Double value = getBalance(player);
        return value != null && value >= amount;
    }

    public boolean withdraw(OfflinePlayer player, double amount) {
        if (!isAvailable() || withdrawMethod == null) {
            return false;
        }

        try {
            withdrawMethod.invoke(economyProvider, player, amount);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    public boolean deposit(OfflinePlayer player, double amount) {
        if (!isAvailable() || depositMethod == null) {
            return false;
        }

        try {
            depositMethod.invoke(economyProvider, player, amount);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    public String getChatPrefix(OfflinePlayer player) {
        if (chatProvider == null || chatPrefixMethod == null) {
            return "";
        }

        try {
            Object result = switch (chatPrefixMode) {
                case OFFLINE_PLAYER -> chatPrefixMethod.invoke(chatProvider, player);
                case PLAYER -> chatPrefixMethod.invoke(chatProvider, player instanceof Player online ? online : Bukkit.getPlayer(player.getUniqueId()));
                case WORLD_NAME -> chatPrefixMethod.invoke(chatProvider, resolveWorld(player), player.getName());
                case WORLD_STRING_NAME -> chatPrefixMethod.invoke(chatProvider, resolveWorldName(player), player.getName());
                case NONE -> "";
            };

            if (result instanceof String prefix) {
                return prefix;
            }
        } catch (Exception ignored) {
        }
        return "";
    }

    private void resolveChatPrefixMethod() {
        this.chatPrefixMethod = null;
        this.chatPrefixMode = ChatPrefixMode.NONE;
        if (chatProvider == null) {
            return;
        }

        Method method = findMethod("getPlayerPrefix", OfflinePlayer.class);
        if (method != null) {
            this.chatPrefixMethod = method;
            this.chatPrefixMode = ChatPrefixMode.OFFLINE_PLAYER;
            return;
        }

        method = findMethod("getPlayerPrefix", Player.class);
        if (method != null) {
            this.chatPrefixMethod = method;
            this.chatPrefixMode = ChatPrefixMode.PLAYER;
            return;
        }

        method = findMethod("getPlayerPrefix", World.class, String.class);
        if (method != null) {
            this.chatPrefixMethod = method;
            this.chatPrefixMode = ChatPrefixMode.WORLD_NAME;
            return;
        }

        method = findMethod("getPlayerPrefix", String.class, String.class);
        if (method != null) {
            this.chatPrefixMethod = method;
            this.chatPrefixMode = ChatPrefixMode.WORLD_STRING_NAME;
        }
    }

    private Method findMethod(String name, Class<?>... parameterTypes) {
        try {
            return chatProvider.getClass().getMethod(name, parameterTypes);
        } catch (NoSuchMethodException ignored) {
            return null;
        }
    }

    private World resolveWorld(OfflinePlayer player) {
        if (player instanceof Player online) {
            return online.getWorld();
        }
        return Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().getFirst();
    }

    private String resolveWorldName(OfflinePlayer player) {
        World world = resolveWorld(player);
        return world == null ? null : world.getName();
    }

    private Double getBalance(OfflinePlayer player) {
        if (!isAvailable()) {
            return null;
        }

        try {
            Object result = getBalanceMethod.invoke(economyProvider, player);
            if (result instanceof Number number) {
                return number.doubleValue();
            }
        } catch (Exception ignored) {
            return null;
        }

        return null;
    }

    private void clear() {
        this.economyProvider = null;
        this.getBalanceMethod = null;
        this.withdrawMethod = null;
        this.depositMethod = null;
        this.chatProvider = null;
        this.chatPrefixMethod = null;
        this.chatPrefixMode = ChatPrefixMode.NONE;
    }

    private Class<?> getChatClass() {
        try {
            return Class.forName("net.milkbowl.vault.chat.Chat");
        } catch (ClassNotFoundException ex) {
            return Object.class;
        }
    }

    private Class<?> getEconomyClass() {
        try {
            return Class.forName("net.milkbowl.vault.economy.Economy");
        } catch (ClassNotFoundException ex) {
            return Object.class;
        }
    }

    private enum ChatPrefixMode {
        NONE,
        OFFLINE_PLAYER,
        PLAYER,
        WORLD_NAME,
        WORLD_STRING_NAME
    }
}
