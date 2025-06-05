package net.runelite.client.plugins.microbot.accountselector;

import net.runelite.api.GameState;
import net.runelite.api.Skill;
import net.runelite.client.plugins.microbot.Microbot;
import net.runelite.client.plugins.microbot.MossKiller.MossKillerPlugin;
import net.runelite.client.plugins.microbot.Script;
import net.runelite.client.plugins.microbot.breakhandler.BreakHandlerPlugin;
import net.runelite.client.plugins.microbot.monkscript.MonkKillerPlugin;
import net.runelite.client.plugins.microbot.util.security.Login;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

public class AutoLoginScript extends Script {

    private boolean manualLogin = false;
    private boolean firstRun = true;
    private final Set<Integer> blacklistedAccounts = new HashSet<>();

    public boolean run(AutoLoginConfig autoLoginConfig) {
        mainScheduledFuture = scheduledExecutorService.scheduleWithFixedDelay(() -> {
            try {
                if (!super.run()) return;

                if (firstRun && !autoLoginConfig.usePersistentSessionData()) {
                    Microbot.activeAccountIndex = autoLoginConfig.startingAccountIndex();
                    firstRun = false;
                } else if (firstRun && autoLoginConfig.usePersistentSessionData()) {
                    // First, try to find a non-freshie account with the lowest playtime
                    int minNonFreshieIndex = -1;
                    long minNonFreshieTime = Long.MAX_VALUE;

                    // Then, find the freshie with the lowest playtime as fallback
                    int minFreshieIndex = -1;
                    long minFreshieTime = Long.MAX_VALUE;

                    for (Map.Entry<Integer, Microbot.AccountSessionData> entry : Microbot.accountSessionMap.entrySet()) {
                        long time = entry.getValue().totalLoginTime;
                        boolean isFreshie = entry.getValue().isFreshie; // Assuming this field exists in AccountSessionData

                        if (!isFreshie && time < minNonFreshieTime) {
                            minNonFreshieTime = time;
                            minNonFreshieIndex = entry.getKey();
                        } else if (isFreshie && time < minFreshieTime) {
                            minFreshieTime = time;
                            minFreshieIndex = entry.getKey();
                        }
                    }

                    // Prioritize non-freshie accounts, fall back to freshie if no non-freshie available
                    if (minNonFreshieIndex != -1) {
                        Microbot.activeAccountIndex = minNonFreshieIndex;
                        Microbot.log("Starting with non-freshie account " + Microbot.activeAccountIndex + " with total playtime: " + minNonFreshieTime);
                    } else if (minFreshieIndex != -1) {
                        Microbot.activeAccountIndex = minFreshieIndex;
                        Microbot.log("No non-freshie accounts available. Starting with freshie account " + Microbot.activeAccountIndex + " with lowest total playtime: " + minFreshieTime);
                    } else {
                        Microbot.activeAccountIndex = 0; // Default fallback
                        Microbot.log("No accounts found in session data. Using default account 0.");
                    }

                    firstRun = false;
                }


                if (Microbot.monkKillerOn) {
                    sleep(30000);
                     if (!Microbot.isPluginEnabled(MonkKillerPlugin.class)) {
                         startMonkKillerPlugin();
                     Microbot.monkKillerOn = false;
                     }

                }

                if (Microbot.mossKillerOn) {
                    sleep(15000);
                    if (!Microbot.isPluginEnabled(MossKillerPlugin.class)) {
                        startMossKillerPlugin();
                    }
                    Microbot.mossKillerOn = false;
                }

                if (Microbot.getClient().getGameState() == GameState.LOGIN_SCREEN || manualLogin) {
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
                        case 7:
                            username = autoLoginConfig.account8Username();
                            password = autoLoginConfig.account8Password();
                            break;
                        case 8:
                            username = autoLoginConfig.account9Username();
                            password = autoLoginConfig.account9Password();
                            break;
                        case 9:
                            username = autoLoginConfig.account10Username();
                            password = autoLoginConfig.account10Password();
                            break;
                        case 10:
                            username = autoLoginConfig.account11Username();
                            password = autoLoginConfig.account11Password();
                            break;
                        case 11:
                            username = autoLoginConfig.account12Username();
                            password = autoLoginConfig.account12Password();
                            break;
                        default:
                            Microbot.log("Invalid account index: " + Microbot.activeAccountIndex);
                            return;
                    }

                    int world = autoLoginConfig.useRandomWorld()
                            ? Login.getRandomWorld(autoLoginConfig.isMember())
                            : autoLoginConfig.world();

                    if (blacklistedAccounts.contains(Microbot.activeAccountIndex)) {
                        Microbot.log("Account index " + Microbot.activeAccountIndex + " is blacklisted, skipping login.");
                        Microbot.activeAccountIndex++;
                        return;
                    }

                    new Login(username, password, world);

                    Microbot.AccountSessionData data = Microbot.accountSessionMap.getOrDefault(Microbot.activeAccountIndex, new Microbot.AccountSessionData());
                    boolean runMossKiller;

                    if (!autoLoginConfig.usePersistentSessionData()) {
                        // Manual config/testing mode - your original logic
                        boolean invert = autoLoginConfig.invertMossToggle();
                        boolean toggle = Microbot.accountToggleMap.getOrDefault(Microbot.activeAccountIndex, false);
                        runMossKiller = invert ? !toggle : toggle;
                        Microbot.accountToggleMap.put(Microbot.activeAccountIndex, !toggle);
                        Microbot.log("Config override: runMossKiller = " + runMossKiller);
                    } else {
                        // Persistent mode: alternate based on previous task
                        String last = data.lastActivity;
                        if (last == null || last.isEmpty()) {
                            // First time → start with mossies (or flip a coin here if you want)
                            runMossKiller = true;
                            Microbot.log("No lastActivity found, defaulting to MossKiller");
                        } else {
                            runMossKiller = "monks".equalsIgnoreCase(last);
                            Microbot.log("Alternating based on lastActivity: " + last + " → " + (runMossKiller ? "mossies" : "monks"));
                        }
                    }

                    //set the new mode
                    if (runMossKiller) {
                        data.lastActivity = "mossies";
                        Microbot.mossKillerOn = true;
                        Microbot.log("Starting MossKiller");
                    } else {
                        data.lastActivity = "monks";
                        Microbot.monkKillerOn = true;
                        Microbot.log("Starting MonkKiller");
                    }

                    Microbot.accountSessionMap.put(Microbot.activeAccountIndex, data);

                    sleepUntil(Microbot::isLoggedIn, 60000);

                    if (Microbot.getClient().getLoginIndex() == 14) {
                        Microbot.log("Detected disabled/banned account screen (loginIndex 14)");
                        Microbot.getMouse().click(381, 327); // Click "Back"
                        sleep(2000);

                        // Mark as banned
                        data.isBanned = true;
                        Microbot.accountSessionMap.put(Microbot.activeAccountIndex, data);

                        blacklistedAccounts.add(Microbot.activeAccountIndex);
                        Microbot.activeAccountIndex++;
                        return;
                    }

                    if (!Microbot.isPluginEnabled(BreakHandlerPlugin.class)) {
                        startBreakHandlerPlugin();
                    }

                    if (data.loginTime == -1) {
                        data.loginTime = System.currentTimeMillis();
                        Microbot.log("Login time initialized for account " + Microbot.activeAccountIndex);
                    } else {
                        Microbot.log("Login time preserved for account " + Microbot.activeAccountIndex);
                    }

                    if (data.startDefXp == -1) {
                        int defXp = Microbot.getClient().getSkillExperience(Skill.DEFENCE);
                        data.startDefXp = Math.max(0, defXp);
                    }

                    if (Microbot.getClient().getRealSkillLevel(Skill.DEFENCE) < 20) {
                        data.isFreshie = true;
                    }

                    data.isOnline = true;
                    Microbot.accountSessionMap.put(Microbot.activeAccountIndex, data);
                    logoutOtherAccounts(Microbot.activeAccountIndex);

                    if (manualLogin) manualLogin = false;
                }

                long millisSinceBreakHandler = System.currentTimeMillis() - Microbot.breakHandlerLastSeen;

                if (millisSinceBreakHandler >= 5 * 60 * 1000) {
                    Microbot.log("BreakHandler has been OFF for 5 minutes or more!");
                    manualLogin = true;
                }

            } catch (Exception ex) {
                Microbot.logStackTrace(this.getClass().getSimpleName(), ex);
            }
        }, 0, 1000, TimeUnit.MILLISECONDS);
        return true;
    }

    private void logoutOtherAccounts(int activeIndex) {
        for (int i = 0; i < 12; i++) {
            if (i == activeIndex) continue;

            Microbot.AccountSessionData data = Microbot.accountSessionMap.get(i);
            if (data != null && data.isOnline) {
                // It's online but shouldn't be — mark as offline
                long delta = 0;
                if (data.loginTime != -1) {
                    delta = System.currentTimeMillis() - data.loginTime;
                    data.totalLoginTime += delta;
                }
                data.loginTime = -1;
                data.isOnline = false;
                data.currentDefXp = Microbot.getClient().getSkillExperience(Skill.DEFENCE);
                Microbot.accountSessionMap.put(i, data);

                Microbot.log("🔻 Forcing logout of ACC " + i + ", added " + delta + "ms");
            }
        }
    }


    protected void shutDown() {
        manualLogin = false;
        firstRun = true;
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
                Microbot.log("Error stopping plugin breakhandler", e);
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
            Microbot.log("Error starting plugin breakhandler", e);
        }
    });
}

    /**
     * Stops the monkkillerplugin if it's currently active.
     *
     * @return true if the plugin was successfully stopped, false if it was not found or not active.
     */
    public static boolean stopMonkKillerPlugin() {
        // Attempt to retrieve the BreakHandlerPlugin from the active plugin list
        MonkKillerPlugin monkKillerPlugin = (MonkKillerPlugin) Microbot.getPluginManager().getPlugins().stream()
                .filter(plugin -> plugin.getClass().getName().equals(MonkKillerPlugin.class.getName()))
                .findFirst()
                .orElse(null);

        // Check if the plugin was found
        if (monkKillerPlugin == null) {
            System.out.println("Monkkillerplugin not found or not running.");
            return false;
        }

        Microbot.getClientThread().invokeLater(() -> {
            try {
                Microbot.getPluginManager().setPluginEnabled(monkKillerPlugin, false);
                Microbot.stopPlugin(monkKillerPlugin);
            } catch (Exception e) {
                Microbot.log("Error stopping plugin monk killer", e);
            }
        });
        return true;
    }

    /**
     * Starts themonkkillerplugin if it's currently active.
     */
    public static void startMonkKillerPlugin() {
        // Attempt to retrieve the BreakHandlerPlugin from the active plugin list
        MonkKillerPlugin monkKillerPlugin = (MonkKillerPlugin) Microbot.getPluginManager().getPlugins().stream()
                .filter(plugin -> plugin.getClass().getName().equals(MonkKillerPlugin.class.getName()))
                .findFirst()
                .orElse(null);

        Microbot.getClientThread().invokeLater(() -> {
            try {
                Microbot.getPluginManager().setPluginEnabled(monkKillerPlugin, true);
                Microbot.startPlugin(monkKillerPlugin);
            } catch (Exception e) {
                Microbot.log("Error starting plugin monk killer", e);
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

        if (mossKillerPlugin == null) {
            Microbot.log("MossKillerPlugin not found. Cannot start.");
            return false;
        }

        Microbot.getClientThread().invokeLater(() -> {
            try {
                Microbot.getPluginManager().setPluginEnabled(mossKillerPlugin, true);
                Microbot.startPlugin(mossKillerPlugin);
            } catch (Exception e) {
                Microbot.log("Error starting plugin mosskiller", e);
            }
        });
        return true;
    }
}
