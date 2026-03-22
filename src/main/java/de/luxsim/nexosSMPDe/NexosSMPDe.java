package de.luxsim.nexosSMPDe;

import de.luxsim.nexosSMPDe.bootstrap.PluginBootstrap;
import de.luxsim.nexosSMPDe.config.PluginSettings;
import de.luxsim.nexosSMPDe.integration.VaultHook;
import de.luxsim.nexosSMPDe.integration.placeholder.NexosPlaceholderExpansion;
import de.luxsim.nexosSMPDe.feature.support.AdutyService;
import de.luxsim.nexosSMPDe.message.MessageService;
import de.luxsim.nexosSMPDe.storage.PlayerModerationStorage;
import de.luxsim.nexosSMPDe.storage.PlayerPointsStorage;
import org.bukkit.plugin.java.JavaPlugin;

public final class NexosSMPDe extends JavaPlugin {

    private PluginBootstrap bootstrap;
    private PluginSettings settings;
    private MessageService messageService;
    private VaultHook vaultHook;
    private PlayerPointsStorage playerPointsStorage;
    private PlayerModerationStorage playerModerationStorage;
    private AdutyService adutyService;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.settings = new PluginSettings(this);
        this.settings.reload();

        this.messageService = new MessageService(this);
        this.messageService.reload();

        this.vaultHook = new VaultHook();
        this.vaultHook.setup(this);

        this.playerPointsStorage = new PlayerPointsStorage(this);
        this.playerPointsStorage.load();

        this.playerModerationStorage = new PlayerModerationStorage(this);
        this.playerModerationStorage.load();

        this.adutyService = new AdutyService(this);

        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new NexosPlaceholderExpansion(this).register();
            getLogger().info("PlaceholderAPI Expansion registriert: %nexossmp_next_keyall_formatted% / %nexossmp_next_keyall_seconds%.");
        }

        this.bootstrap = new PluginBootstrap(this, settings, messageService);
        this.bootstrap.enable();
    }

    @Override
    public void onDisable() {
        if (this.bootstrap != null) {
            this.bootstrap.disable();
        }
    }

    public PluginSettings getSettings() {
        return settings;
    }

    public MessageService getMessageService() {
        return messageService;
    }

    public VaultHook getVaultHook() {
        return vaultHook;
    }

    public PlayerPointsStorage getPlayerPointsStorage() {
        return playerPointsStorage;
    }

    public PlayerModerationStorage getPlayerModerationStorage() {
        return playerModerationStorage;
    }

    public AdutyService getAdutyService() {
        return adutyService;
    }
}
