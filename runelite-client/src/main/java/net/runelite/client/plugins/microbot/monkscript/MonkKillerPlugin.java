package net.runelite.client.plugins.microbot.monkscript;

import com.google.inject.Provides;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.microbot.Microbot;
import net.runelite.client.plugins.microbot.breakhandler.BreakHandlerScript;
import net.runelite.client.plugins.microbot.util.player.Rs2Player;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.Text;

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

    public volatile boolean flag = false;

    @Provides
    MonkKillerConfig provideConfig(ConfigManager configManager) {
        return configManager.getConfig(MonkKillerConfig.class);
    }

    @Subscribe
    public void onGameStateChanged(GameStateChanged event) {
        if (event.getGameState() == GameState.LOGGED_IN) {
            if (mainScheduledFuture == null || mainScheduledFuture.isCancelled() || mainScheduledFuture.isDone()) {
                if (!Rs2Player.isMoving()) {Microbot.log("GameState is LOGGED_IN and script was idle. Restarting run loop..."); monkKillerScript.run(config);}
            }
        }
    }

    private int tickCount = 0;
    public boolean superJammed = false;

    @Subscribe
    public void onGameTick(GameTick event) {
        if (!Rs2Player.isMoving() && !Rs2Player.isAnimating() && Microbot.monkKillerOn) {
            tickCount++;
        } else {
            tickCount = 0;
            superJammed = false;
        }

        if (tickCount >= 250) {
            Microbot.log("250 ticks without moving or animating monk");
            if (BreakHandlerScript.breakIn > 5) superJammed = true;
        }
    }


    @Subscribe
    public void onChatMessage(ChatMessage event) {
        //Microbot.log("Received message: " + event.getMessage() + " | Type: " + event.getType());
        if (event.getType() == ChatMessageType.GAMEMESSAGE) {
            String message = Text.removeTags(event.getMessage()).toLowerCase();
            if (message.contains("you can't light a fire here.")) {
                //Microbot.log("cannot light fire registered in plugin");
                autoWoodcuttingScript.cannotLightFire = true;
            }

            if (message.equals("you need an axe to chop down this tree.") || message.equals("you do not have an axe which you have the woodcutting level to use.")){
                autoWoodcuttingScript.axeError = true;
            }
        }
        }

    @Override
    protected void startUp() throws AWTException {

        Microbot.pauseAllScripts = false;

        new Thread(() -> {
            try {
                Thread.sleep(1000); // 1 second delay
                autoWoodcuttingScript.run();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }).start();

        monkKillerScript.run(config);

    }

    @Override
    protected void shutDown() {
        monkKillerScript.shutdown();
        autoWoodcuttingScript.shutdown();// Shutdown the script
    }
}
