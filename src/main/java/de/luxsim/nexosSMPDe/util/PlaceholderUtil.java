package de.luxsim.nexosSMPDe.util;

import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;

public final class PlaceholderUtil {

    private PlaceholderUtil() {
    }

    public static String apply(Player player, String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        String parsed = text;
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            parsed = PlaceholderAPI.setPlaceholders(player, parsed);
        }
        return applyParseMe(player, parsed);
    }

    public static String apply(OfflinePlayer player, String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        String parsed = text;
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            parsed = PlaceholderAPI.setPlaceholders(player, parsed);
        }
        return applyParseMe(player, parsed);
    }

    public static String applyGlobal(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        String parsed = text;
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            parsed = PlaceholderAPI.setPlaceholders((OfflinePlayer) null, parsed);
        }
        return applyParseMe(null, parsed);
    }

    private static String applyParseMe(OfflinePlayer player, String text) {
        Plugin parseMe = Bukkit.getPluginManager().getPlugin("ParseMe");
        if (parseMe == null) {
            return text;
        }

        String[] methodNames = {"parsePlaceholders", "setPlaceholders", "parse", "replace", "formatPlaceholders"};
        for (String methodName : methodNames) {
            String parsed = invokeIfPresent(parseMe, methodName, player, text);
            if (parsed != null) {
                return parsed;
            }
        }
        return text;
    }

    private static String invokeIfPresent(Plugin parseMe, String methodName, OfflinePlayer player, String text) {
        Object[][] argumentSets = {
                {player, text},
                {player instanceof Player online ? online : null, text},
                {text, player},
                {text, player instanceof Player online ? online : null}
        };

        for (Method method : parseMe.getClass().getMethods()) {
            if (!method.getName().equalsIgnoreCase(methodName) || method.getParameterCount() != 2 || method.getReturnType() != String.class) {
                continue;
            }

            for (Object[] arguments : argumentSets) {
                try {
                    Class<?>[] parameterTypes = method.getParameterTypes();
                    if (!isCompatible(parameterTypes[0], arguments[0]) || !isCompatible(parameterTypes[1], arguments[1])) {
                        continue;
                    }
                    Object result = method.invoke(parseMe, arguments);
                    if (result instanceof String parsed) {
                        return parsed;
                    }
                } catch (Exception ignored) {
                }
            }
        }
        return null;
    }

    private static boolean isCompatible(Class<?> parameterType, Object argument) {
        if (argument == null) {
            return !parameterType.isPrimitive();
        }
        return parameterType.isAssignableFrom(argument.getClass());
    }
}
