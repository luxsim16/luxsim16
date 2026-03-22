package de.luxsim.nexosSMPDe.bootstrap;

import de.luxsim.nexosSMPDe.NexosSMPDe;
import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.feature.auctionhouse.command.AuctionHouseCommand;
import de.luxsim.nexosSMPDe.feature.auctionhouse.listener.AuctionHouseListener;
import de.luxsim.nexosSMPDe.feature.auctionhouse.service.AuctionHouseService;
import de.luxsim.nexosSMPDe.feature.auctionhouse.storage.AuctionHouseStorage;
import de.luxsim.nexosSMPDe.feature.casino.command.CasinoCommand;
import de.luxsim.nexosSMPDe.feature.casino.listener.CasinoListener;
import de.luxsim.nexosSMPDe.feature.casino.service.CasinoService;
import de.luxsim.nexosSMPDe.feature.chat.listener.ChatFormatListener;
import de.luxsim.nexosSMPDe.feature.automessage.AutoMessageService;
import de.luxsim.nexosSMPDe.feature.broadcast.BroadcastService;
import de.luxsim.nexosSMPDe.feature.broadcast.command.NexosBroadcastCommand;
import de.luxsim.nexosSMPDe.feature.keyall.KeyallService;
import de.luxsim.nexosSMPDe.feature.moderation.command.BanCommand;
import de.luxsim.nexosSMPDe.feature.moderation.command.BanListCommand;
import de.luxsim.nexosSMPDe.feature.moderation.command.KickCommand;
import de.luxsim.nexosSMPDe.feature.moderation.command.MuteCommand;
import de.luxsim.nexosSMPDe.feature.moderation.command.MuteHelpCommand;
import de.luxsim.nexosSMPDe.feature.moderation.command.UnbanCommand;
import de.luxsim.nexosSMPDe.feature.moderation.command.UnmuteCommand;
import de.luxsim.nexosSMPDe.feature.moderation.listener.BanListListener;
import de.luxsim.nexosSMPDe.feature.moderation.listener.MutedChatListener;
import de.luxsim.nexosSMPDe.feature.player.PlayerConnectionListener;
import de.luxsim.nexosSMPDe.feature.player.afk.AutoAfkService;
import de.luxsim.nexosSMPDe.feature.player.joinquit.JoinQuitService;
import de.luxsim.nexosSMPDe.feature.player.starterkit.StarterKitService;
import de.luxsim.nexosSMPDe.feature.playerbrowser.command.PlayerBrowserCommand;
import de.luxsim.nexosSMPDe.feature.playerbrowser.listener.PlayerBrowserListener;
import de.luxsim.nexosSMPDe.feature.playerbrowser.service.PlayerBrowserService;
import de.luxsim.nexosSMPDe.feature.vulcan.listener.VulcanAutoBanListener;
import de.luxsim.nexosSMPDe.feature.moderation.service.BanService;
import de.luxsim.nexosSMPDe.feature.server.AutoRestartService;
import de.luxsim.nexosSMPDe.feature.server.command.AnvilCommand;
import de.luxsim.nexosSMPDe.feature.server.command.FeedCommand;
import de.luxsim.nexosSMPDe.feature.server.command.ClearChatCommand;
import de.luxsim.nexosSMPDe.feature.server.command.ReloadYamlCommand;
import de.luxsim.nexosSMPDe.feature.server.command.RepairCommand;
import de.luxsim.nexosSMPDe.feature.server.command.SmithingTableCommand;
import de.luxsim.nexosSMPDe.feature.server.command.WorkbenchCommand;
import de.luxsim.nexosSMPDe.feature.server.listener.CommandCooldownListener;
import de.luxsim.nexosSMPDe.feature.security.DupeDetectorListener;
import de.luxsim.nexosSMPDe.feature.security.XrayDetectorListener;
import de.luxsim.nexosSMPDe.feature.support.AdutyCommand;
import de.luxsim.nexosSMPDe.feature.tablist.TablistService;
import de.luxsim.nexosSMPDe.message.MessageService;
import org.bukkit.command.CommandMap;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;

import java.lang.reflect.Field;
import java.util.Iterator;
import java.util.Map;

public final class PluginBootstrap {

    private final NexosSMPDe plugin;
    private final PluginSettings settings;
    private final MessageService messages;
    private KeyallService keyallService;
    private AutoMessageService autoMessageService;
    private AutoRestartService autoRestartService;
    private AutoAfkService autoAfkService;
    private TablistService tablistService;
    private BanService banService;

    public PluginBootstrap(NexosSMPDe plugin, PluginSettings settings, MessageService messages) {
        this.plugin = plugin;
        this.settings = settings;
        this.messages = messages;
    }

    public void enable() {
        this.banService = new BanService(plugin, settings, messages);
        registerBroadcastFeature();
        registerAutoRestartFeature();
        registerPlayerFeature();
        registerAutoAfkFeature();
        registerChatFeature();
        registerPlayerBrowserFeature();
        registerAuctionHouseFeature();
        registerModerationFeature();
        registerVulcanFeature();
        registerCasinoFeature();
        registerTablistFeature();
        registerSecurityFeature();
        registerServerCommands();
        registerKeyallFeature();
        registerAutoMessageFeature();
        plugin.getLogger().info("NexosSMP.de wurde aktiviert.");
    }

    public void disable() {
        if (keyallService != null) {
            keyallService.stop();
        }
        if (autoMessageService != null) {
            autoMessageService.stop();
        }
        if (autoRestartService != null) {
            autoRestartService.stop();
        }
        if (autoAfkService != null) {
            autoAfkService.stop();
        }
        if (tablistService != null) {
            tablistService.stop();
        }
        plugin.getLogger().info("NexosSMP.de wurde deaktiviert.");
    }

    private void registerBroadcastFeature() {
        BroadcastService broadcastService = new BroadcastService(plugin, settings, messages);
        NexosBroadcastCommand broadcastCommand = new NexosBroadcastCommand(settings, messages, broadcastService);
        registerCommand("broadcast", broadcastCommand, broadcastCommand);
    }


    private void registerAutoRestartFeature() {
        this.autoRestartService = new AutoRestartService(plugin);
        this.autoRestartService.start();
    }

    private void registerPlayerFeature() {
        JoinQuitService joinQuitService = new JoinQuitService(settings, messages);
        StarterKitService starterKitService = new StarterKitService(settings, messages);
        plugin.getServer().getPluginManager().registerEvents(
                new PlayerConnectionListener(plugin, settings, messages, banService, joinQuitService, starterKitService),
                plugin
        );
    }

    private void registerAutoAfkFeature() {
        this.autoAfkService = new AutoAfkService(plugin, settings);
        plugin.getServer().getPluginManager().registerEvents(autoAfkService, plugin);
        this.autoAfkService.start();
    }

    private void registerChatFeature() {
        plugin.getServer().getPluginManager().registerEvents(
                new ChatFormatListener(plugin),
                plugin
        );

        plugin.getServer().getPluginManager().registerEvents(
                new CommandCooldownListener(plugin, settings, messages),
                plugin
        );

        AdutyCommand adutyCommand = new AdutyCommand(settings, messages, plugin.getAdutyService());
        registerCommand("aduty", adutyCommand, adutyCommand);
    }

    private void registerPlayerBrowserFeature() {
        PlayerBrowserService playerBrowserService = new PlayerBrowserService(plugin);
        PlayerBrowserCommand playerBrowserCommand = new PlayerBrowserCommand(settings, messages, playerBrowserService);
        registerCommand("playerstats", playerBrowserCommand, null);

        plugin.getServer().getPluginManager().registerEvents(
                new PlayerBrowserListener(plugin, settings, messages, playerBrowserService),
                plugin
        );
    }

    private void registerAuctionHouseFeature() {
        AuctionHouseStorage storage = new AuctionHouseStorage(plugin);
        AuctionHouseService auctionHouseService = new AuctionHouseService(plugin, storage);
        AuctionHouseCommand auctionHouseCommand = new AuctionHouseCommand(settings, messages, auctionHouseService);
        registerCommand("auctionhouse", auctionHouseCommand, auctionHouseCommand);

        plugin.getServer().getPluginManager().registerEvents(
                new AuctionHouseListener(settings, messages, auctionHouseService),
                plugin
        );
    }

    private void registerTablistFeature() {
        this.tablistService = new TablistService(plugin);
        this.tablistService.start();
    }

    private void registerKeyallFeature() {
        this.keyallService = new KeyallService(plugin);
        this.keyallService.start();
    }

    private void registerModerationFeature() {
        BanCommand banCommand = new BanCommand(settings, messages, banService);
        registerCommand("ban", banCommand, banCommand);

        KickCommand kickCommand = new KickCommand(settings, messages, banService);
        registerCommand("kick", kickCommand, kickCommand);

        UnbanCommand unbanCommand = new UnbanCommand(plugin, settings, messages);
        registerCommand("unban", unbanCommand, unbanCommand);

        BanListCommand banListCommand = new BanListCommand(settings, messages, banService);
        registerCommand("banlistgui", banListCommand, banListCommand);

        MuteCommand muteCommand = new MuteCommand(plugin, settings, messages);
        registerCommand("mute", muteCommand, muteCommand);

        UnmuteCommand unmuteCommand = new UnmuteCommand(plugin, settings, messages);
        registerCommand("unmute", unmuteCommand, unmuteCommand);

        MuteHelpCommand muteHelpCommand = new MuteHelpCommand(plugin, settings, messages);
        registerCommand("mutehilfe", muteHelpCommand, null);

        plugin.getServer().getPluginManager().registerEvents(
                new MutedChatListener(plugin, settings, messages),
                plugin
        );
        plugin.getServer().getPluginManager().registerEvents(new BanListListener(banService), plugin);
    }



    private void registerVulcanFeature() {
        plugin.getServer().getPluginManager().registerEvents(new VulcanAutoBanListener(plugin, settings), plugin);
    }

    private void registerSecurityFeature() {
        plugin.getServer().getPluginManager().registerEvents(
                new DupeDetectorListener(plugin, settings, messages),
                plugin
        );
        plugin.getServer().getPluginManager().registerEvents(
                new XrayDetectorListener(plugin, settings, messages, banService),
                plugin
        );
    }

    private void registerCasinoFeature() {
        CasinoService casinoService = new CasinoService(plugin, messages);
        CasinoCommand casinoCommand = new CasinoCommand(casinoService, settings, messages);
        registerCommand("slot", casinoCommand, casinoCommand);

        plugin.getServer().getPluginManager().registerEvents(new CasinoListener(plugin, casinoService), plugin);
    }

    private void registerServerCommands() {
        ReloadYamlCommand reloadYamlCommand = new ReloadYamlCommand(plugin, settings, messages);
        registerCommand("nreload", reloadYamlCommand, null);

        FeedCommand feedCommand = new FeedCommand(settings, messages);
        registerCommand("feed", feedCommand, null);

        RepairCommand repairCommand = new RepairCommand(settings, messages);
        registerCommand("repair", repairCommand, null);

        WorkbenchCommand workbenchCommand = new WorkbenchCommand(settings, messages);
        registerCommand("workbench", workbenchCommand, null);

        AnvilCommand anvilCommand = new AnvilCommand(settings, messages);
        registerCommand("anvil", anvilCommand, null);

        SmithingTableCommand smithingTableCommand = new SmithingTableCommand(settings, messages);
        registerCommand("schmiedetisch", smithingTableCommand, null);

        ClearChatCommand clearChatCommand = new ClearChatCommand(settings, messages);
        registerCommand("clearchat", clearChatCommand, null);

    }

    private void registerAutoMessageFeature() {
        this.autoMessageService = new AutoMessageService(plugin);
        this.autoMessageService.start();
    }

    private void registerCommand(String name, org.bukkit.command.CommandExecutor executor, TabCompleter completer) {
        PluginCommand command = plugin.getCommand(name);
        if (command == null) {
            plugin.getLogger().severe("Command '" + name + "' fehlt in plugin.yml.");
            return;
        }

        if (!settings.isCommandEnabled(name)) {
            unregisterCommand(command);
            plugin.getLogger().info("Command '" + name + "' ist deaktiviert und wurde nicht registriert.");
            return;
        }

        command.setExecutor(executor);
        if (completer != null) {
            command.setTabCompleter(completer);
        }
    }

    @SuppressWarnings("unchecked")
    private void unregisterCommand(PluginCommand command) {
        try {
            Object commandMapObj = plugin.getServer().getClass().getMethod("getCommandMap").invoke(plugin.getServer());
            if (!(commandMapObj instanceof CommandMap commandMap)) {
                return;
            }

            command.unregister(commandMap);

            Field knownCommandsField = getKnownCommandsField(commandMap.getClass());
            if (knownCommandsField == null) {
                plugin.getLogger().warning("Konnte CommandMap.knownCommands nicht finden. Command '" + command.getName() + "' konnte ggf. nicht vollständig entfernt werden.");
                return;
            }

            knownCommandsField.setAccessible(true);
            Map<String, org.bukkit.command.Command> known = (Map<String, org.bukkit.command.Command>) knownCommandsField.get(commandMap);

            Iterator<Map.Entry<String, org.bukkit.command.Command>> iterator = known.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<String, org.bukkit.command.Command> entry = iterator.next();
                if (entry.getValue() == command) {
                    iterator.remove();
                }
            }

            String pluginKey = plugin.getName().toLowerCase() + ":";
            known.remove(command.getName().toLowerCase());
            known.remove(pluginKey + command.getName().toLowerCase());
            for (String alias : command.getAliases()) {
                known.remove(alias.toLowerCase());
                known.remove(pluginKey + alias.toLowerCase());
            }

            syncCommands();
        } catch (Exception ignored) {
        }
    }

    private Field getKnownCommandsField(Class<?> type) {
        Class<?> current = type;
        while (current != null) {
            try {
                return current.getDeclaredField("knownCommands");
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }
        return null;
    }

    private void syncCommands() {
        try {
            plugin.getServer().getClass().getMethod("syncCommands").invoke(plugin.getServer());
        } catch (Exception ignored) {
        }
    }
}
