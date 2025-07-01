package net.runelite.client.plugins.microbot.monkscript;

import net.runelite.api.*;
import net.runelite.api.coords.WorldArea;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.plugins.microbot.Microbot;
import net.runelite.client.plugins.microbot.MossKiller.MossKillerPlugin;
import net.runelite.client.plugins.microbot.Script;
import net.runelite.client.plugins.microbot.breakhandler.BreakHandlerPlugin;
import net.runelite.client.plugins.microbot.breakhandler.BreakHandlerScript;
import net.runelite.client.plugins.microbot.shortestpath.ShortestPathPlugin;
import net.runelite.client.plugins.microbot.util.antiban.Rs2Antiban;
import net.runelite.client.plugins.microbot.util.antiban.Rs2AntibanSettings;
import net.runelite.client.plugins.microbot.util.antiban.enums.ActivityIntensity;
import net.runelite.client.plugins.microbot.util.bank.Rs2Bank;
import net.runelite.client.plugins.microbot.util.camera.Rs2Camera;
import net.runelite.client.plugins.microbot.util.combat.Rs2Combat;
import net.runelite.client.plugins.microbot.util.equipment.Rs2Equipment;
import net.runelite.client.plugins.microbot.util.inventory.Rs2Inventory;
import net.runelite.client.plugins.microbot.util.keyboard.Rs2Keyboard;
import net.runelite.client.plugins.microbot.util.npc.Rs2Npc;
import net.runelite.client.plugins.microbot.util.npc.Rs2NpcModel;
import net.runelite.client.plugins.microbot.util.player.Rs2Player;
import net.runelite.client.plugins.microbot.util.player.Rs2PlayerModel;
import net.runelite.client.plugins.microbot.util.walker.Rs2Walker;

import javax.inject.Inject;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static net.runelite.api.ItemID.*;
import static net.runelite.api.Skill.*;
import static net.runelite.api.gameval.ItemID.APPLE_PIE;
import static net.runelite.api.widgets.WidgetInfo.COMBAT_STYLE_FOUR;
import static net.runelite.client.plugins.microbot.util.bank.Rs2Bank.isOpen;
import static net.runelite.client.plugins.microbot.util.bank.Rs2Bank.openBank1;

public class MonkKillerScript extends Script {

    private final MonkKillerConfig config;
    private final PluginManager pluginManager;
    private final Client client;

    @Inject
    public MonkKillerScript(MonkKillerConfig config, Client client, PluginManager pluginManager) {
        this.config = config;
        this.client = client;
        this.pluginManager = pluginManager;
    }

    @Inject
    MonkKillerPlugin plugin;
    @Inject
    AutoWoodcuttingScript autoWoodcuttingScript;

    private final WorldArea monkArea = new WorldArea(3040, 3475, 23, 36, 0);
    public final WorldPoint monkPoint = new WorldPoint(3051, 3490, 0);
    private boolean flag2 = false; //allows to set antiban
    private boolean flag3 = false; //allows to check once if we're attack style defensive
    private int flagLogCounter = 0;
    private boolean freshieRound = false;

    public boolean run(MonkKillerConfig config) {
        if (mainScheduledFuture != null && !mainScheduledFuture.isCancelled() && !mainScheduledFuture.isDone()) {
            Microbot.log("Scheduled task already running.");
            return false;
        }

        Microbot.enableAutoRunOn = true;
        Rs2Antiban.resetAntibanSettings();
        Rs2AntibanSettings.naturalMouse = true;
        Rs2AntibanSettings.simulateMistakes = true;
        Rs2AntibanSettings.antibanEnabled = true;
        Rs2AntibanSettings.dynamicActivity = true;
        Rs2Antiban.setActivityIntensity(ActivityIntensity.MODERATE);
        mainScheduledFuture = scheduledExecutorService.scheduleWithFixedDelay(() -> {
            try {
                if (plugin.flag) {
                    if (flagLogCounter % 10 == 0) {
                        Microbot.log("plugin.flag is true");
                    }
                    flagLogCounter++;
                    return;
                }
                if (Microbot.isPluginEnabled(MossKillerPlugin.class) || Microbot.mossKillerOn) {/*Microbot.log("Moss killer on");*/ return;}
                if (!Microbot.isLoggedIn()) {
                    Microbot.log("Not logged in, skipping tick.");
                    return;}
                if (!super.run()) {Microbot.log("super.run() returned false, skipping tick. monk");
                return;}
                if (Microbot.getClient() == null || Microbot.getClient().getLocalPlayer() == null) {
                    Microbot.log("Client or local player not ready. Skipping tick.");
                    return;
                }
                if (!Microbot.isPluginEnabled(BreakHandlerPlugin.class)) {Microbot.log("No breakhandler monk"); return;}
                Microbot.AccountSessionData data = Microbot.accountSessionMap.get(Microbot.activeAccountIndex);
                if (data != null && data.isFreshie && data.freshieRoundCount <= 10 && !freshieRound && !Microbot.mossKillerOn) {
                    if (Microbot.monkKillerOn)
                    {BreakHandlerScript.breakIn = 20 * 60;
                    data.freshieRoundCount++;
                    Microbot.log("Freshie detected and it's round is: " + data.freshieRoundCount + " reducing playtime to 20 mins");
                    Microbot.accountSessionMap.put(Microbot.activeAccountIndex, data);
                    freshieRound = true;}
                    return;}

                if (Rs2Inventory.isFull()) {
                    Microbot.status = "doing monk banking logic";
                    doMonkBankingLogic();
                }

                if (BreakHandlerScript.breakIn > 15 * 60 && flag2) {
                    Microbot.status = "setting antiban in monk";
                    Rs2Antiban.resetAntibanSettings();
                    Rs2AntibanSettings.naturalMouse = true;
                Rs2AntibanSettings.simulateMistakes = true;
                Rs2AntibanSettings.antibanEnabled = true;
                Rs2AntibanSettings.dynamicActivity = true;
                Rs2AntibanSettings.usePlayStyle = true;
                Rs2Antiban.setActivityIntensity(ActivityIntensity.MODERATE);
                flag2 = false;
                }

                if (Rs2Player.getRealSkillLevel(DEFENCE) < 40 && !Rs2Inventory.contains(APPLE_PIE)) {
                    Rs2Bank.walkToBank1();
                    Rs2Bank.openBank1();
                    Rs2Bank.withdrawX(APPLE_PIE, 6);
                    Rs2Bank.closeBank();
                }

                if (BreakHandlerScript.breakIn <= 120) {
                    Microbot.log("Break in less than 120 seconds, walking outside of monk's sanctuary");
                    freshieRound = false;
                    if (BreakHandlerScript.breakIn < 1 || !Microbot.isPluginEnabled(BreakHandlerPlugin.class)) {Rs2Player.logout();}
                    walkToMonkArea();
                    sleepUntil(() -> !Rs2Player.isMoving());
                    if (Microbot.getClient().getGameState() != GameState.LOGIN_SCREEN)
                    {Rs2Player.logout();
                        sleepUntil(() -> Microbot.getClient().getGameState() == GameState.LOGIN_SCREEN, 2000);
                        if (Microbot.getClient().getGameState() != GameState.LOGIN_SCREEN)
                        {Rs2Player.logout();}
                    }
                    sleepUntil(() -> Microbot.getClient().getGameState() == GameState.LOGIN_SCREEN, 120000);
                    if (Microbot.getClient().getGameState() != GameState.LOGIN_SCREEN){
                        Rs2Bank.walkToBank();
                        sleepUntil(() -> Microbot.getClient().getGameState() == GameState.LOGIN_SCREEN, 1560000);

                    }}

                if (BreakHandlerScript.breakIn <= 12 * 60 && BreakHandlerScript.breakIn >= 2 * 60) {
                    Microbot.log("Break in less than 12 minutes. Running WC/FM script.");
                    plugin.flag = true;
                    flag2 = true;
                    flag3 = true;
                    return;
                }

                if (isInMonkArea() && !underAttack()) {
                    Microbot.status = "monking";
                    Rs2NpcModel monk = findAvailableMonk();
                    if (monk != null) {
                        Microbot.log("monk is not null, entering attackMonk");
                        if (Boolean.TRUE.equals(getAttackStyle())) {
                            Rs2Equipment.unEquip(EquipmentInventorySlot.WEAPON);
                            if (Rs2Player.getRealSkillLevel(ATTACK) > 14) {
                                Rs2Inventory.equip("2H");
                            }
                        }
                        if (attackMonk(monk)){Microbot.naturalMouse.moveOffScreen();}
                        autoWoodcuttingScript.waitForMovementToComplete1();
                        if (flag3) {Rs2Combat.setAttackStyle(COMBAT_STYLE_FOUR);
                        flag3 = false;}
                    } else {
                        Microbot.log("monk is null, sleeping a bit then if not under attack, logging out");
                        sleep(5000,15000);
                        if (!underAttack()) {hopWorld();}
                    }
                } else if (!isInMonkArea()){
                    walkToMonkArea();
                } else if (underAttack() && !Rs2Player.waitForXpDrop(DEFENCE, 30000)) {
                    Rs2NpcModel attackingMonk = findAttackingMonk();
                    if (attackingMonk != null) {
                        Microbot.log("attacking monk is not null");

                        boolean noHealthBar = !Rs2Npc.hasVisibleHealthBar(attackingMonk);
                        Microbot.log("noHealthBar: " + noHealthBar);

                        if (noHealthBar) {
                            Rs2Npc.interact(attackingMonk, "attack");
                            Microbot.naturalMouse.moveOffScreen();
                        }

                        if (!Rs2Player.waitForXpDrop(DEFENCE, 30000) && noHealthBar) {
                            Rs2Keyboard.enter();
                            Microbot.log("pressed enter as fallback to stimulate auto-retaliate");
                        }
                    } else {
                        Microbot.log("attacking Monk is null");
                    }
                }
                Rs2Player.eatAt(50);
                if (plugin.superJammed) {
                    Microbot.log("Super jammed — walking to nearest bank to recover");
                    Microbot.status = "Unjamming";
                    CompletableFuture
                            .supplyAsync(Rs2Bank::getNearestBank)
                            .thenAccept(nearestBank -> {
                                if (nearestBank != null) {
                                    Microbot.log("Walking to: " + nearestBank.name());
                                    ShortestPathPlugin.walkToViaPanel(nearestBank.getWorldPoint());
                                } else {
                                    Microbot.log("No nearby bank found.");
                                }
                            })
                            .exceptionally(ex -> {
                                Microbot.log("Error finding nearest bank: " + ex.getMessage());
                                return null;
                            });

                    Microbot.log("end of plugin.superjammed, moving via panel method");
                    plugin.superJammed = false;
                }
            } catch (Exception ex) {
                Microbot.log("Fatal error in scheduled task: " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
                System.out.println(ex.getMessage());
            }
        }, 0, 2000, TimeUnit.MILLISECONDS); // Executes every 1000 milliseconds (1 second)
        return true;
    }

    public void doMonkBankingLogic() {

        Microbot.log("Bank is open: " + isOpen());
        Rs2Bank.walkToBank();
        sleep(5000);
        if (!ShortestPathPlugin.isStartPointSet()) {autoWoodcuttingScript.handleAsynchWalk("Bank");
            sleepUntil(Rs2Bank::walkToBank1, 160000);}
        sleep(2000,5000);
        openBank1();
        Rs2Bank.depositAll();
        sleepUntil(Rs2Inventory::isEmpty);
        Rs2Bank.depositEquipment();
        sleepUntil(Rs2Equipment::isNaked);

        if (!Rs2Inventory.isEmpty()) {
            Rs2Bank.depositAll();
            sleepUntil(Rs2Inventory::isEmpty);
        }

        if (!Rs2Equipment.isNaked()) {
            Rs2Bank.depositEquipment();
            sleepUntil(Rs2Equipment::isNaked);
        }


        if (Rs2Player.getRealSkillLevel(DEFENCE) < 40) {Rs2Bank.withdrawX(ItemID.APPLE_PIE, 6);}
        sleep(2000);
        if (Rs2Player.getRealSkillLevel(WOODCUTTING) > 20) {if (Rs2Bank.hasItem(MITHRIL_AXE)) Rs2Bank.withdrawOne(MITHRIL_AXE); else {Rs2Bank.withdrawOne(BRONZE_AXE);}
        } else {Rs2Bank.withdrawOne(BRONZE_AXE);}
        Rs2Bank.withdrawOne(TINDERBOX);
        Rs2Bank.withdrawAndEquip(MONKS_ROBE);
        Rs2Bank.withdrawAndEquip(MONKS_ROBE_TOP);

        if (!Rs2Inventory.contains(TINDERBOX)) {
            Rs2Bank.withdrawOne(TINDERBOX);
        }

        if (Rs2Player.getRealSkillLevel(ATTACK) > 14) {
            if (Rs2Bank.hasItem(BRONZE_2H_SWORD)){
                Rs2Bank.withdrawAndEquip(BRONZE_2H_SWORD);}
            if (Rs2Bank.hasItem(IRON_2H_SWORD)){
                Rs2Bank.withdrawAndEquip(IRON_2H_SWORD);}
        }

        if (!Rs2Bank.closeBank()) {
            Microbot.log("bank wasn't open to be closed");
        }
    }


    public WorldPoint getRandomNearby(WorldPoint center, int radius) {
        int dx = ThreadLocalRandom.current().nextInt(-radius, radius + 1);
        int dy = ThreadLocalRandom.current().nextInt(-radius, radius + 1);
        return new WorldPoint(center.getX() + dx, center.getY() + dy, center.getPlane());
    }

    private boolean isInMonkArea() {
        Rs2PlayerModel localPlayer = Rs2Player.getLocalPlayer();
        if (localPlayer == null) {
            Microbot.log("Local player is null in isInMonkArea");
            return false;
        }
        return monkArea.contains(localPlayer.getWorldLocation());
    }

    private Boolean getAttackStyle() {
        // Check current attack style
        int attackStyle = Microbot.getClient().getVarpValue(VarPlayer.ATTACK_STYLE);

        if (attackStyle == 4) {
            return true; // Return true if attackStyle is exactly 4
        } else if (attackStyle < 4) {
            return false; // Return false if attackStyle is less than 4
        }

        return null; // Optional: Return null for unexpected cases
    }

    private void walkToMonkArea() {
            Rs2Walker.walkTo(monkPoint);
    }

    private Rs2NpcModel findAttackingMonk() {
        List<Rs2NpcModel> monks = Rs2Npc.getNpcsForPlayer("Monk", false);
        return monks.isEmpty() ? null : monks.get(0);
    }


    private Rs2NpcModel findAvailableMonk() {
        List<Rs2NpcModel> monks;
        Rs2PlayerModel localPlayer = Rs2Player.getLocalPlayer();

        if (localPlayer == null) {
            Microbot.log("Local player is null in findAvailableMonk.");
            return null;
        }

        try {
            Stream<Rs2NpcModel> npcStream = Rs2Npc.getNpcs("Monk");

            if (npcStream == null) {
                Microbot.log("NPC stream is null, skipping this check.");
                return null;
            }

            monks = npcStream.collect(Collectors.toList());
        } catch (Exception e) {
            Microbot.log("Error while getting monks: " + e.getClass().getSimpleName() + ": " + e.getMessage());
            return null;
        }

        for (Rs2NpcModel monk : monks) {
            if (!monk.isDead()
                    && (monk.getInteracting() == null || monk.getInteracting() == localPlayer)
                    && monk.getAnimation() == -1) {
                return monk;
            }
        }

        return null; // No monk found
    }


    private boolean attackMonk(Rs2NpcModel monk) {
        Player localPlayer = getLocalPlayer();

        if (monk == null) {
            Microbot.log("No monk found.");
            return false;
        }

        if (underAttack() || (monk.getInteracting() != null && monk.getInteracting() != localPlayer)) {
            Microbot.log("Monk is already in combat or we're under attack.");
            return false;
        }

        WorldPoint monkLocation = monk.getWorldLocation();
        WorldPoint playerLocation = localPlayer.getWorldLocation();
        int distance = monkLocation.distanceTo(playerLocation);

        // ✅ Only turn camera if monk is not visible
        if (!Rs2Camera.isTileOnScreen(monk.getLocalLocation())) {
            Rs2Camera.turnTo(monk);
        }

        if (distance > 3) {
            Microbot.log("Monk is far, walking using minimap...");
            Rs2Walker.walkMiniMap(monkLocation, 0);
            autoWoodcuttingScript.waitForMovementToComplete1();
            if (Rs2Npc.attack(monk)) {
                Microbot.log("Attacking monk...");
                autoWoodcuttingScript.waitForMovementToComplete1();
                return true;
            }
        }
        // Optional: wait until close before attacking
        sleepUntil(() -> localPlayer.getWorldLocation().distanceTo(monk.getWorldLocation()) <= 3, 3000);

        if (Rs2Npc.attack(monk)) {
            Microbot.log("Attacking monk...");
            autoWoodcuttingScript.waitForMovementToComplete1();
            return true;
        }

        Microbot.log("Failed to attack monk.");
        return false;
    }



    private boolean underAttack() {
        // Check if the player is interacting with any NPC
        return Rs2Player.isInCombat();
    }

    private void hopWorld() {
        Rs2Player.logout();
    }

    public Player getLocalPlayer() {
        Player localPlayer = Microbot.getClient().getLocalPlayer();
        if (localPlayer == null) {
            throw new IllegalStateException("Local player is not available.");
        }
        return localPlayer;
    }

    @Override
    public void shutdown() {
        autoWoodcuttingScript.isWalking = false;
        super.shutdown();
    }

}
