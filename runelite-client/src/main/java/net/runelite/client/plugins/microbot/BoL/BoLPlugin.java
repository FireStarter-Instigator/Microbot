package net.runelite.client.plugins.microbot.BoL;

import com.google.inject.Provides;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.events.GameTick;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.microbot.BoL.scripts.NeverLogoutScript;
import net.runelite.client.plugins.microbot.Microbot;
import net.runelite.client.plugins.microbot.util.dialogues.Rs2Dialogue;

import javax.inject.Inject;
import java.awt.*;

@PluginDescriptor(
        name = PluginDescriptor.Bee + "BoL",
        description = "Reduced Qol",
        tags = {"QoL", "Bee"},
        enabledByDefault = false
)
@Slf4j
public class BoLPlugin extends Plugin {

    @Inject
    private BoLConfig config;
    @Inject
    BoLScript exampleScript;
    @Provides
    BoLConfig provideConfig(ConfigManager configManager) {
        return configManager.getConfig(BoLConfig.class);
    }


    @Override
    protected void startUp() throws AWTException {
        exampleScript.run(config);
    }

    protected void shutDown() {
        exampleScript.shutdown();
    }

    @Subscribe
    public void onGameTick(GameTick event) {
        if (!Microbot.isLoggedIn()) return;
        if (config.neverLogout()) {
            NeverLogoutScript.onGameTick(event);
        }
        if (config.Dialogues()) {
            if (Rs2Dialogue.isInDialogue()) {
                System.out.println("there is a dialogue box");
            Rs2Dialogue.clickContinue();}
        }
    }

}
