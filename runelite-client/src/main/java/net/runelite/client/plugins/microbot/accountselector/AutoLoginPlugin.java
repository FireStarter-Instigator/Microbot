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
    private long pluginStartTimeMillis;

    public long getUptimeMillis() {
        return System.currentTimeMillis() - startTimeMillis;
    }
    public long getTotalAbsoluteMillis() {
        long currentSession = pluginStartTimeMillis > 0 ? System.currentTimeMillis() - pluginStartTimeMillis : 0;
        return AccountSessionPersistence.getTotalPluginRuntime() + currentSession;
    }
    private void updateAbsoluteRuntime() {
        if (pluginStartTimeMillis > 0) {
            long currentSession = System.currentTimeMillis() - pluginStartTimeMillis;
            long currentTotal = AccountSessionPersistence.getTotalPluginRuntime();
            AccountSessionPersistence.setTotalPluginRuntime(currentTotal + currentSession);
            pluginStartTimeMillis = System.currentTimeMillis(); // Reset for next update
        }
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
<<<<<<< Updated upstream
        AccountSessionPersistence.loadSessionMap();
        scheduledExecutorService.scheduleWithFixedDelay(AccountSessionPersistence::saveSessionMap, 5, 5, TimeUnit.MINUTES); // Initial delay: 5m, Repeat: every 5m
=======
        pluginStartTimeMillis = System.currentTimeMillis();
        String configFileName = autoLoginConfig.sessionFileName();
        AccountSessionPersistence.setFileName(configFileName);

        // Try to load session data if file exists
        if (AccountSessionPersistence.fileExists()) {
            AccountSessionPersistence.loadSessionMap();
        } else {
            Microbot.log("Session file not found yet. A new one will be created automatically.");
        }

        // 🟢 Always schedule saving
        scheduledExecutorService.scheduleWithFixedDelay(() -> {
            updateAbsoluteRuntime();
            AccountSessionPersistence.saveSessionMap();
        }, 5, 5, TimeUnit.MINUTES);
        // 🟡 Optional: write one time immediately to ensure file gets created on first launch
        updateAbsoluteRuntime();
        AccountSessionPersistence.saveSessionMap();
>>>>>>> Stashed changes
    }

    protected void shutDown() {
        updateAbsoluteRuntime();
        AccountSessionPersistence.saveSessionMap();
        overlayManager.remove(accountTrackerOverlay);
        accountSelectorScript.shutdown();
    }

}
