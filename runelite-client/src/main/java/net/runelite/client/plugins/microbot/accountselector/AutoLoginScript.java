package net.runelite.client.plugins.microbot.accountselector;

import net.runelite.api.GameState;
import net.runelite.client.plugins.microbot.Microbot;
import net.runelite.client.plugins.microbot.Script;
import net.runelite.client.plugins.microbot.monkscript.MossKiller.MossKillerPlugin;
import net.runelite.client.plugins.microbot.monkscript.MossKiller.MossKillerScript;
import net.runelite.client.plugins.microbot.breakhandler.BreakHandlerPlugin;
import net.runelite.client.plugins.microbot.util.security.Login;

import java.util.concurrent.TimeUnit;

public class AutoLoginScript extends Script {

    public boolean run(AutoLoginConfig autoLoginConfig) {
        mainScheduledFuture = scheduledExecutorService.scheduleWithFixedDelay(() -> {
            try {
                if (!super.run()) return;

                if (Microbot.getClient().getGameState() == GameState.LOGIN_SCREEN) {

                    String username = Microbot.activate2ndAccount ? autoLoginConfig.account1Username() : autoLoginConfig.account2Username();
                    String password = Microbot.activate2ndAccount ? autoLoginConfig.account1Password() : autoLoginConfig.account2Password();

                    int world = autoLoginConfig.useRandomWorld()
                            ? Login.getRandomWorld(autoLoginConfig.isMember())
                            : autoLoginConfig.world();

                    new Login(username, password, world);

                    sleepUntil(Microbot::isLoggedIn, 60000);
                    if (Microbot.guard2ndSession) {
                    MossKillerScript.stopBreakHandlerPlugin();
                    System.out.println("attempting to turn off breakhandler plugin");
                    if (Microbot.pauseAllScripts) sleepUntil(() -> !Microbot.pauseAllScripts, 60000);
                    System.out.println("attempting to turn on breakhandler plugin");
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

    /**
     * Starts the MossKiller Plugin if it's currently active.
     *
     * @return true if the plugin was successfully stopped, false if it was not found or not active.
     */
    public static boolean startMossKillerPlugin() {
        // Attempt to retrieve the autologin from the active plugin list
        MossKillerPlugin mossKillerPlugin = (MossKillerPlugin) Microbot.getPluginManager().getPlugins().stream()
                .filter(plugin -> plugin.getClass().getName().equals(MossKillerPlugin.class.getName()))
                .findFirst()
                .orElse(null);

        Microbot.getClientThread().invokeLater(() -> {
            try {
                Microbot.getPluginManager().setPluginEnabled(mossKillerPlugin, true);
                Microbot.startPlugin(mossKillerPlugin);
            } catch (Exception e) {
                Microbot.log("Error stopping plugin", e);
            }
        });
        return true;
    }
}
