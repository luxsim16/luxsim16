package de.luxsim.nexosSMPDe.feature.player.starterkit;

import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.message.MessageService;
import de.luxsim.nexosSMPDe.util.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public final class StarterKitService {

    private final PluginSettings settings;
    private final MessageService messages;

    public StarterKitService(PluginSettings settings, MessageService messages) {
        this.settings = settings;
        this.messages = messages;
    }

    public boolean shouldGiveOnJoin(Player player) {
        if (!settings.isStarterKitEnabled()) {
            return false;
        }

        if (settings.isStarterKitOnFirstJoinEnabled()) {
            return !player.hasPlayedBefore();
        }

        return true;
    }

    public void giveStarterKit(Player player) {
        player.getInventory().setHelmet(new ItemStack(Material.CHAINMAIL_HELMET));
        player.getInventory().setChestplate(new ItemStack(Material.CHAINMAIL_CHESTPLATE));
        player.getInventory().setLeggings(new ItemStack(Material.CHAINMAIL_LEGGINGS));
        player.getInventory().setBoots(new ItemStack(Material.CHAINMAIL_BOOTS));

        player.getInventory().addItem(new ItemStack(Material.STONE_SWORD));
        player.getInventory().addItem(new ItemStack(Material.STONE_PICKAXE));
        player.getInventory().addItem(new ItemStack(Material.STONE_AXE));
        player.getInventory().addItem(new ItemStack(Material.COOKED_BEEF, settings.starterKitSteakAmount()));

        player.sendMessage(messages.withPrefix("starter-kit.received", settings));
        runCrateCommand(player);
    }

    public void sendFirstJoinMessage(Player player) {
        int playerCount = Bukkit.getOfflinePlayers().length;
        List<String> lines = messages.getStringList("starter-kit.first-join-welcome");

        for (String line : lines) {
            player.sendMessage(ColorUtil.colorize(line)
                    .replace("%player%", player.getName())
                    .replace("%playercount%", String.valueOf(playerCount)));
        }
    }

    private void runCrateCommand(Player player) {
        if (!settings.isStarterKitCrateCommandEnabled()) {
            return;
        }

        String command = settings.starterKitCrateCommand().replace("%player%", player.getName());
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
    }
}
