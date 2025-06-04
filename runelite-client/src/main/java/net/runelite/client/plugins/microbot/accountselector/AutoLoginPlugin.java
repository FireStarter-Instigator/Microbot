package net.runelite.client.plugins.microbot.accountselector;

import com.google.inject.Provides;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.client.Notifier;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.ProfileManager;
import net.runelite.client.game.WorldService;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.microbot.Microbot;
import net.runelite.client.plugins.microbot.util.mouse.VirtualMouse;
import net.runelite.client.ui.overlay.OverlayManager;

import javax.inject.Inject;
import java.awt.*;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@PluginDescriptor(
        name = PluginDescriptor.Mocrosoft + "AutoLogin",
        description = "Microbot autologin plugin",
        tags = {"account", "microbot", "login"},
        enabledByDefault = false
)
@Slf4j
public class AutoLoginPlugin extends Plugin {
    @Inject
    private Client client;
    @Inject
    private ClientThread clientThread;
    @Inject
    Notifier notifier;
    @Inject
    ProfileManager profileManager;
    @Inject
    WorldService worldService;
    @Inject
    AutoLoginScript accountSelectorScript;
    @Inject
    private OverlayManager overlayManager;
    @Inject
    AccountTrackerOverlay accountTrackerOverlay;
    @Inject
    private ScheduledExecutorService scheduledExecutorService;
    private long startTimeMillis;

    public long getUptimeMillis() {
        return System.currentTimeMillis() - startTimeMillis;
    }


    @Inject
    AutoLoginConfig autoLoginConfig;
    @Provides
    AutoLoginConfig provideConfig(ConfigManager configManager) {
        return configManager.getConfig(AutoLoginConfig.class);
    }

    @Override
    protected void startUp() throws AWTException {
        Microbot.pauseAllScripts = false;
        Microbot.setClient(client);
        Microbot.setClientThread(clientThread);
        Microbot.setNotifier(notifier);
        Microbot.setMouse(new VirtualMouse());
        Microbot.setProfileManager(profileManager);
        Microbot.setWorldService(worldService);
        accountSelectorScript.run(autoLoginConfig);
        if (overlayManager != null) {
            overlayManager.add(accountTrackerOverlay);
        }
        startTimeMillis = System.currentTimeMillis();
        AccountSessionPersistence.loadSessionMap();
        scheduledExecutorService.scheduleWithFixedDelay(AccountSessionPersistence::saveSessionMap, 5, 5, TimeUnit.MINUTES); // Initial delay: 5m, Repeat: every 5m
    }

    protected void shutDown() {
        overlayManager.remove(accountTrackerOverlay);
        accountSelectorScript.shutdown();
    }

}
