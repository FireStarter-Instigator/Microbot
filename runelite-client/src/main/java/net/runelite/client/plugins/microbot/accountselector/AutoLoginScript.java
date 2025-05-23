package net.runelite.client.plugins.microbot.accountselector;

import net.runelite.api.GameState;
import net.runelite.client.plugins.microbot.Microbot;
import net.runelite.client.plugins.microbot.Script;
import net.runelite.client.plugins.microbot.breakhandler.BreakHandlerPlugin;
import net.runelite.client.plugins.microbot.util.security.Login;

import java.util.concurrent.TimeUnit;

public class AutoLoginScript extends Script {

    public boolean run(AutoLoginConfig autoLoginConfig) {
        mainScheduledFuture = scheduledExecutorService.scheduleWithFixedDelay(() -> {
            try {
                if (!super.run()) return;

                if (Microbot.getClient().getGameState() == GameState.LOGIN_SCREEN) {
                    sleep(10000);
                    if (!Microbot.isPluginEnabled(BreakHandlerPlugin.class)) {
                        startBreakHandlerPlugin();
                    }
                    sleep(10000);
                    String username;
                    String password;

                    switch (Microbot.activeAccountIndex) {
                        case 0:
                            username = autoLoginConfig.account1Username();
                            password = autoLoginConfig.account1Password();
                            break;
                        case 1:
                            username = autoLoginConfig.account2Username();
                            password = autoLoginConfig.account2Password();
                            break;
                        case 2:
                            username = autoLoginConfig.account3Username();
                            password = autoLoginConfig.account3Password();
                            break;
                        case 3:
                            username = autoLoginConfig.account4Username();
                            password = autoLoginConfig.account4Password();
                            break;
                        case 4:
                            username = autoLoginConfig.account5Username();
                            password = autoLoginConfig.account5Password();
                            break;
                        case 5:
                            username = autoLoginConfig.account6Username();
                            password = autoLoginConfig.account6Password();
                            break;
                        case 6:
                            username = autoLoginConfig.account7Username();
                            password = autoLoginConfig.account7Password();
                            break;
                        default:
                            username = autoLoginConfig.account1Username();
                            password = autoLoginConfig.account1Password();
                            break;
                    }

                    int world = autoLoginConfig.useRandomWorld()
                            ? Login.getRandomWorld(autoLoginConfig.isMember())
                            : autoLoginConfig.world();

                    new Login(username, password, world);

                    sleepUntil(Microbot::isLoggedIn, 60000);
                    if (!Microbot.isPluginEnabled(BreakHandlerPlugin.class)) {
                        startBreakHandlerPlugin();
                    }
                }

            } catch (Exception ex) {
                Microbot.logStackTrace(this.getClass().getSimpleName(), ex);
            }
        }, 0, 1000, TimeUnit.MILLISECONDS);
        return true;
    }

    /**
     * Stops the BreakHandlerPlugin if it's currently active.
     *
     * @return true if the plugin was successfully stopped, false if it was not found or not active.
     */
    public static boolean stopBreakHandlerPlugin() {
        // Attempt to retrieve the BreakHandlerPlugin from the active plugin list
        BreakHandlerPlugin breakHandlerPlugin = (BreakHandlerPlugin) Microbot.getPluginManager().getPlugins().stream()
                .filter(plugin -> plugin.getClass().getName().equals(BreakHandlerPlugin.class.getName()))
                .findFirst()
                .orElse(null);

        // Check if the plugin was found
        if (breakHandlerPlugin == null) {
            System.out.println("BreakHandlerPlugin not found or not running.");
            return false;
        }

        Microbot.getClientThread().invokeLater(() -> {
            try {
                Microbot.getPluginManager().setPluginEnabled(breakHandlerPlugin, false);
                Microbot.stopPlugin(breakHandlerPlugin);
            } catch (Exception e) {
                Microbot.log("Error stopping plugin", e);
            }
        });
        return true;
    }

/**
 * Starts the BreakHandlerPlugin if it's currently active.
 */
public static void startBreakHandlerPlugin() {
    // Attempt to retrieve the BreakHandlerPlugin from the active plugin list
    BreakHandlerPlugin breakHandlerPlugin = (BreakHandlerPlugin) Microbot.getPluginManager().getPlugins().stream()
            .filter(plugin -> plugin.getClass().getName().equals(BreakHandlerPlugin.class.getName()))
            .findFirst()
            .orElse(null);

    Microbot.getClientThread().invokeLater(() -> {
        try {
            Microbot.getPluginManager().setPluginEnabled(breakHandlerPlugin, false);
            Microbot.startPlugin(breakHandlerPlugin);
        } catch (Exception e) {
            Microbot.log("Error starting plugin", e);
        }
    });
}
}
