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
import net.runelite.client.plugins.microbot.Stew.StewConfig;
import net.runelite.client.plugins.microbot.Stew.StewPlugin;
import net.runelite.client.plugins.microbot.util.mouse.VirtualMouse;

import javax.inject.Inject;
import java.awt.*;
import java.util.concurrent.Executors;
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
    AutoLoginConfig autoLoginConfig;
    @Provides
    AutoLoginConfig provideConfig(ConfigManager configManager) {
        return configManager.getConfig(AutoLoginConfig.class);
    }

    private ScheduledExecutorService scheduler;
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
        // Start the periodic toggle scheduler
        startPeriodicToggle();
    }

    /**
     * Starts the periodic toggle of StewPlugin
     */
    private void startPeriodicToggle() {
        scheduler = Executors.newSingleThreadScheduledExecutor();

        // Toggle every 30 seconds (adjust as needed)
        scheduler.scheduleAtFixedRate(() -> {
            try {
                toggleStewPluginIfClanInviter();
            } catch (Exception e) {
                Microbot.log("Error during periodic StewPlugin toggle", e);
            }
        }, 30, 60 * 5, TimeUnit.SECONDS); // Initial delay: 30s, Period: 30s
    }

    /**
     * Resets StewPlugin (OFF then ON) only if it's enabled and has clanInviter config
     */
    private void toggleStewPluginIfClanInviter() {
        StewPlugin stewPlugin = getStewPlugin();

        if (stewPlugin == null) {
            return; // Plugin not found
        }

        // Check if plugin is enabled
        boolean isEnabled = Microbot.getPluginManager().isPluginEnabled(stewPlugin);
        if (!isEnabled) {
            return; // Plugin is not enabled, don't reset
        }

        // Check if plugin has clanInviter configuration
        if (!hasClanInviterConfig(stewPlugin)) {
            return; // Plugin doesn't have clanInviter config, don't reset
        }

        // Reset the plugin: Turn OFF then ON
        Microbot.log("Resetting StewPlugin (OFF -> ON) - clanInviter config detected");

        // First turn it OFF
        stopStewPlugin();

        // Wait a moment then turn it back ON
        scheduler.schedule(() -> {
            startStewPlugin();
            Microbot.log("StewPlugin reset complete (turned back ON)");
        }, 5, TimeUnit.SECONDS); // 2 second delay between OFF and ON
    }

    /**
     * Checks if StewPlugin has clanInviter configuration enabled
     */
    private boolean hasClanInviterConfig(StewPlugin stewPlugin) {
        try {
            // Use reflection to access the private config field
            java.lang.reflect.Field configField = stewPlugin.getClass().getDeclaredField("config");
            configField.setAccessible(true);
            StewConfig config = (StewConfig) configField.get(stewPlugin);

            // Check if clanInviter is enabled
            return config != null && config.clanInviter();

        } catch (Exception e) {
            Microbot.log("Error checking StewPlugin clanInviter config", e);
            return false;
        }
    }

    /**
     * Gets the StewPlugin instance
     */
    private StewPlugin getStewPlugin() {
        return (StewPlugin) Microbot.getPluginManager().getPlugins().stream()
                .filter(plugin -> plugin.getClass().getName().equals(StewPlugin.class.getName()))
                .findFirst()
                .orElse(null);
    }

    /**
     * Stops the StewScript if it's currently active.
     */
    public static boolean stopStewPlugin() {
        StewPlugin stewPlugin = (StewPlugin) Microbot.getPluginManager().getPlugins().stream()
                .filter(plugin -> plugin.getClass().getName().equals(StewPlugin.class.getName()))
                .findFirst()
                .orElse(null);

        if (stewPlugin == null) {
            System.out.println("StewPlugin not found or not running.");
            return false;
        }

        Microbot.getClientThread().invokeLater(() -> {
            try {
                Microbot.getPluginManager().setPluginEnabled(stewPlugin, false);
                Microbot.stopPlugin(stewPlugin);
            } catch (Exception e) {
                Microbot.log("Error stopping StewPlugin", e);
            }
        });
        return true;
    }

    /**
     * Starts stewplugin if it's currently active.
     */
    public static void startStewPlugin() {
        StewPlugin stewPlugin = (StewPlugin) Microbot.getPluginManager().getPlugins().stream()
                .filter(plugin -> plugin.getClass().getName().equals(StewPlugin.class.getName()))
                .findFirst()
                .orElse(null);

        if (stewPlugin == null) {
            return;
        }

        Microbot.getClientThread().invokeLater(() -> {
            try {
                Microbot.getPluginManager().setPluginEnabled(stewPlugin, true);
                Microbot.startPlugin(stewPlugin);
            } catch (Exception e) {
                Microbot.log("Error starting StewPlugin", e);
            }
        });
    }

    protected void shutDown() {
        accountSelectorScript.shutdown();
    }

}
