package net.runelite.client.plugins.microbot.MossKiller;

import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldArea;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.plugins.microbot.Microbot;
import net.runelite.client.plugins.microbot.Script;
import net.runelite.client.plugins.microbot.breakhandler.BreakHandlerPlugin;
import net.runelite.client.plugins.microbot.breakhandler.BreakHandlerScript;
import net.runelite.client.plugins.microbot.shortestpath.ShortestPathPlugin;
import net.runelite.client.plugins.microbot.storm.plugins.PlayerMonitor.PlayerMonitorPlugin;
import net.runelite.client.plugins.microbot.util.antiban.Rs2Antiban;
import net.runelite.client.plugins.microbot.util.antiban.Rs2AntibanSettings;
import net.runelite.client.plugins.microbot.util.antiban.enums.ActivityIntensity;
import net.runelite.client.plugins.microbot.util.bank.Rs2Bank;
import net.runelite.client.plugins.microbot.util.bank.enums.BankLocation;
import net.runelite.client.plugins.microbot.util.camera.Rs2Camera;
import net.runelite.client.plugins.microbot.util.combat.Rs2Combat;
import net.runelite.client.plugins.microbot.util.equipment.Rs2Equipment;
import net.runelite.client.plugins.microbot.util.grounditem.Rs2GroundItem;
import net.runelite.client.plugins.microbot.util.inventory.Rs2Inventory;
import net.runelite.client.plugins.microbot.util.inventory.Rs2ItemModel;
import net.runelite.client.plugins.microbot.util.magic.Rs2CombatSpells;
import net.runelite.client.plugins.microbot.util.magic.Rs2Magic;
import net.runelite.client.plugins.microbot.util.math.Rs2Random;
import net.runelite.client.plugins.microbot.util.models.RS2Item;
import net.runelite.client.plugins.microbot.util.npc.Rs2Npc;
import net.runelite.client.plugins.microbot.util.npc.Rs2NpcModel;
import net.runelite.client.plugins.microbot.util.player.Rs2Player;
import net.runelite.client.plugins.microbot.util.security.Login;
import net.runelite.client.plugins.microbot.util.widget.Rs2Widget;

import javax.inject.Inject;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static net.runelite.api.EquipmentInventorySlot.AMMO;
import static net.runelite.api.EquipmentInventorySlot.WEAPON;
import static net.runelite.api.ItemID.*;
import static net.runelite.api.NpcID.MOSS_GIANT_2093;
import static net.runelite.api.Skill.*;
import static net.runelite.client.plugins.microbot.MossKiller.Enums.AttackStyle.MAGIC;
import static net.runelite.client.plugins.microbot.MossKiller.Enums.AttackStyle.RANGE;
import static net.runelite.client.plugins.microbot.util.bank.Rs2Bank.isOpen;
import static net.runelite.client.plugins.microbot.util.bank.Rs2Bank.openBank1;
import static net.runelite.client.plugins.microbot.util.npc.Rs2Npc.getNpcs;
import static net.runelite.client.plugins.microbot.util.player.Rs2Player.getHealthPercentage;
import static net.runelite.client.plugins.microbot.util.walker.Rs2Walker.walkFastCanvas;
import static net.runelite.client.plugins.microbot.util.walker.Rs2Walker.walkTo;
import static net.runelite.client.plugins.skillcalculator.skills.MagicAction.HIGH_LEVEL_ALCHEMY;

public class WildySaferScript extends Script {

    @Inject
    MossKillerPlugin mossKillerPlugin;

    @Inject
    WildyKillerScript wildyKillerScript;

    @Inject
    MossKillerScript mossKillerScript;

    @Inject
    Client client;

    @Inject
    private MossKillerConfig mossKillerConfig;

    private static MossKillerConfig config;


    @Inject
    public WildySaferScript(MossKillerConfig config) {
        WildySaferScript.config = config;
    }

    private static int[] LOOT_LIST = new int[]{MOSSY_KEY, LAW_RUNE, AIR_RUNE, COSMIC_RUNE, CHAOS_RUNE, DEATH_RUNE, NATURE_RUNE, UNCUT_RUBY, UNCUT_DIAMOND, MITHRIL_ARROW, STEEL_BAR};
    private static int[] ALCHABLES = new int[]{STEEL_KITESHIELD, MITHRIL_SWORD, BLACK_SQ_SHIELD};
    public final WorldPoint monkPoint = new WorldPoint(3051, 3490, 0);
    private static final WorldArea SAFE_ZONE_AREA = new WorldArea(3130, 3822, 30, 20, 0);
    public static final WorldPoint SAFESPOT = new WorldPoint(3137, 3833, 0);
    public static final WorldPoint SAFESPOT1 = new WorldPoint(3137, 3831, 0);
    private static boolean missingConsumablesOnce = false;
    private static boolean missingEquipmentOnce = false;
    private volatile boolean isWalking = false;

    public boolean fired = false;
    public boolean move = false;
    public boolean safeSpot1Attack = false;
    public boolean iveMoved = false;
    private boolean freshieRound = false;
    public int playerCounter = 0;

    public static boolean test = false;
    public boolean run(MossKillerConfig config) {
        if (mainScheduledFuture != null && !mainScheduledFuture.isCancelled() && !mainScheduledFuture.isDone()) {
            Microbot.log("Scheduled task already running.");
            return false;
        }
        Microbot.enableAutoRunOn = false;
        Rs2AntibanSettings.naturalMouse = true;
        Rs2AntibanSettings.simulateMistakes = true;
        Rs2Antiban.setActivityIntensity(ActivityIntensity.MODERATE);
        mainScheduledFuture = scheduledExecutorService.scheduleWithFixedDelay(() -> {
            try {
                if (!Microbot.isLoggedIn()) {
                    Microbot.log("Not logged in, skipping tick.");
                    return;}
                if (!super.run()) {Microbot.log("super.run() returned false, skipping tick. moss");
                    return;}
                if (Microbot.getClient() == null || Microbot.getClient().getLocalPlayer() == null) {
                    Microbot.log("Client or local player not ready. Skipping tick.");
                    return;
                }
                if (!Microbot.isPluginEnabled(BreakHandlerPlugin.class)) {Microbot.log("No breakhandler moss"); return;}
                if (Microbot.sealedDefXp == 0 && BreakHandlerScript.breakIn < 5 * 60 && Microbot.isLoggedIn() && Microbot.getClient().getLocalPlayer() != null) {
                    Microbot.sealedDefXp = Microbot.getClient().getSkillExperience(DEFENCE);}
                Microbot.AccountSessionData data = Microbot.accountSessionMap.get(Microbot.activeAccountIndex);
                if (data != null && data.isFreshie && data.freshieRoundCount <= 10 && !freshieRound) {
                    BreakHandlerScript.breakIn = 20 * 60;
                    Microbot.log("Freshie detected and it's round is: " + data.freshieRoundCount + " reducing breaktime to 20 mins");
                    data.freshieRoundCount++;
                    Microbot.accountSessionMap.put(Microbot.activeAccountIndex, data);
                    freshieRound = true;
                    return;}

                long startTime = System.currentTimeMillis();

                if (mossKillerPlugin.preparingForShutdown) {
                    MossKillerScript.prepareSoftStop();}

                if (Rs2Inventory.contains(MOSSY_KEY)) {
                    doBankingLogic();
                }

                if (mossKillerPlugin.isSuperJammed()) {
                    /// updates autologin script to accomodate stew script
                    //AutoLoginScript.stopMonkKillerPlugin();
                    Microbot.monkKillerOn = true;
                }

                if (BreakHandlerScript.breakIn <= 420) {
                    Microbot.status = "preparing for monks";
                    sleepUntil(() -> !Rs2Player.isMoving());
                    doMonkBankingLogic();
                    walkTo(monkPoint);
                    if(Rs2Inventory.contains(BIG_BONES)) {doMonkBankingLogic();}
                    walkTo(monkPoint);
                    BreakHandlerScript.breakIn = 15;
                    sleepUntil(() -> Microbot.getClient().getGameState() == GameState.LOGIN_SCREEN, 420000);
                    freshieRound = false;
                    stopMossKillerPlugin();
                    return;
                }

                if (mossKillerPlugin.shouldHopWorld()) {
                    Microbot.log("Player is dead! Hopping worlds...");
                    sleepUntil(() -> !Rs2Player.isInCombat());
                    sleep(4900);
                    Rs2Player.logout();
                    sleep(2900);
                    mossKillerPlugin.resetWorldHopFlag(); // Reset after hopping
                }

                //if you're at moss giants and your inventory is not prepared, prepare inventory
                if (isInMossGiantArea() && !isInventoryPreparedMage()) {
                    if (config.attackStyle() == MAGIC) {doBankingLogic();}
                    if (config.attackStyle() == RANGE) {if (!isInventoryPreparedArcher()) {doBankingLogic();}}
                    if (config.attackStyle() == RANGE) {if (!equipmentIsPrepared()) {doBankingLogic();}}
                }

                //if you're not at moss giants and your inventory is not prepared, prepare inventory
                if (!isInMossGiantArea() && !isInventoryPreparedMage()) {
                    if (config.attackStyle() == MAGIC) {doBankingLogic();}
                    if (config.attackStyle() == RANGE) {if (!isInventoryPreparedArcher()) {doBankingLogic();}}
                }
                // If you're not at moss giants but have prepared inventory, go to moss giants
                if (!isInMossGiantArea() && equipmentIsPrepared()) {
                    System.out.println("not in moss giant area but we are prepared");
                    if (config.attackStyle() == MAGIC && isEquippedWithRequiredItems() && isInventoryPreparedMage()) {walkTo(SAFESPOT);} else if (config.attackStyle() == MAGIC){doBankingLogic();}
                    if (config.attackStyle() == RANGE && isEquippedWithRequiredItemsRange() && isInventoryPreparedArcher()) {walkTo(SAFESPOT);}
                    // if you're not at moss giants but don't have prepared inventory, prepare inventory
                }

                if (!isInMossGiantArea() && isInventoryPreparedMage() && !equipmentIsPrepared()) {
                    doBankingLogic();
                    return;
                }

                if (!isInMossGiantArea() && isInventoryPreparedArcher() && !equipmentIsPrepared()) {
                    doBankingLogic();
                    return;
                }

                if (!isInMossGiantArea() && !isInventoryPreparedArcher() && !equipmentIsPrepared()) {
                    doBankingLogic();
                    return;
                }

                // If at safe area of moss giants and there is items to loot, loot them
                if (isInMossGiantArea() && itemsToLoot() && !isAnyMossGiantInteractingWithMe()) {
                    lootItems();
                    if (config.attackStyle() == RANGE && Rs2Inventory.contains(MITHRIL_ARROW)) {
                        System.out.println("getting here?");
                        Rs2Inventory.interact(MITHRIL_ARROW, "wield");
                    }
                }
                // If not at the safe spot but in the safe zone area, go to the safe spot
                if (!isAtSafeSpot() && !iveMoved && isInMossGiantArea()) {
                    System.out.println("not at safe spot but in moss giant area");
                    walkFastCanvas(SAFESPOT);
                    sleep(1200,2000);
                    return;
                }

                //if using magic make sure autocast is on
                if (config.attackStyle() == MAGIC && Rs2Equipment.isWearing(STAFF_OF_FIRE)
                        && !mossKillerPlugin.getAttackStyle()) {
                    if (!config.forceDefensive()){
                        Rs2Combat.setAutoCastSpell(Rs2CombatSpells.FIRE_STRIKE, false);}
                    else Rs2Combat.setAutoCastSpell(Rs2CombatSpells.FIRE_STRIKE, true);
                }

                //if using magic make sure staff is equipped
                if (config.attackStyle() == MAGIC && !Rs2Equipment.isWearing(STAFF_OF_FIRE) && Rs2Inventory.contains(STAFF_OF_FIRE)) {
                    Rs2Inventory.equip(STAFF_OF_FIRE);
                }
                //if using magic make sure staff you have a staff in your possesion
                if (config.attackStyle() == MAGIC && !Rs2Equipment.isWearing(STAFF_OF_FIRE) && !Rs2Inventory.contains(STAFF_OF_FIRE)) {
                    doBankingLogic();
                }

                Rs2Player.eatAt(70);

                if (Rs2Inventory.contains(NATURE_RUNE) &&
                        !Rs2Inventory.contains(STAFF_OF_FIRE) &&
                        Rs2Inventory.contains(ALCHABLES) &&
                        config.alchLoot()) {

                    if (config.attackStyle() == RANGE && !Rs2Inventory.contains(FIRE_RUNE, 5)) return;

                    if (Rs2Player.getRealSkillLevel(Skill.MAGIC) > 54 && Rs2Magic.canCast(HIGH_LEVEL_ALCHEMY)) {

                        if (Rs2Inventory.contains(STEEL_KITESHIELD)) {
                            Rs2Magic.alch("Steel kiteshield");
                        } else if (Rs2Inventory.contains(BLACK_SQ_SHIELD)) {
                            Rs2Magic.alch("Black sq shield");
                        } else if (Rs2Inventory.contains(MITHRIL_SWORD)) {
                            Rs2Magic.alch("Mithril sword");
                        }

                        Rs2Player.waitForXpDrop(Skill.MAGIC, 10000, false);
                    }
                }

                // if at the safe spot attack the moss giant and run to the safespot
                if (isAtSafeSpot() && !Rs2Player.isInteracting() && desired2093Exists()) {
                    attackMossGiant();
                }

                if (isAtSafeSpot() && move) {
                    walkFastCanvas(SAFESPOT1);
                    sleepUntil(() -> !Rs2Player.isMoving());
                    if (getHealthPercentage() < 81) {
                        sleep(900,1400);
                    Rs2Player.eatAt(80);
                    Rs2Player.eatAt(80);}
                    Rs2Npc.interact(MOSS_GIANT_2093,"Attack");
                    sleepUntil(() -> Rs2Player.getInteracting() != null);
                    if (Rs2Player.getInteracting() == null) {
                        Microbot.log("We are not interacting with anything, trying to attack again");
                        Rs2Npc.interact(MOSS_GIANT_2093,"Attack");
                    }
                    move = false;
                    iveMoved = true;
                }

                if (adjacentToSafeSpot1()) {
                    walkFastCanvas(SAFESPOT);
                }


                if (!Rs2Player.isInteracting() && iveMoved && isAtSafeSpot1() && !isAnyMossGiantInteractingWithMe()) {
                    System.out.println("ive moved is false");
                    iveMoved = false;
                }

                if (Rs2Player.isInteracting() && isAtSafeSpot1() && isAnyMossGiantInteractingWithMe() && safeSpot1Attack) {
                    walkFastCanvas(SAFESPOT);
                    iveMoved = false;
                }

                if (config.buryBones() && !Rs2Player.isInteracting()) {
                    List<Rs2ItemModel> bones = Rs2Inventory.getBones();

                    for (Rs2ItemModel bone : bones) {
                        Microbot.status = "Burying " + bone.getName();

                        if (Rs2Inventory.hover1(bone)) {
                            Rs2Player.waitForAnimation(); // wait for bury to start
                            sleep(200, 250); // simulate reaction time
                            sleep(400, 600); // short delay before next
                        } else {
                            Microbot.log("Failed to hover over: " + bone.getName());
                        }
                    }
                }

                // Check if any players are near and hop if there are
                if (SAFE_ZONE_AREA.contains(Rs2Player.getWorldLocation())) {playersCheck();}

                if (mossKillerPlugin.isSuperJammed())
                {if (Rs2Player.getInteracting() == null) {
                    Microbot.log("We are not interacting with anything, trying to attack again");
                    Rs2Npc.interact(MOSS_GIANT_2093,"Attack");
                    sleep(2600);}
                    Microbot.log("we are still possibly super jammed, gonna go and bank or just end loop");
                    if (mossKillerPlugin.isSuperJammed()) doBankingLogic();}

                long endTime = System.currentTimeMillis();
                long totalTime = endTime - startTime;
                Microbot.log("Total time for loop " + totalTime);

            } catch (Exception ex) {
                System.out.println(ex.getMessage());
            }
        }, 0, 1000, TimeUnit.MILLISECONDS);
        return true;
    }

    public static boolean stopPlayerMonitorPluginBlocking() {
        PlayerMonitorPlugin playerMonitorPlugin = (PlayerMonitorPlugin) Microbot.getPluginManager().getPlugins().stream()
                .filter(plugin -> plugin.getClass().getName().equals(PlayerMonitorPlugin.class.getName()))
                .findFirst()
                .orElse(null);

        if (playerMonitorPlugin == null) {
            Microbot.log("player monitor plugin not found. Cannot stop.");
            return false;
        }

        CountDownLatch latch = new CountDownLatch(1);
        Microbot.getClientThread().invokeLater(() -> {
            try {
                Microbot.getPluginManager().setPluginEnabled(playerMonitorPlugin, false);
                Microbot.stopPlugin(playerMonitorPlugin);
            } catch (Exception e) {
                Microbot.log("Error stopping plugin playermonitor", e);
            } finally {
                latch.countDown();
            }
        });

        try {
            latch.await(); // Wait until the plugin is stopped
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }

        return true;
    }


    public static boolean startPlayerMonitorPluginBlocking() {
        PlayerMonitorPlugin playerMonitorPlugin = (PlayerMonitorPlugin) Microbot.getPluginManager().getPlugins().stream()
                .filter(plugin -> plugin.getClass().getName().equals(PlayerMonitorPlugin.class.getName()))
                .findFirst()
                .orElse(null);

        if (playerMonitorPlugin == null) {
            Microbot.log("player monitor plugin not found. Cannot start.");
            return false;
        }

        CountDownLatch latch = new CountDownLatch(1);
        Microbot.getClientThread().invokeLater(() -> {
            try {
                Microbot.getPluginManager().setPluginEnabled(playerMonitorPlugin, true);
                Microbot.startPlugin(playerMonitorPlugin);
            } catch (Exception e) {
                Microbot.log("Error starting plugin playermonitor", e);
            } finally {
                latch.countDown();
            }
        });

        try {
            latch.await(); // Wait until the plugin is started
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }

        return true;
    }

    /**
     * Stops the MossKiller Plugin if it's currently active.
     *
     * @return true if the plugin was successfully stopped, false if it was not found or not active.
     */
    public static boolean stopMossKillerPlugin() {
        // Attempt to retrieve the autologin from the active plugin list
        MossKillerPlugin mossKillerPlugin = (MossKillerPlugin) Microbot.getPluginManager().getPlugins().stream()
                .filter(plugin -> plugin.getClass().getName().equals(MossKillerPlugin.class.getName()))
                .findFirst()
                .orElse(null);

        Microbot.getClientThread().invokeLater(() -> {
            try {
                assert mossKillerPlugin != null;
                Microbot.getPluginManager().setPluginEnabled(mossKillerPlugin, false);
                Microbot.stopPlugin(mossKillerPlugin);
            } catch (Exception e) {
                Microbot.log("Error stopping plugin moss killer", e);
            }
        });
        return true;
    }

    private boolean equipmentIsPrepared() {
        if (config.attackStyle() == MAGIC && Rs2Equipment.isEquipped(STAFF_OF_FIRE, WEAPON)) {
            return true;
        }

        return config.attackStyle() == RANGE && Rs2Equipment.isEquipped(MAPLE_SHORTBOW, WEAPON) && Rs2Equipment.isEquipped(MITHRIL_ARROW, AMMO);
    }

    /// /// reserved for anti-pk logic /// ///

    //int interactingTicks = 0;

    /*public void dealWithPker() {
        if (Rs2Npc.getNpcsForPlayer() == null
                && Rs2Player.getPlayersInCombatLevelRange() != null) {
            Player localPlayer = Rs2Player.getLocalPlayer();
            for (Rs2PlayerModel p : Rs2Player.getPlayersInCombatLevelRange()) {
                if (p != null && p != localPlayer && p.getInteracting() == localPlayer) {
                    interactingTicks++;
                    break;
                }
            }

            if (interactingTicks > 3) {
                fired = true;
            }
        } else {
            interactingTicks = 0; // reset if not in combat
        }
    }*/


    private boolean isInMossGiantArea() {
        return SAFE_ZONE_AREA.contains(Rs2Player.getWorldLocation());
    }

    private boolean attackMossGiant() {
        Rs2NpcModel mossGiant = Rs2Npc.getNpc(MOSS_GIANT_2093);

        if (mossGiant != null && Rs2Player.getWorldLocation() != null) {
            double distance = mossGiant.getWorldLocation().distanceTo(Rs2Player.getWorldLocation());
            System.out.println("Distance to moss giant: " + distance);
        }

        if (!mossGiant.isDead() && isInMossGiantArea() && !Rs2Player.isAnimating()) {
            Rs2Camera.turnTo(mossGiant);
            Rs2Npc.interact(mossGiant, "attack");
            sleep(100,300);
            sleepUntil(Rs2Player::isAnimating);

            if (Rs2Player.isInteracting()) {
                if (!isAtSafeSpot() && !iveMoved && !move && !safeSpot1Attack)
                    sleep(600,900);
                if (!isAtSafeSpot()) walkFastCanvas(SAFESPOT);
                sleepUntil(this::isAtSafeSpot);
                sleepUntil(() -> !Rs2Npc.isMoving(mossGiant));
                if (!mossGiant.isDead() && !Rs2Player.isInteracting()) {
                    Rs2Npc.attack(MOSS_GIANT_2093);
                }
            }

            return true;
        }

        return false;
    }

    private void playersCheck() {
        if(!mossKillerScript.getNearbyPlayers(14).isEmpty()){
            if (Rs2Player.getPlayersInCombatLevelRange() != null) {
                Rs2Player.logout();
            }

            if(playerCounter > 15) {
                sleep(10000, 15000);
                int world = Login.getRandomWorld(false, null);
                if(world == 301){
                    return;
                }
                boolean isHopped = Microbot.hopToWorld(world);
                sleepUntil(() -> isHopped, 5000);
                if (!isHopped) return;
                playerCounter = 0;
                int randomThreshold = (int) Rs2Random.truncatedGauss(0, 5, 1.5); // Adjust mean and deviation as needed
                if (randomThreshold > 3) {
                    Rs2Inventory.open();
                }
                return;
            }
            playerCounter++;
        } else {
            playerCounter = 0;
        }
    }

    public boolean isAnyMossGiantInteractingWithMe() {
        Stream<Rs2NpcModel> mossGiantStream = Rs2Npc.getNpcs("Moss giant");

        if (mossGiantStream == null) {
            System.out.println("No Moss Giants found (Stream is null).");
            return false;
        }

        var player = Rs2Player.getLocalPlayer();
        if (player == null) {
            System.out.println("Local player not found!");
            return false;
        }

        String playerName = player.getName();
        System.out.println("Local Player Name: " + playerName);

        List<Rs2NpcModel> mossGiants = mossGiantStream.collect(Collectors.toList());

        for (Rs2NpcModel mossGiant : mossGiants) {
            if (mossGiant != null) {
                var interacting = mossGiant.getInteracting();
                String interactingName = interacting != null ? interacting.getName() : "None";

                System.out.println("Moss Giant interacting with: " + interactingName);

                if (interacting != null && interactingName.equals(playerName)) {
                    System.out.println("A Moss Giant is interacting with YOU!");
                    return true;
                }
            }
        }

        System.out.println("No Moss Giant is interacting with you.");
        return false;
    }

    private boolean itemsToLoot() {
        RS2Item[] items = Rs2GroundItem.getAllFromWorldPoint(5, SAFESPOT);
        System.out.println("is there anything to loot?");
        if (items.length == 0) return false;
        System.out.println("getting past return false");

        for (int lootItem : LOOT_LIST) {
            for (RS2Item item : items) {
                if (item.getItem().getId() == lootItem) {
                    return true; // Lootable item found
                }
            }
        }

        if (config.buryBones()) {
            for (RS2Item item : items) {
                if (item.getItem().getId() == BIG_BONES) {
                    return true;
                }
            }
        }

        if (config.alchLoot()) {
            for (int lootItem : ALCHABLES) {
                for (RS2Item item : items) {
                    if (item.getItem().getId() == lootItem) {
                        return true; // Lootable item found
                    }
                }
            }

        }

        return false; // No lootable items found
    }

    public boolean isAtSafeSpot() {
        WorldPoint playerPos = Rs2Player.getWorldLocation();
        return playerPos.equals(SAFESPOT);
    }

    public boolean isAtSafeSpot1() {
        WorldPoint playerPos = Rs2Player.getWorldLocation();
        return playerPos.equals(SAFESPOT1);
    }

    public boolean adjacentToSafeSpot1() {
        WorldPoint playerPos = Rs2Player.getWorldLocation();
        WorldPoint westOfSafeSpot = new WorldPoint(
                SAFESPOT1.getX() - 1,
                SAFESPOT1.getY(),
                SAFESPOT1.getPlane()
        );
        return playerPos.equals(westOfSafeSpot);
    }

    private void lootItems() {
        Microbot.status = "looting";
        if (Rs2Player.getInteracting() == null && !Rs2Player.isInCombat()) {
            System.out.println("entering loot items");
            RS2Item[] items = Rs2GroundItem.getAllFromWorldPoint(5, SAFESPOT);

            if (items == null || items.length == 0) {
                System.out.println("No items found to loot");
                return;
            }

            // Loot items from the predefined list
            for (RS2Item item : items) {
                if (Rs2Inventory.isFull()) {
                    System.out.println("Inventory full, stopping looting");
                    break;
                }

                int itemId = item.getItem().getId();
                boolean itemLooted = false;

                // Check regular loot items
                for (int lootItem : LOOT_LIST) {
                    if (itemId == lootItem) {
                        System.out.println("Looting regular item: " + itemId);
                        Rs2GroundItem.loot(lootItem);
                        sleep(1000, 3000); // Simulate human-like delay
                        itemLooted = true;
                        break;
                    }
                }

                // If we already looted this item, continue to next item
                if (itemLooted) continue;

                if (Rs2GroundItem.loot("Coins", 119, 7)) {
                    Rs2Inventory.waitForInventoryChanges(3500);
                }

                // Handle alchables if enabled
                if (config.alchLoot() && !Rs2Inventory.isFull()) {
                    System.out.println("Checking for alchables, config.alchLoot() = " + config.alchLoot());
                    for (int lootItem : ALCHABLES) {
                        if (itemId == lootItem) {
                            System.out.println("Looting alchable: " + itemId);
                            Rs2GroundItem.loot(lootItem);
                            sleep(1000, 3000);
                            itemLooted = true;
                            break;
                        }
                    }
                }

                // If we already looted this item, continue to next item
                if (itemLooted) continue;

                // Handle bones separately if enabled
                if (config.buryBones() && !Rs2Inventory.isFull()) {
                    if (itemId == BIG_BONES) {
                        System.out.println("Looting bones: " + itemId);
                        Rs2GroundItem.loot(BIG_BONES);
                        sleep(1000, 3000);
                    }
                }
            }
        }
        sleep(400,900);
    }

    private boolean desired2093Exists() {
        Stream<Rs2NpcModel> mossGiantsStream = getNpcs(MOSS_GIANT_2093);
        List<Rs2NpcModel> mossGiants = mossGiantsStream.collect(Collectors.toList());

        for (Rs2NpcModel mossGiant : mossGiants) {
            if (SAFE_ZONE_AREA.contains(mossGiant.getWorldLocation())) {
                return true;
            }
        }

        return false;
    }


    public void doMonkBankingLogic() {

        Microbot.log("Bank is open: " + isOpen());
        Rs2Bank.walkToBank();
        sleep(5000);
        if (!ShortestPathPlugin.isStartPointSet()) {handleAsynchWalk("Bank");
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


        if (Rs2Player.getRealSkillLevel(DEFENCE) < 40) {Rs2Bank.withdrawX(APPLE_PIE, 6);}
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

    private void doBankingLogic() {
        int amuletId = config.rangedAmulet().getItemId();
        int torsoId = config.rangedTorso().getItemId();
        int chapsId = config.rangedChaps().getItemId();
        int capeId = config.cape().getItemId();

        Microbot.status = "banking";

        if (config.attackStyle() == RANGE) {
            if (Rs2Bank.isOpen()) {
                Rs2Bank.depositAll();
            }

            if (!Rs2Bank.isOpen()) {
                Rs2Bank.walkToBank();
                Rs2Bank.walkToBankAndUseBank();
                if (!Rs2Bank.isOpen()) {
                    Rs2Equipment.unEquip(AMMO);
                    Rs2Bank.walkToBankAndUseBank();
                    sleep(2000,4000);
                }
            }
        }

        if (config.attackStyle() == RANGE && !Rs2Bank.isOpen()) {
            Rs2Bank.walkToBank();
            Rs2Bank.walkToBankAndUseBank();
            sleep(800,1900);
            if (Rs2Bank.openBank()){
                sleep(6000);
                if (Rs2Bank.openBank()) {
                    sleep(2200,3200);
                    if (Rs2Bank.count(APPLE_PIE) < 16 ||
                            Rs2Bank.count(MITHRIL_ARROW) < config.mithrilArrowAmount() ||
                            !Rs2Bank.hasItem(MAPLE_SHORTBOW)) {

                        Microbot.log("Missing required items in the bank. Shutting down script.");
                        Microbot.mossKillerOn = true;
                        stopMossKillerPlugin(); // Stop script
                        return;
                    }
                }
            }
        }
        if (config.attackStyle() == MAGIC) {
            if (Rs2Widget.isWidgetVisible(24772680)) {Rs2Widget.clickWidget(24772680);}
            sleepUntil(() -> !Rs2Widget.isWidgetVisible(24772680), 60000);
            Microbot.log("Bank is open: " + isOpen());
            Rs2Bank.walkToBank();
            sleep(5000);
            if (!ShortestPathPlugin.isStartPointSet()) {handleAsynchWalk("Bank");
                sleepUntil(Rs2Bank::walkToBank1, 160000);}
            sleep(2000,5000);
            openBank1();
                if (Rs2Bank.openBank()) {
                    sleepUntil(Rs2Bank::openBank, 30000);
                    Rs2Bank.withdrawOne(MONKS_ROBE_TOP);
                    sleep(900,1200);
                    Rs2Bank.depositOne(LOGS);
                    Microbot.log("attempted to intializae bank");
                    Rs2Bank.depositOne(OAK_LOGS);
                    sleep(900,1200);
                    Rs2Bank.depositOne(MONKS_ROBE_TOP);
                    boolean missing = Rs2Bank.count(APPLE_PIE) < 16 ||
                            Rs2Bank.count(MIND_RUNE) < 750 ||
                            Rs2Bank.count(AIR_RUNE) < 1550 ||
                            !Rs2Bank.hasItem(STAFF_OF_FIRE);

                    if (missing) {
                        if (missingConsumablesOnce) {
                            Microbot.log("Missing required consumables again. Shutting down script.");
                            Microbot.mossKillerOn = true;
                            stopMossKillerPlugin();
                        } else {
                            Microbot.log("Missing required consumables in the bank. Skipping once.");
                            missingConsumablesOnce = true;
                            return;
                        }
                    }
                } else {
                    Rs2Bank.openBank();
                    sleep(10000);
                    return;
                }
            }
        Rs2Bank.depositAll();
        sleep(600,1900);

        // Withdraw required consumables
        if (Rs2Player.getRealSkillLevel(DEFENCE) < 30) {Rs2Bank.withdrawX(APPLE_PIE, 12);} else {Rs2Bank.withdrawX(APPLE_PIE, 8);}
        sleep(300);
        if (config.attackStyle() == MAGIC) {
            Rs2Bank.withdrawX(MIND_RUNE, 750);
            sleep(300);
            Rs2Bank.withdrawX(AIR_RUNE, 1550);
            sleep(300);
            Rs2Bank.withdrawOne(LAW_RUNE);
            sleep(300);

            // Check if equipped with necessary items
            if (!isEquippedWithRequiredItems()) {
                if (Rs2Bank.openBank()) {
                    sleep(10000);
                    Rs2Bank.depositOne(LOGS);
                    Microbot.log("attempted to initialize bank in required equipment block");
                    Rs2Bank.depositOne(OAK_LOGS);

                    // Ensure all required equipment is in the bank before proceeding
                    boolean missingEquipment = !Rs2Bank.hasItem(AMULET_OF_MAGIC) ||
                            !Rs2Bank.hasItem(STAFF_OF_FIRE) ||
                            !Rs2Bank.hasItem(capeId);

                    if (missingEquipment) {
                        if (missingEquipmentOnce) {
                            Microbot.log("Missing required equipment again. Shutting down script.");
                            Microbot.mossKillerOn = true;
                            stopMossKillerPlugin();
                            return;
                        } else {
                            Microbot.log("Missing required equipment in the bank. Skipping once. Activating equipment.");
                            Rs2Bank.depositEquipment();
                            sleep(2000);
                            Rs2Bank.withdrawAndEquip(AMULET_OF_MAGIC);
                            sleep(2000);
                            Rs2Bank.withdrawAndEquip(STAFF_OF_FIRE);
                            sleep(2000);
                            Rs2Bank.withdrawAndEquip(capeId);
                            sleep(2000);
                            if (Rs2Equipment.isEquipped(STAFF_OF_FIRE, WEAPON)) {return;}
                            sleep(2000);
                            missingEquipmentOnce = true;
                            return;
                        }
                    }

                    OutfitHelper.equipOutfit(OutfitHelper.OutfitType.NAKED_MAGE);
                    Rs2Bank.withdrawAndEquip(STAFF_OF_FIRE);
                    Rs2Bank.withdrawAndEquip(capeId);
                    sleep(600, 900);
                }
            }
        }
        if (config.attackStyle() == RANGE) {

            if (!isEquippedWithRequiredItemsRange()) {
                if (!Rs2Equipment.isNaked()) {
                    Rs2Bank.depositEquipment();
                    Rs2Bank.withdrawX(MITHRIL_ARROW, config.mithrilArrowAmount());
                    sleep(400,800);
                    Rs2Inventory.equip(MITHRIL_ARROW);
                    sleep(300);
                    sleep(400,900);
                }

                int[] equipItems = {
                        amuletId,
                        torsoId,
                        chapsId,
                        capeId,
                        MAPLE_SHORTBOW,
                        LEATHER_VAMBRACES,
                        LEATHER_BOOTS
                };

                for (int itemId : equipItems) {
                    Rs2Bank.withdrawAndEquip(itemId);
                    sleepUntil(() -> Rs2Equipment.isWearing(itemId), 5000);
                }
            }

            Rs2Bank.withdrawX(MITHRIL_ARROW, config.mithrilArrowAmount());
            sleep(400,800);
            Rs2Inventory.equip(MITHRIL_ARROW);
            sleep(300);
            if (Rs2Player.getRealSkillLevel(Skill.MAGIC) > 24) {
                Rs2Bank.withdrawOne(LAW_RUNE);
                sleep(400,800);
                Rs2Bank.withdrawX(AIR_RUNE,3);
                sleep(400,800);
                Rs2Bank.withdrawOne(FIRE_RUNE);
                sleep(400,800);
            }

        }

        if (config.alchLoot() && Rs2Player.getRealSkillLevel(Skill.MAGIC) > 54) {Rs2Bank.withdrawX(NATURE_RUNE, 6);
            if (config.attackStyle() == RANGE && Rs2Player.getRealSkillLevel(Skill.MAGIC) > 54) Rs2Bank.withdrawX(FIRE_RUNE,50);}

        if (Microbot.getClient().getRealSkillLevel(WOODCUTTING) > 20) {
            if (Rs2Bank.hasItem(MITHRIL_AXE)) {Rs2Bank.withdrawOne(MITHRIL_AXE);
            } else {Rs2Bank.withdrawOne(BRONZE_AXE);}
        }
        Rs2Bank.withdrawOne(TINDERBOX);
        sleep(900);
        Rs2Bank.closeBank();
    }


    private boolean isEquippedWithRequiredItems() {
        int capeId = config.cape().getItemId();
        // Check if player is wearing the required items
        return Rs2Equipment.hasEquipped(AMULET_OF_MAGIC)
                && Rs2Equipment.hasEquipped(STAFF_OF_FIRE)
                && Rs2Equipment.hasEquipped(capeId);
    }


    private boolean isEquippedWithRequiredItemsRange() {
        int amuletId = config.rangedAmulet().getItemId();
        int torsoId = config.rangedTorso().getItemId();
        int chapsId = config.rangedChaps().getItemId();
        int capeId = config.cape().getItemId();
        return Rs2Equipment.hasEquipped(amuletId)
                && Rs2Equipment.hasEquipped(chapsId)
                && Rs2Equipment.hasEquipped(capeId)
                && Rs2Equipment.hasEquipped(torsoId)
                && Rs2Equipment.hasEquipped(LEATHER_BOOTS)
                && Rs2Equipment.hasEquipped(LEATHER_VAMBRACES);
    }

    private void prepareSchedulerStart() {
        Rs2Bank.walkToBank();
        Rs2Bank.openBank();
        sleepUntil(Rs2Bank::isOpen);
        Rs2Bank.depositAll();
        Rs2Bank.depositEquipment();
        Rs2Bank.closeBank();
        Rs2Bank.walkToBank(BankLocation.FEROX_ENCLAVE);
    }

    private boolean isInventoryPreparedMage() {
        return Rs2Inventory.hasItemAmount(MIND_RUNE, 15) &&
                Rs2Inventory.hasItemAmount(AIR_RUNE, 30) &&
                (Rs2Inventory.hasItemAmount(APPLE_PIE, 1) || Rs2Inventory.hasItemAmount(HALF_AN_APPLE_PIE, 1));
    }

    private boolean isInventoryPreparedArcher() {
        return Rs2Inventory.hasItemAmount(APPLE_PIE, 1) || Rs2Inventory.hasItemAmount(HALF_AN_APPLE_PIE, 1);
    }

    @Override
    public void shutdown() {
        super.shutdown();
        fired = false;
        move = false;
        iveMoved = false;
        missingConsumablesOnce = false;
        missingEquipmentOnce = false;
        isWalking = false;

    }
}