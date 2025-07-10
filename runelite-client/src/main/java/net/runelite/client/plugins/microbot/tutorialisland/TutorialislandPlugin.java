package net.runelite.client.plugins.microbot.tutorialisland;

import com.google.gson.Gson;
import com.google.inject.Provides;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;

import javax.inject.Inject;
import java.awt.*;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

@PluginDescriptor(
        name = PluginDescriptor.Mocrosoft + "TutorialIsland",
        description = "Microbot tutorialIsland plugin",
        tags = {"TutorialIsland", "microbot"},
        enabledByDefault = false
)
@Slf4j
public class TutorialislandPlugin extends Plugin {
    
    @Getter
    private boolean toggleMusic;
    @Getter
    private boolean toggleRoofs;
    @Getter
    private boolean toggleLevelUp;
    @Getter
    private boolean toggleShiftDrop;
    @Getter
    private boolean toggleDevOverlay;

    private static final String INVITE_LIST_FILE = System.getProperty("user.home") + File.separator + ".runelite" + File.separator + "invite_list.json";
    private final Gson gson = new Gson();
    
    @Inject
    private TutorialIslandConfig config;
    @Provides
    TutorialIslandConfig provideConfig(ConfigManager configManager) {
        return configManager.getConfig(TutorialIslandConfig.class);
    }

    @Inject
    private OverlayManager overlayManager;
    @Inject
    private TutorialIslandOverlay tutorialIslandOverlay;

    @Inject
    TutorialIslandScript tutorialIslandScript;


    @Override
    protected void startUp() throws AWTException {
        toggleMusic = config.toggleMusic();
        toggleRoofs = config.toggleRoofs();
        toggleLevelUp = config.toggleDisableLevelUp();
        toggleShiftDrop = config.toggleShiftDrop();
        toggleDevOverlay = config.toggleDevOverlay();
        if (overlayManager != null) {
            overlayManager.add(tutorialIslandOverlay);
        }
        createInviteListIfNotExists();
        tutorialIslandScript.run(config);
    }

    private void createInviteListIfNotExists() {
        File file = new File(INVITE_LIST_FILE);

        if (!file.exists()) {
            try {
                // Create empty JSON array
                String[] emptyArray = new String[0];
                try (FileWriter writer = new FileWriter(file)) {
                    gson.toJson(emptyArray, writer);
                    System.out.println("Created invite list file: " + INVITE_LIST_FILE);
                }
            } catch (IOException e) {
                System.out.println("Error creating invite list file: " + e.getMessage());
            }
        }
    }

    protected void shutDown() {
        tutorialIslandScript.shutdown();
        overlayManager.remove(tutorialIslandOverlay);
    }

    @Subscribe
    public void onConfigChanged(final ConfigChanged event) {
        if (!event.getGroup().equals(TutorialIslandConfig.configGroup)) return;
        
        if (event.getKey().equals(TutorialIslandConfig.toggleMusic)) {
            toggleMusic = config.toggleMusic();
        }
        
        if (event.getKey().equals(TutorialIslandConfig.toggleRoofs)) {
            toggleRoofs = config.toggleRoofs();
        }

        if (event.getKey().equals(TutorialIslandConfig.toggleLevelUp)) {
            toggleLevelUp = config.toggleDisableLevelUp();
        }

        if (event.getKey().equals(TutorialIslandConfig.toggleShiftDrop)) {
            toggleShiftDrop = config.toggleShiftDrop();
        }

        if (event.getKey().equals(TutorialIslandConfig.toggleDevOverlay)) {
            toggleDevOverlay = config.toggleDevOverlay();
        }
    }
}
