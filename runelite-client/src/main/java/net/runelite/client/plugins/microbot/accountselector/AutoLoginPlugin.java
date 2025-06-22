package net.runelite.client.plugins.microbot.accountselector;

import com.google.inject.Provides;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.events.GameTick;
import net.runelite.client.Notifier;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.ProfileManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.game.WorldService;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.microbot.Microbot;
import net.runelite.client.plugins.microbot.util.mouse.VirtualMouse;
import net.runelite.client.ui.overlay.OverlayManager;

import javax.inject.Inject;
import java.awt.*;
import java.io.File;
import java.util.Map;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import static net.runelite.api.Skill.DEFENCE;

@PluginDescriptor(
        name = PluginDescriptor.Mocrosoft + "AutoLogin",
        description = "Microbot autologin plugin",
        tags = {"account", "microbot", "login"},
        enabledByDefault = true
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
        if (overlayManager != null) {
            overlayManager.add(accountTrackerOverlay);
        }
        startTimeMillis = System.currentTimeMillis();
        pluginStartTimeMillis = System.currentTimeMillis();
        String configFileName = getSessionFileName();
        AccountSessionPersistence.setFileName(configFileName);

        // Try to load session data if file exists
        if (AccountSessionPersistence.fileExists()) {
            AccountSessionPersistence.loadSessionMap();
        } else {
            Microbot.log("Session file not found yet. A new one will be created automatically.");
        }
        accountSelectorScript.run(autoLoginConfig);
        // 🟢 Always schedule saving
        scheduledExecutorService.scheduleWithFixedDelay(() -> {
            updateAbsoluteRuntime();
            AccountSessionPersistence.saveSessionMap();
        }, 5, 5, TimeUnit.MINUTES);
        // 🟡 Optional: write one time immediately to ensure file gets created on first launch
        updateAbsoluteRuntime();
        AccountSessionPersistence.saveSessionMap();
    }

    private String getSessionFileName() {
        try {
            // Get the JAR file name
            String jarPath = getClass().getProtectionDomain().getCodeSource().getLocation().getPath();
            String jarName = new File(jarPath).getName();

            // Remove .jar extension and clean for filename
            String baseName = jarName.replaceAll("\\.jar$", "");
            String cleanJarName = baseName.replaceAll("[^a-zA-Z0-9]", "_").toLowerCase();

            // Safeguard: Add first 3 letters of first username from accounts.json
            String usernamePrefix = "";
            try {
                Map<String, AccountCredentials> accountData = AutoLoginConfig.loadAccountData("accounts.json");
                if (!accountData.isEmpty()) {
                    // Get the first account (index 0, or the lowest available index)
                    AccountCredentials firstAccount = accountData.get("0");
                    if (firstAccount == null) {
                        // If no index 0, get the first available account
                        firstAccount = accountData.values().iterator().next();
                    }

                    if (firstAccount != null && firstAccount.getUsername() != null) {
                        String username = firstAccount.getUsername().toLowerCase();
                        usernamePrefix = "_" + username.substring(0, Math.min(3, username.length()));
                    }
                }
            } catch (Exception e) {
                Microbot.log("Could not read first username for session filename: " + e.getMessage());
            }

            return "session_" + cleanJarName + usernamePrefix + ".json";

        } catch (Exception e) {
            return "session_default.json";
        }
    }

    @Subscribe
    public void onGameTick(GameTick event) {
        if (!Microbot.isLoggedIn() || Microbot.getClient().getLocalPlayer() == null) return;

        Microbot.AccountSessionData data = Microbot.accountSessionMap.get(Microbot.activeAccountIndex);
        if (data != null && data.startDefXp == -1) {
            int defXp = Microbot.getClient().getSkillExperience(DEFENCE);
            data.startDefXp = defXp;
            Microbot.log("startDefXp set via tick: " + defXp);
        }
    }


    protected void shutDown() {
        updateAbsoluteRuntime();
        AccountSessionPersistence.saveSessionMap();
        overlayManager.remove(accountTrackerOverlay);
        accountSelectorScript.shutdown();
    }

}
