package de.luxsim.nexosSMPDe.feature.server.command;

import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.message.MessageService;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;

public final class RepairCommand implements CommandExecutor {

    private final PluginSettings settings;
    private final MessageService messages;

    public RepairCommand(PluginSettings settings, MessageService messages) {
        this.settings = settings;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Nur Spieler können das nutzen.");
            return true;
        }
        if (!player.hasPermission(settings.repairPermission())) {
            player.sendMessage(messages.withPrefix("global.no-permission", settings));
            return true;
        }

        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType() == Material.AIR || hand.getType().getMaxDurability() <= 0) {
            player.sendMessage(messages.withPrefix("utility.repair-invalid-item", settings));
            return true;
        }

        ItemMeta meta = hand.getItemMeta();
        if (meta instanceof Damageable damageable) {
            if (damageable.getDamage() <= 0) {
                player.sendMessage(messages.withPrefix("utility.repair-already-full", settings));
                return true;
            }
            damageable.setDamage(0);
            hand.setItemMeta(meta);
            player.sendMessage(messages.withPrefix("utility.repair-success", settings));
            return true;
        }

        player.sendMessage(messages.withPrefix("utility.repair-invalid-item", settings));
        return true;
    }
}
