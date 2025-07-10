package net.runelite.client.plugins.microbot.monkscript;

import net.runelite.api.AnimationID;
import net.runelite.api.GameObject;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldArea;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.plugins.microbot.Microbot;
import net.runelite.client.plugins.microbot.MossKiller.MossKillerPlugin;
import net.runelite.client.plugins.microbot.Script;
import net.runelite.client.plugins.microbot.breakhandler.BreakHandlerScript;
import net.runelite.client.plugins.microbot.shortestpath.ShortestPathPlugin;
import net.runelite.client.plugins.microbot.util.antiban.Rs2Antiban;
import net.runelite.client.plugins.microbot.util.antiban.Rs2AntibanSettings;
import net.runelite.client.plugins.microbot.util.bank.Rs2Bank;
import net.runelite.client.plugins.microbot.util.equipment.Rs2Equipment;
import net.runelite.client.plugins.microbot.util.gameobject.Rs2GameObject;
import net.runelite.client.plugins.microbot.util.inventory.Rs2Inventory;
import net.runelite.client.plugins.microbot.util.inventory.Rs2ItemModel;
import net.runelite.client.plugins.microbot.util.player.Rs2Player;
import net.runelite.client.plugins.microbot.util.tile.Rs2Tile;
import net.runelite.client.plugins.microbot.util.walker.Rs2Walker;

import javax.inject.Inject;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import static net.runelite.api.ItemID.BRONZE_AXE;
import static net.runelite.api.ItemID.MITHRIL_AXE;
import static net.runelite.api.Skill.DEFENCE;
import static net.runelite.api.Skill.WOODCUTTING;
import static net.runelite.api.gameval.ItemID.*;
import static net.runelite.client.plugins.microbot.monkscript.enums.WoodcuttingTree.OAK;
import static net.runelite.client.plugins.microbot.monkscript.enums.WoodcuttingTree.TREE;
import static net.runelite.client.plugins.microbot.util.bank.Rs2Bank.isOpen;

enum State {
    FIREMAKING,
    RESETTING,
    WOODCUTTING,
}


public class AutoWoodcuttingScript extends Script {

    @Inject
    MonkKillerPlugin plugin;
    @Inject
    MonkKillerScript monkKillerScript;
    public static String version = "1.6.4";
    public volatile boolean cannotLightFire = false;
    State state = State.WOODCUTTING;
    private final WorldArea wcArea = new WorldArea(2994, 3518, 46, 32, 0);
    private static final WorldPoint newWcArea = new WorldPoint(3014, 3531,0);
    private boolean firstrun = false;
    private boolean flag3 = false;
    private boolean freshieRound = false;
    public volatile boolean isWalking = false;
    public boolean axeError = false;
    public boolean run() {
        Rs2Antiban.resetAntibanSettings();
        Rs2Antiban.antibanSetupTemplates.applyWoodcuttingSetup();
        Rs2AntibanSettings.dynamicActivity = true;
        Rs2AntibanSettings.dynamicIntensity = true;
        initialPlayerLocation = null;

        mainScheduledFuture = scheduledExecutorService.scheduleWithFixedDelay(() -> {
            try {
                if (!plugin.flag) return;
                if (!Microbot.isLoggedIn()) return;
                if (!super.run()) return;
                if (Microbot.isPluginEnabled(MossKillerPlugin.class)) return;
                if (BreakHandlerScript.breakIn > 12 * 60) {if (plugin.superJammed){Microbot.log("setting plugin.flag to false"); plugin.flag = false;} return;}
                Microbot.AccountSessionData data = Microbot.accountSessionMap.get(Microbot.activeAccountIndex);
                if (Microbot.sealedDefXp == 0 && BreakHandlerScript.breakIn < 5 * 60 && Microbot.isLoggedIn() && Microbot.getClient().getLocalPlayer() != null) {
                Microbot.sealedDefXp = Microbot.getClient().getSkillExperience(DEFENCE);}
                if (data != null && data.isFreshie && data.freshieRoundCount <= 10 && !freshieRound) {
                    BreakHandlerScript.breakIn = 10 * 60;
                    Microbot.log("Freshie detected and it's round is: " + data.freshieRoundCount + " reducing breaktime slightly");
                    Microbot.accountSessionMap.put(Microbot.activeAccountIndex, data);
                    freshieRound = true;
                    return;}
                if (!Rs2Inventory.contains(TINDERBOX) || axeError) {
                    Rs2Bank.walkToBank();
                    Rs2Bank.openBank();
                    Rs2Bank.depositAll();
                    Microbot.log("Bank is open: " + isOpen());
                    Rs2Bank.walkToBank1();
                    sleep(5000);
                    Rs2Bank.walkToBank1();
                    if (ShortestPathPlugin.pathfinder != null) {handleAsynchWalk("Bank");
                        sleepUntil(Rs2Bank::walkToBank1, 160000);}
                    sleep(2000,5000);
                    Rs2Bank.openBank1();
                    Rs2Bank.depositAll();
                    if (Rs2Player.getRealSkillLevel(WOODCUTTING) > 20) {if (Rs2Bank.hasItem(MITHRIL_AXE)) Rs2Bank.withdrawOne(MITHRIL_AXE); else {Rs2Bank.withdrawOne(BRONZE_AXE);}
                    } else {Rs2Bank.withdrawOne(BRONZE_AXE);}
                    Rs2Bank.withdrawOne(TINDERBOX);
                    Rs2Bank.closeBank();
                    if (!Rs2Inventory.contains(TINDERBOX)) {
                        Rs2Bank.walkToBank1();
                        Rs2Bank.openBank1();
                        Rs2Bank.withdrawOne(TINDERBOX);
                        Rs2Bank.closeBank();
                    }
                    axeError = false;
                    Rs2Walker.walkTo(newWcArea); //wc area
                }

                if (BreakHandlerScript.breakIn < 120) {
                    Microbot.log("break in less than 120 seconds in autowc");
                    Rs2Walker.walkTo(monkKillerScript.monkPoint, 0);
                    firstrun = false;
                    Rs2Antiban.resetAntibanSettings();
                    Microbot.log("plugin.flag currently is: " + plugin.flag);
                    plugin.flag = false;
                    Microbot.log("plugin.flag is now set to: " + plugin.flag);
                    freshieRound = false;
                    return;
                    }

                if (Rs2AntibanSettings.actionCooldownActive) return;

                if (!firstrun && BreakHandlerScript.breakIn > 120) {
                    Microbot.log("here at first run in auto wc");
                    Rs2Antiban.antibanSetupTemplates.applyWoodcuttingSetup();
                    Rs2AntibanSettings.dynamicActivity = true;
                    Rs2AntibanSettings.dynamicIntensity = true;
                    Rs2Walker.walkTo(newWcArea); //wc area
                    firstrun = true;
                    return;
                }

                if (!Rs2Inventory.hasItem("axe")) {
                    if (!Rs2Equipment.hasEquippedContains("axe")) {
                        Rs2Bank.walkToBank1();
                        Rs2Bank.openBank1();
                        Rs2Bank.depositAll();
                        sleep(4000,6000);
                        if (Rs2Player.getRealSkillLevel(WOODCUTTING) > 20) {if (Rs2Bank.hasItem(MITHRIL_AXE)) Rs2Bank.withdrawOne(MITHRIL_AXE); else {Rs2Bank.withdrawOne(BRONZE_AXE);}
                        } else {Rs2Bank.withdrawOne(BRONZE_AXE);}
                        Rs2Bank.withdrawOne(TINDERBOX);
                        sleep(2000);
                        Rs2Bank.closeBank();
                        if (Rs2Inventory.hasItem("axe")) {Rs2Walker.walkTo(newWcArea);}
                        return;
                    }
                }

                if (!wcArea.contains(Rs2Player.getWorldLocation()) && BreakHandlerScript.breakIn > 120) {Rs2Walker.walkTo(newWcArea);}

                if (state != State.RESETTING && (Rs2Player.isMoving() || Rs2Player.isAnimating() || Microbot.pauseAllScripts) || BreakHandlerScript.breakIn < 120)
                    return;

                if (Rs2AntibanSettings.actionCooldownActive)
                    return;

                switch (state) {
                    case WOODCUTTING:

                        if (Rs2Inventory.hasItemAmount(LOGS, 14) || Rs2Inventory.hasItemAmount(OAK_LOGS, 14)
                        || (Rs2Inventory.hasItem(LOGS) && Rs2Player.getRealSkillLevel(WOODCUTTING) > 14)
                                || (Rs2Inventory.hasItem(LOGS) && Rs2Inventory.isFull() || Rs2Inventory.hasItem(OAK_LOGS) & Rs2Inventory.isFull())) {
                            state = State.RESETTING;
                            return;
                        }
                        initialPlayerLocation = newWcArea;

                        GameObject tree = Rs2GameObject.findReachableObject(TREE.getName(), true, 12, getInitialPlayerLocation(), false,TREE.getAction());
                        GameObject tree2 = Rs2GameObject.findReachableObject(OAK.getName(), true, 12, getInitialPlayerLocation(), false,OAK.getAction());

                        if (Microbot.getClient().getRealSkillLevel(Skill.WOODCUTTING) < 15 && tree != null) {
                            if (Rs2GameObject.interact(tree, TREE.getAction())) {
                                Rs2Player.waitForAnimation();
                                Rs2Antiban.actionCooldown();
                            }
                        } else if (tree2 != null) {
                            Rs2GameObject.interact(tree2, OAK.getAction()); {
                            Rs2Player.waitForAnimation();
                            Rs2Antiban.actionCooldown();
                        }
                        }

                        break;

                    case RESETTING:
                        resetInventory();
                        break;
                }
            } catch (Exception ex) {
                Microbot.log(ex.getMessage());
            }
        }, 0, 100, TimeUnit.MILLISECONDS);
        return true;
    }

    public void handleAsynchWalk(String walkName) {
        scheduledFuture = scheduledExecutorService.schedule(() -> {
            try {
                Microbot.log("Entered Asynch Walking Thread");
                WorldPoint playerLocation = Rs2Player.getLocalPlayer().getWorldLocation();

                switch (walkName) {
                    case "Bank":
                        Microbot.log("triggered walk to nearest bank");
                        isWalking = true;

                        // Async task to get nearest bank and start walking
                        CompletableFuture
                                .supplyAsync(Rs2Bank::getNearestBank)
                                .thenAccept(nearestBank -> {
                                    if (nearestBank != null) {
                                        Microbot.log("Walking to: " + nearestBank.name());
                                        ShortestPathPlugin.walkToViaPanel(Rs2Bank.getNearestBank().getWorldPoint());
                                    } else {
                                        Microbot.log("No nearby bank found.");
                                    }
                                    isWalking = false;
                                })
                                .exceptionally(ex -> {
                                    Microbot.log("Error finding nearest bank: " + ex.getMessage());
                                    isWalking = false;
                                    return null;
                                });
                        break;

                    case "Start-up":
                        Microbot.log("Starting up scheduled future");
                        break;
                }

                Microbot.log("Exiting Asynch Walking Thread");

            } catch (Exception ex) {
                Microbot.log("Exception in walking thread: " + ex.getMessage());
            }
        }, 600, TimeUnit.MILLISECONDS);
    }

    private void resetInventory() {

        burnLog();
        //walkBack();

    }

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    private void burnLog() {
        WorldPoint fireSpot;

        if (!isFiremake()) {
            boolean hasOakLogs = Rs2Inventory.contains(OAK_LOGS);
            boolean hasNormalLogs = Rs2Inventory.contains(LOGS);

            if (!hasOakLogs && !hasNormalLogs) {
                state = State.WOODCUTTING;
                return;
            }

                if (!plugin.superJammed && !flag3) {

                    if (!Rs2Player.isAnimating()) {
                        // Try primary method
                        Rs2Inventory.use(TINDERBOX);
                        sleepUntil(Rs2Inventory::isItemSelected);

                        // Interact with logs
                        if (hasOakLogs) {
                            Rs2Inventory.interact(OAK_LOGS);
                        } else {
                            Rs2Inventory.interact(LOGS);
                        }
                    }
                } else {
                    if (!flag3) {
                        flag3 = true;
                    }

                    Rs2ItemModel tinderbox = Rs2Inventory.get(TINDERBOX);
                    Rs2ItemModel oaklogs = Rs2Inventory.get(OAK_LOGS);
                    Rs2ItemModel logs = Rs2Inventory.get(LOGS);
                    if (tinderbox != null) {
                        Rs2Inventory.hover(tinderbox);

                        if (hasOakLogs) {
                            Rs2Inventory.hover1(oaklogs);
                        } else {
                            Rs2Inventory.hover1(logs);
                        }
                    }
                }
            // Standard post-lighting logic
            sleepUntil(() -> !isFiremake());

            if (!isFiremake()) {
                sleepUntil(() -> cannotLightFire, 1500);
            }
            // Move if standing on fire or failed previously
            if ((Rs2Player.isStandingOnGameObject() || cannotLightFire) && !Rs2Player.isAnimating()) {
                fireSpot = fireSpot(1);
                Rs2Walker.walkFastCanvas(fireSpot);
                cannotLightFire = false;
            }
            if (!cannotLightFire && isFiremake()) {
                sleepUntil(() -> Rs2Player.waitForXpDrop(Skill.FIREMAKING, 40000), 40000);
            }

        }

    }


    private WorldPoint fireSpot(int distance) {
        List<WorldPoint> worldPoints = Rs2Tile.getWalkableTilesAroundPlayer(distance);
        WorldPoint playerLocation = Rs2Player.getWorldLocation();

        // Create a map to group tiles by their distance from the player
        Map<Integer, WorldPoint> distanceMap = new HashMap<>();

        for (WorldPoint walkablePoint : worldPoints) {
            if (Rs2GameObject.getGameObject(o -> o.getWorldLocation().equals(walkablePoint), distance) == null) {
                int tileDistance = playerLocation.distanceTo(walkablePoint);
                distanceMap.putIfAbsent(tileDistance, walkablePoint);
            }
        }

        // Find the minimum distance that has walkable points
        Optional<Integer> minDistanceOpt = distanceMap.keySet().stream().min(Integer::compare);

        if (minDistanceOpt.isPresent()) {
            return distanceMap.get(minDistanceOpt.get());
        }

        // Recursively increase the distance if no valid point is found
        return fireSpot(distance + 1);
    }

    public void waitForMovementToComplete1() {
        sleepUntil(() -> !Rs2Player.isMoving(), 25000);
    }

    private boolean isFiremake() {
        if (cannotLightFire) return false;
        return Rs2Player.isAnimating(1800) && Rs2Player.getLastAnimationID() == AnimationID.FIREMAKING;
    }

    @Override
    public void shutdown() {
        super.shutdown();
        Rs2Antiban.resetAntibanSettings();
        plugin.flag = false;
        firstrun = false;

    }
}