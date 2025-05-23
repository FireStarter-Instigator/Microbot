package net.runelite.client.plugins.microbot.monkscript;

import net.runelite.api.AnimationID;
import net.runelite.api.GameObject;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.plugins.microbot.Microbot;
import net.runelite.client.plugins.microbot.Script;
import net.runelite.client.plugins.microbot.breakhandler.BreakHandlerScript;
import net.runelite.client.plugins.microbot.util.antiban.Rs2Antiban;
import net.runelite.client.plugins.microbot.util.antiban.Rs2AntibanSettings;
import net.runelite.client.plugins.microbot.util.equipment.Rs2Equipment;
import net.runelite.client.plugins.microbot.util.gameobject.Rs2GameObject;
import net.runelite.client.plugins.microbot.util.inventory.Rs2Inventory;
import net.runelite.client.plugins.microbot.util.player.Rs2Player;
import net.runelite.client.plugins.microbot.util.tile.Rs2Tile;
import net.runelite.client.plugins.microbot.util.walker.Rs2Walker;
import net.runelite.client.plugins.microbot.util.widget.Rs2Widget;

import javax.inject.Inject;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import static net.runelite.api.gameval.ItemID.LOGS;
import static net.runelite.api.gameval.ItemID.OAK_LOGS;
import static net.runelite.client.plugins.microbot.monkscript.enums.WoodcuttingTree.OAK;
import static net.runelite.client.plugins.microbot.monkscript.enums.WoodcuttingTree.TREE;

enum State {
    FIREMAKING,
    RESETTING,
    WOODCUTTING,
}


public class AutoWoodcuttingScript extends Script {

    @Inject
    MonkKillerPlugin plugin;
    public static String version = "1.6.4";
    public volatile boolean cannotLightFire = false;
    State state = State.WOODCUTTING;
    public static final WorldPoint cabbages = new WorldPoint(3052, 3497, 0);
    private static final WorldPoint insidewild = new WorldPoint(3046, 3523, 0);
    private static final WorldPoint outsidewild = new WorldPoint(3048, 3514, 0);
    private boolean firstrun = false;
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

                if (Rs2Widget.enterWilderness()) {
                    sleepUntil(Rs2Player::isAnimating);
                }

                if (BreakHandlerScript.breakIn < 60) {
                    Microbot.log("break in less than 60 seconds in autowc");

                    // Check if player is above y=3522 (likely at the wilderness ditch)
                    if (isAboveWildernessDitch()) {
                        crossWildernessDitch();
                        sleep(2000,4000);
                    }
                    Rs2Walker.walkMiniMap(cabbages, 0);
                    waitForMovementToComplete();
                    firstrun = false;
                    Rs2Antiban.resetAntibanSettings();
                    plugin.flag = false;
                    return;
                    }

                if (Rs2AntibanSettings.actionCooldownActive) return;

                if (!firstrun) {
                    Microbot.log("here at first run in auto wc");
                    Rs2Antiban.antibanSetupTemplates.applyWoodcuttingSetup();
                    Rs2AntibanSettings.dynamicActivity = true;
                    Rs2AntibanSettings.dynamicIntensity = true;
                    Rs2Walker.walkMiniMap(cabbages,0);
                    sleepUntil(Rs2Player::isMoving, 15000);
                    sleepUntil(() -> !Rs2Player.isMoving(), 25000);
                    Rs2Walker.walkMiniMap(outsidewild,0);
                    sleepUntil(Rs2Player::isMoving, 15000);
                    sleep(2000,4000);
                    sleepUntil(() -> !Rs2Player.isMoving(), 25000);
                    sleep(2000,4000);
                    Rs2GameObject.interact(23271);
                    sleep(2000,4000);
                    sleepUntil(() -> !Rs2Player.isMoving(), 25000);
                    sleepUntil(() -> !Rs2Player.isAnimating(), 25000);
                    if (Rs2Widget.enterWilderness()) {
                        sleepUntil(Rs2Player::isAnimating);
                    }
                    sleepUntil(() -> !Rs2Player.isMoving(), 25000);
                    firstrun = true;
                }
                
                if (!Rs2Inventory.hasItem("axe")) {
                    if (!Rs2Equipment.hasEquippedContains("axe")) {
                        Microbot.showMessage("Unable to find axe in inventory/equipped");
                        shutdown();
                        return;
                    }
                }
                if (state != State.RESETTING && (Rs2Player.isMoving() || Rs2Player.isAnimating() || Microbot.pauseAllScripts))
                    return;

                if (Rs2AntibanSettings.actionCooldownActive)
                    return;

                switch (state) {
                    case WOODCUTTING:
                        if (Rs2Inventory.isFull()) {
                            state = State.RESETTING;
                            return;
                        }
                        initialPlayerLocation = insidewild;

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

    private void resetInventory() {

        burnLog();
        //walkBack();

    }

    private void burnLog() {
        WorldPoint fireSpot;
        if ((Rs2Player.isStandingOnGameObject() || cannotLightFire) && !Rs2Player.isAnimating()) {
            fireSpot = fireSpot(1);
            Rs2Walker.walkFastCanvas(fireSpot);
            cannotLightFire = false;
        }
        if (!isFiremake()) {
            Rs2Inventory.waitForInventoryChanges(() -> {
                if (Microbot.getClient().getRealSkillLevel(Skill.WOODCUTTING) < 15 && !Rs2Inventory.contains(LOGS)) {state = State.WOODCUTTING; return;}
                if (Microbot.getClient().getRealSkillLevel(Skill.WOODCUTTING) > 14 && !Rs2Inventory.contains(OAK_LOGS)) {state = State.WOODCUTTING; return;}
                Rs2Inventory.use("tinderbox");
                sleepUntil(Rs2Inventory::isItemSelected);
                if (Microbot.getClient().getRealSkillLevel(Skill.WOODCUTTING) < 15 || Rs2Inventory.contains(LOGS)) Rs2Inventory.interact(LOGS); else
                if (Microbot.getClient().getRealSkillLevel(Skill.WOODCUTTING) > 14 && Rs2Inventory.contains(OAK_LOGS)) Rs2Inventory.interact(OAK_LOGS);
            }, 300, 100);
        }
        sleepUntil(() -> !isFiremake());
        if (!isFiremake()) {sleepUntil(() -> cannotLightFire, 1500);}
        if (!cannotLightFire && isFiremake()) {sleepUntil(() -> Rs2Player.waitForXpDrop(Skill.FIREMAKING, 40000), 40000);}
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

    public boolean isAboveWildernessDitch() {
        return Rs2Player.getLocalPlayer().getWorldLocation().getY() > 3522;
    }

    public void crossWildernessDitch() {
        Rs2GameObject.interact(23271);
        sleepUntil(Rs2Player::isMoving, 15000);
        sleepUntil(() -> !Rs2Player.isMoving(), 25000);
        if (Rs2Widget.enterWilderness()) {
            sleepUntil(Rs2Player::isAnimating);
        }
    }

    public void waitForMovementToComplete1() {
        sleepUntil(() -> !Rs2Player.isMoving(), 25000);
    }

    public void waitForMovementToComplete() {
        sleepUntil(() -> !Rs2Player.isAnimating(), 25000);
    }

    private void attemptEnterWilderness() {
        if (Rs2Widget.enterWilderness()) {
            sleepUntil(Rs2Player::isAnimating);
        }
    }

    private boolean isFiremake() {
        if (cannotLightFire) return false;
        return Rs2Player.isAnimating(1800) && Rs2Player.getLastAnimationID() == AnimationID.FIREMAKING;
    }

    private void walkBack() {
        Rs2Walker.walkMiniMap(insidewild, 0);
        sleep(1500);
        sleepUntil(() -> !Rs2Player.isMoving());
    }

    @Override
    public void shutdown() {
        super.shutdown();
        Rs2Antiban.resetAntibanSettings();
        plugin.flag = false;
        firstrun = false;

    }
}