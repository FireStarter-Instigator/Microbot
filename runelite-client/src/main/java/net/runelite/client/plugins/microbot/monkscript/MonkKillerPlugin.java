package net.runelite.client.plugins.microbot.monkscript;

import com.google.inject.Provides;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.microbot.Microbot;
import net.runelite.client.ui.overlay.OverlayManager;

import javax.inject.Inject;
import java.awt.*;
import java.util.concurrent.ScheduledFuture;


@PluginDescriptor(
        name = PluginDescriptor.Bee + "Monk Killer",
        description = "Kills monks for training defense pure",
        tags = {"monks", "combat", "training"},
        enabledByDefault = false
)

@Slf4j
public class MonkKillerPlugin extends Plugin {

    @Inject
    private MonkKillerConfig config;

    @Inject
    private OverlayManager overlayManager;

    @Inject
    private MonkKillerScript monkKillerScript;

    @Inject
    private AutoWoodcuttingScript autoWoodcuttingScript;

    @Inject
    private Client client;
    private ScheduledFuture<?> mainScheduledFuture;


    public MonkKillerPlugin() {
        // No-argument constructor for the framework.
    }

    public MonkKillerPlugin(MonkKillerScript monkKillerScript) {
        this.monkKillerScript = monkKillerScript;
    }

    public boolean flag = false;

    @Provides
    MonkKillerConfig provideConfig(ConfigManager configManager) {
        return configManager.getConfig(MonkKillerConfig.class);
    }

    @Subscribe
    public void onGameStateChanged(GameStateChanged event) {
        if (event.getGameState() == GameState.LOGGED_IN) {
            if (mainScheduledFuture == null || mainScheduledFuture.isCancelled() || mainScheduledFuture.isDone()) {
                Microbot.log("GameState is LOGGED_IN and script was idle. Restarting run loop...");
                monkKillerScript.run(config); // Or call your safe wrapper to resume the script
            }
        }
    }

    @Subscribe
    public void onChatMessage(ChatMessage event) {
        if (event.getType() == ChatMessageType.GAMEMESSAGE) {
            String message = event.getMessage().toLowerCase();
            if (message.equals("you can't light a fire here.")){
                autoWoodcuttingScript.cannotLightFire = true;}
        }
    }

    @Override
    protected void startUp() throws AWTException {

        Microbot.pauseAllScripts = false;
        // Start the MonkKillerScript
        monkKillerScript.run(config);
        autoWoodcuttingScript.run();

    }

    @Override
    protected void shutDown() {
        monkKillerScript.shutdown();
        autoWoodcuttingScript.shutdown();// Shutdown the script
    }
}
