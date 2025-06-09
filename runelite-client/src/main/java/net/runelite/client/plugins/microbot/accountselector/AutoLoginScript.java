package net.runelite.client.plugins.microbot.accountselector;

import net.runelite.api.GameState;
import net.runelite.api.Skill;
import net.runelite.client.plugins.microbot.Microbot;
import net.runelite.client.plugins.microbot.MossKiller.MossKillerPlugin;
import net.runelite.client.plugins.microbot.Script;
import net.runelite.client.plugins.microbot.breakhandler.BreakHandlerPlugin;
import net.runelite.client.plugins.microbot.monkscript.MonkKillerPlugin;
import net.runelite.client.plugins.microbot.util.security.Login;

import java.util.*;
import java.util.concurrent.TimeUnit;

public class AutoLoginScript extends Script {

    private boolean manualLogin = false;
    private boolean firstRun = true;
    private final Set<Integer> blacklistedAccounts = new HashSet<>();
    private static final String ACCOUNTS_FILE = "accounts.json";

    public boolean run(AutoLoginConfig autoLoginConfig) {
        mainScheduledFuture = scheduledExecutorService.scheduleWithFixedDelay(() -> {
            try {
                if (!super.run()) return;

                if (firstRun && autoLoginConfig.usePersistentSessionData()) {
                    // Find the last account that was online
                    int lastOnlineAccount = -1;
                    for (Map.Entry<Integer, Microbot.AccountSessionData> entry : Microbot.accountSessionMap.entrySet()) {
                        if (entry.getValue().isOnline) {
                            lastOnlineAccount = Math.max(lastOnlineAccount, entry.getKey());
                        }
                    }

                    // Find accounts with lowest playtime, but prefer the one after the last online account
                    int bestNonFreshieIndex = -1;
                    long minNonFreshieTime = Long.MAX_VALUE;

                    int bestFreshieIndex = -1;
                    long minFreshieTime = Long.MAX_VALUE;

                    // Get all account indices and sort them to ensure consistent ordering
                    List<Integer> accountIndices = new ArrayList<>(Microbot.accountSessionMap.keySet());
                    Collections.sort(accountIndices);

                    for (Integer index : accountIndices) {
                        Microbot.AccountSessionData data = Microbot.accountSessionMap.get(index);
                        long time = data.totalLoginTime;
                        boolean isFreshie = data.isFreshie;

                        if (!isFreshie) {
                            // For non-freshies: prefer lower playtime, but if tied, prefer account after last online
                            if (time < minNonFreshieTime ||
                                    (time == minNonFreshieTime && shouldPreferThisAccount(index, bestNonFreshieIndex, lastOnlineAccount))) {
                                minNonFreshieTime = time;
                                bestNonFreshieIndex = index;
                            }
                        } else {
                            // For freshies: same logic
                            if (time < minFreshieTime ||
                                    (time == minFreshieTime && shouldPreferThisAccount(index, bestFreshieIndex, lastOnlineAccount))) {
                                minFreshieTime = time;
                                bestFreshieIndex = index;
                            }
                        }
                    }

                    // Select the best account
                    if (bestNonFreshieIndex != -1) {
                        Microbot.activeAccountIndex = bestNonFreshieIndex;
                        Microbot.log("Starting with non-freshie account " + Microbot.activeAccountIndex +
                                " (playtime: " + minNonFreshieTime + ", last online was: " + lastOnlineAccount + ")");
                    } else if (bestFreshieIndex != -1) {
                        Microbot.activeAccountIndex = bestFreshieIndex;
                        Microbot.log("Starting with freshie account " + Microbot.activeAccountIndex +
                                " (playtime: " + minFreshieTime + ", last online was: " + lastOnlineAccount + ")");
                    } else {
                        // No accounts in session data, start with account after last online, or 0 if none
                        Microbot.activeAccountIndex = (lastOnlineAccount != -1) ? lastOnlineAccount + 1 : 0;
                        Microbot.log("No accounts in session data. Starting with account " + Microbot.activeAccountIndex);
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

                    Map<String, AccountCredentials> accountData = AutoLoginConfig.loadAccountData(ACCOUNTS_FILE);
                    System.out.println("Account data size: " + accountData.size());
                    System.out.println("Account data contents: " + accountData);

                    // Only get credentials for the CURRENT active account
                    String accountKey = String.valueOf(Microbot.activeAccountIndex);
                    AccountCredentials credentials = accountData.get(accountKey);

                    if (credentials == null) {
                        Microbot.log("No credentials found for account index: " + Microbot.activeAccountIndex);
                        return;
                    }

                    Microbot.AccountSessionData data = Microbot.accountSessionMap.get(Microbot.activeAccountIndex);
                    if (data == null) {
                        data = new Microbot.AccountSessionData();
                        Microbot.accountSessionMap.put(Microbot.activeAccountIndex, data);
                    }

                    if (blacklistedAccounts.contains(Microbot.activeAccountIndex)) {
                        Microbot.log("Account index " + Microbot.activeAccountIndex + " is blacklisted, skipping login.");
                        Microbot.activeAccountIndex++;
                        return;
                    }

                    String username = credentials.getUsername();
                    String password = credentials.getPassword();

                    Microbot.log("Logging in with account " + Microbot.activeAccountIndex);

                    int world = autoLoginConfig.useRandomWorld()
                            ? Login.getRandomWorld(autoLoginConfig.isMember())
                            : autoLoginConfig.world();

                    new Login(username, password, world);
                    System.out.println("Triggered login for account " + Microbot.activeAccountIndex);

                    // Replace the activity switching logic with this:

                    boolean runMossKiller;

                    // Check if this account already has an activity set for this rotation
                    if (data.lastActivity != null && !data.lastActivity.isEmpty() && data.isOnline) {
                        // Account already has activity set and was online - just continue with same activity
                        runMossKiller = "mossies".equalsIgnoreCase(data.lastActivity);
                        Microbot.log("Account " + Microbot.activeAccountIndex + " continuing with existing activity: " + data.lastActivity);
                    } else {
                        // This is either:
                        // 1. First time this account is being used, OR
                        // 2. Account is coming back in rotation (was offline, now it's their turn again)

                        if (!autoLoginConfig.usePersistentSessionData()) {
                            // Manual config/testing mode - use toggle logic
                            boolean invert = autoLoginConfig.invertMossToggle();
                            boolean toggle = Microbot.accountToggleMap.getOrDefault(Microbot.activeAccountIndex, false);
                            runMossKiller = invert ? !toggle : toggle;
                            Microbot.accountToggleMap.put(Microbot.activeAccountIndex, !toggle);
                            Microbot.log("Account " + Microbot.activeAccountIndex + " new rotation - Config override: runMossKiller = " + runMossKiller);
                        } else {
                            // Persistent mode: alternate based on what this account did LAST rotation
                            String lastActivity = data.lastActivity;
                            if (lastActivity == null || lastActivity.isEmpty()) {
                                // First time ever for this account
                                runMossKiller = true;
                                Microbot.log("Account " + Microbot.activeAccountIndex + " first time ever, defaulting to MossKiller");
                            } else {
                                // Switch to opposite of what they did last rotation
                                runMossKiller = "monks".equalsIgnoreCase(lastActivity);
                                Microbot.log("Account " + Microbot.activeAccountIndex + " back in rotation - switching from " + lastActivity + " to " + (runMossKiller ? "mossies" : "monks"));
                            }
                        }

                        // Set the new activity for this rotation
                        if (runMossKiller) {
                            data.lastActivity = "mossies";
                            Microbot.mossKillerOn = true;
                            Microbot.log("Account " + Microbot.activeAccountIndex + " starting MossKiller");
                        } else {
                            data.lastActivity = "monks";
                            Microbot.monkKillerOn = true;
                            Microbot.log("Account " + Microbot.activeAccountIndex + " starting MonkKiller");
                        }
                    }

                    // Important: Don't restart the activity flags if account is just re-logging within their turn
                    if (!data.isOnline) {
                        // Account was offline, now coming online - start their activity
                        if ("mossies".equalsIgnoreCase(data.lastActivity)) {
                            Microbot.mossKillerOn = true;
                            Microbot.log("mossKillerOn = true");
                        } else {
                            Microbot.monkKillerOn = true;
                            Microbot.log("monkKillerOn = true");
                        }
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

                    if (Microbot.isLoggedIn() && Microbot.getClient().getLocalPlayer() != null) {
                        if (data.startDefXp == -1) {
                            int defXp = Microbot.getClient().getSkillExperience(Skill.DEFENCE);
                            data.startDefXp = defXp;
                            Microbot.log("Setting startDefXp = " + defXp + " for acc " + Microbot.activeAccountIndex);
                        }

                        // Only set freshie = true if we're *sure*
                        if (!data.isFreshie) {
                            int defLevel = Microbot.getClient().getRealSkillLevel(Skill.DEFENCE);
                            int defXp = Microbot.getClient().getSkillExperience(Skill.DEFENCE);
                            if (defLevel < 20 && defXp < 8000) { // be conservative
                                data.isFreshie = true;
                                Microbot.log("Marked account " + Microbot.activeAccountIndex + " as freshie (level=" + defLevel + ", xp=" + defXp + ")");
                            } else {
                                Microbot.log("Account " + Microbot.activeAccountIndex + " is NOT freshie (level=" + defLevel + ", xp=" + defXp + ")");
                            }
                        }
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

    // Helper method to determine which account to prefer when playtimes are tied
    private boolean shouldPreferThisAccount(int currentIndex, int bestIndex, int lastOnlineAccount) {
        if (bestIndex == -1) return true; // First account we're considering

        if (lastOnlineAccount == -1) {
            // No last online account, just prefer lower index
            return currentIndex < bestIndex;
        }

        // Calculate distance from last online account (with wraparound)
        int currentDistance = getDistanceAfterAccount(lastOnlineAccount, currentIndex);
        int bestDistance = getDistanceAfterAccount(lastOnlineAccount, bestIndex);

        // Prefer the account that comes "next" after the last online account
        return currentDistance < bestDistance;
    }

    // Helper method to calculate distance from lastOnline account
    private int getDistanceAfterAccount(int lastOnline, int targetIndex) {
        if (targetIndex > lastOnline) {
            return targetIndex - lastOnline; // Simple distance
        } else {
            // Wraparound distance (assuming max 12 accounts: 0-11)
            int maxAccountIndex = 11; // Adjust this to your max account count
            return (maxAccountIndex - lastOnline) + targetIndex + 1;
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
