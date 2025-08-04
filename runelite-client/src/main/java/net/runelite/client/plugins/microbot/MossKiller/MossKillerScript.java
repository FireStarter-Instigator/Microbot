package net.runelite.client.plugins.microbot.MossKiller;

import com.google.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.Skill;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.plugins.microbot.Microbot;
import net.runelite.client.plugins.microbot.MossKiller.Enums.MossKillerState;
import net.runelite.client.plugins.microbot.Script;
import net.runelite.client.plugins.microbot.accountselector.AutoLoginPlugin;
import net.runelite.client.plugins.microbot.breakhandler.BreakHandlerPlugin;
import net.runelite.client.plugins.microbot.breakhandler.BreakHandlerScript;
import net.runelite.client.plugins.microbot.util.antiban.Rs2Antiban;
import net.runelite.client.plugins.microbot.util.antiban.Rs2AntibanSettings;
import net.runelite.client.plugins.microbot.util.bank.Rs2Bank;
import net.runelite.client.plugins.microbot.util.bank.enums.BankLocation;
import net.runelite.client.plugins.microbot.util.camera.Rs2Camera;
import net.runelite.client.plugins.microbot.util.combat.Rs2Combat;
import net.runelite.client.plugins.microbot.util.dialogues.Rs2Dialogue;
import net.runelite.client.plugins.microbot.util.equipment.Rs2Equipment;
import net.runelite.client.plugins.microbot.util.gameobject.Rs2GameObject;
import net.runelite.client.plugins.microbot.util.grounditem.LootingParameters;
import net.runelite.client.plugins.microbot.util.grounditem.Rs2GroundItem;
import net.runelite.client.plugins.microbot.util.inventory.Rs2Inventory;
import net.runelite.client.plugins.microbot.util.keyboard.Rs2Keyboard;
import net.runelite.client.plugins.microbot.util.magic.Rs2Magic;
import net.runelite.client.plugins.microbot.util.math.Rs2Random;
import net.runelite.client.plugins.microbot.util.npc.Rs2Npc;
import net.runelite.client.plugins.microbot.util.npc.Rs2NpcModel;
import net.runelite.client.plugins.microbot.util.player.Rs2Player;
import net.runelite.client.plugins.microbot.util.player.Rs2PlayerModel;
import net.runelite.client.plugins.microbot.util.prayer.Rs2Prayer;
import net.runelite.client.plugins.microbot.util.prayer.Rs2PrayerEnum;
import net.runelite.client.plugins.microbot.util.security.Login;
import net.runelite.client.plugins.microbot.util.walker.Rs2Walker;
import net.runelite.client.plugins.skillcalculator.skills.MagicAction;

import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static net.runelite.api.ItemID.*;
import static net.runelite.api.Skill.MAGIC;
import static net.runelite.api.Skill.PRAYER;
import static net.runelite.client.plugins.microbot.util.antiban.enums.ActivityIntensity.HIGH;
import static net.runelite.client.plugins.microbot.util.antiban.enums.ActivityIntensity.LOW;
import static net.runelite.client.plugins.microbot.util.player.Rs2Player.eatAt;
import static net.runelite.client.plugins.skillcalculator.skills.MagicAction.HIGH_LEVEL_ALCHEMY;


public class MossKillerScript extends Script {

    public static double version = 1.0;
    public static MossKillerConfig config;

    public boolean isStarted = false;
    public int playerCounter = 0;
    public boolean bossMode = false;

    @Inject
    static Client client;

    private final MossKillerPlugin plugin;

    @Inject
    public MossKillerScript (MossKillerPlugin plugin) {
        this.plugin = plugin;
    }

    public final WorldPoint SEWER_ENTRANCE = new WorldPoint(3237, 3459, 0);
    public final WorldPoint SEWER_LADDER = new WorldPoint(3237, 9859, 0);
    public final WorldPoint NORTH_OF_WEB = new WorldPoint(3210, 9900, 0);
    public final WorldPoint SOUTH_OF_WEB = new WorldPoint(3210, 9898, 0);
    public final WorldPoint OUTSIDE_BOSS_GATE_SPOT = new WorldPoint(3174, 9900, 0);
    public final WorldPoint INSIDE_BOSS_GATE_SPOT = new WorldPoint(3214, 9937, 0);
    public final WorldPoint MOSS_GIANT_SPOT = new WorldPoint(3165, 9879, 0);
    public final WorldPoint VARROCK_SQUARE = new WorldPoint(3212, 3422, 0);
    public final WorldPoint VARROCK_WEST_BANK = new WorldPoint(3253, 3420, 0);

    public int[] strengthPotionIds = {STRENGTH_POTION1, STRENGTH_POTION2, STRENGTH_POTION3, STRENGTH_POTION4}; // Replace ID1, ID2, etc., with the actual potion IDs.


    // Items
    public final int AIR_RUNE = 556;
    public final int FIRE_RUNE = 554;
    public static final int LAW_RUNE = 563;

    // TODO: convert axe and food to be a list of all available stuff
    public int BRONZE_AXE = 1351;
    public int FOOD = SWORDFISH;

    public static int MOSSY_KEY = 22374;

    public static int NATURE_RUNE = 561;
    public static int DEATH_RUNE = 560;
    public static int CHAOS_RUNE = 562;
    // TODO: add stuff for boss too
    public int[] LOOT_LIST = new int[]{MOSSY_KEY, LAW_RUNE, AIR_RUNE, FIRE_RUNE, COSMIC_RUNE, DEATH_RUNE, CHAOS_RUNE, NATURE_RUNE};
    public static final int[] LOOT_LIST1 = new int[]{2354, BIG_BONES, RUNE_PLATELEGS, RUNE_LONGSWORD, RUNE_MED_HELM, RUNE_SWORD, ADAMANT_KITESHIELD, RUNE_CHAINBODY, RUNITE_BAR, RUNE_PLATESKIRT, RUNE_SQ_SHIELD, RUNE_SWORD, RUNE_MED_HELM, 1124, ADAMANT_KITESHIELD, NATURE_RUNE, COSMIC_RUNE, LAW_RUNE, DEATH_RUNE, CHAOS_RUNE, ADAMANT_ARROW, RUNITE_BAR, 1620, ADAMANT_KITESHIELD, 1618, 2354, 995, 114, BRYOPHYTAS_ESSENCE, MOSSY_KEY};
    public int[] ALCHABLES = new int[]{STEEL_KITESHIELD, MITHRIL_SWORD, BLACK_SQ_SHIELD};
    public String[] bryophytaDrops = {
            "Big bones",
            "Clue scroll (beginner)",
            "Rune platelegs",
            "Rune longsword",
            "Rune med helm",
            "Rune chainbody",
            "Rune plateskirt",
            "Rune sq shield",
            "Rune sword",
            "Adamant platebody",
            "Adamant kiteshield",
            "Nature rune",
            "Cosmic rune",
            "Law rune",
            "Death rune",
            "Chaos rune",
            "Adamant arrow",
            "Runite bar",
            "Uncut ruby",
            "Uncut diamond",
            "Steel bar",
            "Coins",
            "Strength potion(4)",
            "Bryophyta's essence",
            "Mossy key"
    };
    public MossKillerState state = MossKillerState.BANK;


    private boolean attemptingEscape = false;
    private int escapeRetryCount = 0;
    private static final int MAX_ESCAPE_ATTEMPTS = 5;



    public boolean run(MossKillerConfig config) {
        MossKillerScript.config = config;
        Microbot.enableAutoRunOn = false;
        Rs2Walker.disableTeleports = true;
        Rs2Antiban.resetAntibanSettings();
        Rs2AntibanSettings.usePlayStyle = true;
        Rs2AntibanSettings.simulateFatigue = true;
        Rs2AntibanSettings.simulateAttentionSpan = true;
        Rs2AntibanSettings.behavioralVariability = true;
        Rs2AntibanSettings.nonLinearIntervals = true;
        Rs2AntibanSettings.dynamicActivity = true;
        Rs2AntibanSettings.profileSwitching = true;
        Rs2AntibanSettings.naturalMouse = true;
        Rs2AntibanSettings.simulateMistakes = true;
        Rs2AntibanSettings.moveMouseOffScreen = true;
        Rs2AntibanSettings.moveMouseOffScreenChance = 0.07;
        Rs2AntibanSettings.moveMouseRandomly = true;
        Rs2AntibanSettings.moveMouseRandomlyChance = 0.04;
        Rs2Antiban.setActivityIntensity(LOW);

        mainScheduledFuture = scheduledExecutorService.scheduleWithFixedDelay(() -> {
            try {
                if (!Microbot.isLoggedIn()) return;
                if (!super.run()) return;
                long startTime = System.currentTimeMillis();

                if(!isStarted){
                    init();
                }

                if (plugin.preparingForShutdown) {prepareSoftStop();}

                Microbot.log(String.valueOf(state));
                Microbot.log("BossMode: " + bossMode);
                if (bossMode && Rs2AntibanSettings.actionCooldownChance > 0.05) {
                    Rs2AntibanSettings.actionCooldownChance = 0.00;
                } else if (!bossMode && Rs2AntibanSettings.actionCooldownChance < 0.06){
                    Rs2AntibanSettings.actionCooldownChance = 0.06;}

                if (Rs2Player.getRealSkillLevel(Skill.DEFENCE) >= config.defenseLevel()) {
                    moarShutDown();
                }

                if (Rs2Player.getRealSkillLevel(Skill.ATTACK) >= config.attackLevel()) {
                    moarShutDown();
                }

                if (Rs2Player.getRealSkillLevel(Skill.STRENGTH) >= config.strengthLevel()) {
                    moarShutDown();
                }

                switch(state){
                    case BANK: handleBanking(); break;
                    case TELEPORT: varrockTeleport(); break;
                    case WALK_TO_BANK: walkToVarrockWestBank(); break;
                    case WALK_TO_MOSS_GIANTS: walkToMossGiants(); break;
                    case FIGHT_BOSS: handleBossFight(); break;
                    case FIGHT_MOSS_GIANTS: handleMossGiants(); break;
                    case EXIT_SCRIPT: sleep(10000, 15000); init(); moarShutDown(); break;
                }


                long endTime = System.currentTimeMillis();
                long totalTime = endTime - startTime;
                System.out.println("Total time for loop " + totalTime);

            } catch (Exception ex) {
                System.out.println(ex.getMessage());
            }
        }, 0, 1000, TimeUnit.MILLISECONDS);
        return true;
    }

    @Override
    public void shutdown() {
        super.shutdown();
    }

    public static void prepareSchedulerStart() {
        if (needsRegear(config)) {
            Microbot.log("Outfit mismatch detected — initiating regear.");

            Rs2Bank.walkToBank(BankLocation.VARROCK_EAST);
            Rs2Bank.openBank();
            sleepUntil(Rs2Bank::isOpen);
            Rs2Bank.depositEquipment();
            Rs2Bank.depositAll();

            OutfitHelper.equipOutfit(config.selectedOutfit(), config);
            equipCustomWeapon(config);
            Rs2Bank.closeBank();

            if (!config.includeHelmet()) {
                Rs2Equipment.unEquip(EquipmentInventorySlot.HEAD);
                Rs2Bank.openBank();
                sleepUntil(Rs2Bank::isOpen);
                Rs2Bank.depositAll();
            }
        }
    }

    public static void equipCustomWeapon(MossKillerConfig config) {
        String customWeapon = config.customWeapon().trim();
        String defaultWeapon = "Rune scimitar";

        // Use custom weapon only if it's different from default
        if (!customWeapon.equalsIgnoreCase(defaultWeapon)) {
            Microbot.log("Trying to equip custom weapon: " + customWeapon);
            Rs2Bank.withdrawAndEquip(customWeapon);

            if (sleepUntil(() -> Rs2Equipment.isWearing(customWeapon), 5000)) {
                Microbot.log("Successfully equipped custom weapon: " + customWeapon);
                return;
            } else {
                Microbot.log("Custom weapon not found or failed to equip. Falling back to default.");
            }
        }

        // Equip default weapon
        Microbot.log("Equipping default weapon: " + defaultWeapon);
        Rs2Bank.withdrawAndEquip(defaultWeapon);

        if (!sleepUntil(() -> Rs2Equipment.isWearing(defaultWeapon), 5000)) {
            Microbot.log("Failed to equip default weapon as well: " + defaultWeapon);
        } else {
            Microbot.log("Default weapon equipped: " + defaultWeapon);
        }
    }


    public static boolean needsRegear(MossKillerConfig config) {
        OutfitHelper.OutfitType selectedOutfit = config.selectedOutfit(); // e.g., FULL_RUNE
        List<String> requiredItems = new ArrayList<>(Arrays.asList(selectedOutfit.getOutfitItems()));

        // Handle user weapon preference
        String weapon = config.customWeapon(); // e.g., "Rune sword"
        if (weapon != null && !weapon.isEmpty()) {
            requiredItems.removeIf(item -> item.toLowerCase().contains("scimitar")); // crude fallback
            requiredItems.add(weapon);
        }

        // Add cape
        requiredItems.add(config.cape().name()); // Uses GearEnums.Cape.getItemName()

        // Handle optional helmet
        if (!config.includeHelmet()) {
            requiredItems.removeIf(item -> item.toLowerCase().contains("helm"));
        }

        // Compare current worn gear
        for (String item : requiredItems) {
            if (!Rs2Equipment.isWearing(item)) {
                Microbot.log("Missing: " + item);
                return true;
            }
        }

        return false;
    }


    public static void prepareSoftStop() {
        if (!config.wildy() || !config.wildySafer()) {
            if (Rs2Magic.canCast(MagicAction.VARROCK_TELEPORT)) {
                Rs2Magic.cast(MagicAction.VARROCK_TELEPORT);
                sleep(1000, 3000);
            }
            Rs2Bank.walkToBank(BankLocation.VARROCK_EAST);
        } else if (Rs2Player.getWorldLocation().getY() > 3520) {
            Rs2Bank.walkToBank(BankLocation.FEROX_ENCLAVE);
        }

        sleep (60000); //sleep until soft stop comes into effect
    }


    public void moarShutDown() {
        Microbot.log("super shutdown triggered");
        if(Rs2Inventory.containsAll(AIR_RUNE, FIRE_RUNE, LAW_RUNE)){
            Rs2Magic.cast(MagicAction.VARROCK_TELEPORT);}
        sleepUntil(() -> !Rs2Player.isInCombat(), 10000);
        stopBreakHandlerPlugin();
        stopAutologin();
        sleep(1000);
        Microbot.log("calling script shutdown");
        shutdown();
    }

    private void checkAndDrinkStrengthPotion() {
        int currentStrengthLevel = Microbot.getClient().getRealSkillLevel(Skill.STRENGTH); // Unboosted strength level
        int boostedStrengthLevel = Microbot.getClient().getBoostedSkillLevel(Skill.STRENGTH); // Current boosted strength level

        // Calculate the strength potion boost
        int strengthPotionBoost = (int) Math.floor(3 + (0.1 * currentStrengthLevel)); // Potion boost value

        // Calculate the expected boosted strength level
        int expectedBoostedStrength = currentStrengthLevel + strengthPotionBoost;

        // Check if the boosted strength level is less than 2 levels below the expected boosted level
        if (boostedStrengthLevel < expectedBoostedStrength - 2) {
            System.out.println("are we getting into the drinking bracket?");
            // Try to drink any available Strength potion (1 to 4 doses)
            if (Rs2Inventory.contains("Strength potion(1)")) {
                Rs2Inventory.interact("Strength potion(1)", "Drink");
            } else if (Rs2Inventory.contains("Strength potion(2)")) {
                Rs2Inventory.interact("Strength potion(2)", "Drink");
            } else if (Rs2Inventory.contains("Strength potion(3)")) {
                Rs2Inventory.interact("Strength potion(3)", "Drink");
            } else if (Rs2Inventory.contains("Strength potion(4)")) {
                Rs2Inventory.interact("Strength potion(4)", "Drink");
            }

            sleep(300);
        } else {
            System.out.println("Boosted strength level is high enough, no need to drink.");
        }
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
     * Stops the Autologin Plugin if it's currently active.
     *
     * @return true if the plugin was successfully stopped, false if it was not found or not active.
     */
    public static boolean stopAutologin() {
        // Attempt to retrieve the autologin from the active plugin list
        AutoLoginPlugin autoLoginPlugin = (AutoLoginPlugin) Microbot.getPluginManager().getPlugins().stream()
                .filter(plugin -> plugin.getClass().getName().equals(AutoLoginPlugin.class.getName()))
                .findFirst()
                .orElse(null);

        // Check if the plugin was found
        if (autoLoginPlugin == null) {
            System.out.println("autologin not found or not running.");
            return false;
        }

        Microbot.getClientThread().invokeLater(() -> {
            try {
                Microbot.getPluginManager().setPluginEnabled(autoLoginPlugin, false);
                Microbot.stopPlugin(autoLoginPlugin);
            } catch (Exception e) {
                Microbot.log("Error stopping plugin", e);
            }
        });
        return true;
    }


    public void handleMossGiants() {

        WorldPoint playerLocation = Rs2Player.getWorldLocation();

        if (!Rs2Inventory.contains(FOOD) || BreakHandlerScript.breakIn <= 30){
            Microbot.log("Inventory does not contains FOOD or break in less than 30");
            if (Rs2Inventory.contains(FOOD)) {Microbot.log("We have food");}
                if (BreakHandlerScript.breakIn <= 30) {Microbot.log("Break in less than 15");}
            state = MossKillerState.TELEPORT;
            return;
        }

        if(Rs2Walker.getDistanceBetween(playerLocation, MOSS_GIANT_SPOT) > 10){
            init();
            return;
        }

        int randomValue = (int) Rs2Random.truncatedGauss(35, 60, 4.0);
        if (Rs2Player.getCombatLevel() < 69) {
            int randomValue1 = (int) Rs2Random.truncatedGauss(50, 75, 4.0);
            eatAt(randomValue1);
        } else eatAt(randomValue);


        // Check if loot is nearby and pick it up if it's in LOOT_LIST
        for (int lootItem : LOOT_LIST) {
            if (Rs2GroundItem.exists(lootItem, 7)
                    && Rs2Inventory.getEmptySlots() == 0) {
                eatAt(100);}
            if(!Rs2Inventory.isFull() && Rs2GroundItem.interact(lootItem, "Take", 10)){
                sleep(1000, 3000);
            }
        }

        // Check if loot is nearby and pick it up if it's in LOOT_LIST
        if (config.alchLoot()) {
            for (int lootItem : ALCHABLES) {
                if (Rs2GroundItem.exists(lootItem, 7)
                        && Rs2Inventory.getEmptySlots() == 0) {
                    eatAt(100);}
                if (Rs2GroundItem.exists(lootItem, 7) && Rs2Inventory.getEmptySlots() == 0) {
                    eatAt(100);
                    sleepUntil(() -> !Rs2Inventory.isFull());
                    Rs2GroundItem.interact(lootItem, "Take", 7);
                    sleep(2000, 3500);

                } else if (Rs2GroundItem.exists(lootItem, 7)
                        && Rs2Inventory.getEmptySlots() > 0) {
                    Rs2GroundItem.interact(lootItem, "Take", 7);
                    sleep(2000, 3500);
                }
            }

            if (Rs2GroundItem.loot("Coins", 119, 7)) {
                sleep(2000, 3500);
            }

            if (Rs2Inventory.contains(NATURE_RUNE) &&
                    !Rs2Inventory.hasItemAmount(FIRE_RUNE, 5) &&
                    Rs2Inventory.contains(ALCHABLES)) {

                if (Microbot.getClient().getRealSkillLevel(MAGIC) > 54 && Rs2Magic.canCast(HIGH_LEVEL_ALCHEMY)) {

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
        }


        if (config.buryBones()) {
            if (Rs2Inventory.contains(BIG_BONES)) {
                sleep(100, 1750);
                Rs2Inventory.interact(BIG_BONES, "Bury");
                Rs2Player.waitForAnimation();
            }
            if (!Rs2Inventory.isFull() && Rs2GroundItem.interact(BIG_BONES, "Take", 2)) {
                sleepUntil(() -> Rs2Inventory.contains(BIG_BONES));
                if (Rs2Inventory.contains(BIG_BONES)) {
                    sleep(100, 1750);
                    Rs2Inventory.interact(BIG_BONES, "Bury");
                    Rs2Player.waitForAnimation();
                }
            }
        }

        // Check if any players are near
        if(!getNearbyPlayers(7).isEmpty() && config.hopWhenPlayerIsNear()){
            // todo: add check in config if member or not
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

        if (!Rs2Combat.inCombat()) {
            Rs2Npc.attack("Moss giant");
        }

        sleep(800, 2000);
    }

    public List<Rs2PlayerModel> getNearbyPlayers(int distance) {
        WorldPoint playerLocation = Rs2Player.getWorldLocation();

        // Use the predicate-based getPlayers method directly
        return Rs2Player.getPlayers(p -> p != null &&
                        p.getWorldLocation().distanceTo(playerLocation) <= distance)
                .collect(Collectors.toList());
    }

    public void handleBossFight(){
        toggleRunEnergy();
        Rs2Antiban.setActivityIntensity(HIGH);
        boolean growthlingAttacked = false;

        if(!Rs2Inventory.contains(FOOD)){
            state = MossKillerState.TELEPORT;
            return;
        }

        if(!Rs2Inventory.contains(BRONZE_AXE) && !Rs2Equipment.isWearing(BRONZE_AXE)){
            getBronzeAxeFromInstance();
            return;
        }

        int randomValue = (int) Rs2Random.truncatedGauss(50, 75, 4.0);
        if (eatAt(randomValue)) {
           sleep(750, 1250);
        }

        checkAndDrinkStrengthPotion();


        List<Rs2NpcModel> monsters = Rs2Npc.getNpcs().collect(Collectors.toList());


        for (Rs2NpcModel npc : monsters) {
            if ("Growthling".equals(npc.getName()) || npc.getId() == 8194) {

                // Get the player's current target (who they are interacting with)
                Rs2NpcModel interactingNpc = (Rs2NpcModel) Rs2Player.getInteracting();

                // If we're already interacting with a Growthling, skip attacking
                if (interactingNpc != null && interactingNpc.getId() == 8194 && !Rs2Inventory.wield(BRONZE_AXE)) {
                    continue;
                }

                // If we haven't attacked a Growthling yet, attack it and set the flag
                if (!growthlingAttacked) {
                    if (Rs2Inventory.wield(BRONZE_AXE)){
                    if (Rs2Npc.interact(npc.getId(), "Attack")) {
                        Microbot.log("Attacking Growthling!");
                        growthlingAttacked = true;
                        sleep(250, 1000);
                    }}
                } else {
                    stayOutOfMeleeRangeFromBryophytaInstancedSafe();
                    if (config.magicBoss()) if (!Rs2Prayer.isOutOfPrayer() && !Rs2Prayer.isPrayerActive(Rs2PrayerEnum.PROTECT_MAGIC) && Rs2Player.getRealSkillLevel(PRAYER) > 36) Rs2Prayer.toggle(Rs2PrayerEnum.PROTECT_MAGIC, true);
                    Rs2Npc.attack(npc.getId());
                }
            }
        }

        if (Rs2Npc.getNpc("Bryophyta") == null) {
            if (Rs2Prayer.isPrayerActive(Rs2PrayerEnum.PROTECT_MAGIC)) Rs2Prayer.toggle(Rs2PrayerEnum.PROTECT_MAGIC, false);
            Microbot.log("Boss is dead, let's loot.");
            Rs2GameObject.interact(56378, "Open");
            Microbot.log("Sleeping for 2-5 seconds for loot to appear");
            sleep(2000, 5000);

            Microbot.log("attempting to take loot");
            lootBoss();
            sleep(2000, 5000);

            //Microbot.log("Moving to TELEPORT state");
            //state = MossKillerState.TELEPORT;
        } else if(!growthlingAttacked){
            Microbot.log("Bryophyta is still alive, attacking");
            if (config.magicBoss()) {
                boolean growthlingNearby = Rs2Npc.getNpcs("Growthling").findAny().isPresent();

                if (growthlingNearby) {
                    Microbot.log("🌱 Growthling detected — not switching to staff");
                    Rs2Npc.attack1("Growthling");
                } else Rs2Inventory.wield(STAFF_OF_FIRE);}
            boolean growthlingNearby = Rs2Npc.getNpcs("Growthling").findAny().isPresent();
            if (!growthlingNearby) stayOutOfMeleeRangeFromBryophytaInstancedSafe();
            if (config.magicBoss()) if (!Rs2Prayer.isOutOfPrayer() && !Rs2Prayer.isPrayerActive(Rs2PrayerEnum.PROTECT_MAGIC) && Rs2Player.getRealSkillLevel(PRAYER) > 36) Rs2Prayer.toggle(Rs2PrayerEnum.PROTECT_MAGIC, true);
            ///  it will only attack with the bronze axe if you don't add your specific weapon
        ///  could add in dropdown menu in config, rune scimi, bow, staff of fire
            var interactingNpc = (Rs2NpcModel) Rs2Player.getInteracting();
            if (interactingNpc == null || !growthlingNearby) Rs2Npc.attack("Bryophyta");
        }
    }

    public void stayOutOfMeleeRangeFromBryophytaInstancedSafe() {
        var bryophyta = Rs2Npc.getNpcs("Bryophyta").findFirst().orElse(null);
        if (bryophyta == null) {
            attemptingEscape = false;
            escapeRetryCount = 0;
            return;
        }

        LocalPoint bryoLocal = bryophyta.getLocalLocation();
        LocalPoint playerLocal = Microbot.getClient().getLocalPlayer().getLocalLocation();

        if (bryoLocal == null || playerLocal == null) {
            attemptingEscape = false;
            escapeRetryCount = 0;
            return;
        }

        int dx = Math.abs(bryoLocal.getSceneX() - playerLocal.getSceneX());
        int dy = Math.abs(bryoLocal.getSceneY() - playerLocal.getSceneY());
        int distance = Math.max(dx, dy);

        if (distance > 2) {
            if (attemptingEscape) {
                Microbot.log("🟢 Successfully escaped Bryophyta's range.");
            }
            attemptingEscape = false;
            escapeRetryCount = 0;
            return;
        }

        if (attemptingEscape) {
            escapeRetryCount++;
            if (escapeRetryCount >= MAX_ESCAPE_ATTEMPTS) {
                Microbot.log("❌ Still stuck after " + MAX_ESCAPE_ATTEMPTS + " tries. Taking hits.");
                attemptingEscape = false;
                escapeRetryCount = 0;
            } else {
                Microbot.log("⏳ Still trying to escape (attempt " + escapeRetryCount + ")...");
            }
            return; // Don't reattempt axe interaction
        }

        // First time attempting escape
        Microbot.log("⚠️ Too close to Bryophyta, trying axe escape...");
        boolean success = Rs2GameObject.interact(32536, "Take-axe");

        if (success) {
            attemptingEscape = true;
            escapeRetryCount = 1;
            Microbot.log("✅ Axe interaction sent.");
        } else {
            Microbot.log("❌ Axe interaction failed.");
        }
    }


    public void stayOutOfMeleeRangeFromBryophytaInstanced() {
        var bryophyta = Rs2Npc.getNpcs("Bryophyta").findFirst().orElse(null);
        if (bryophyta == null) {
            Microbot.log("❌ Bryophyta not found");
            return;
        }

        LocalPoint bryoLocal = bryophyta.getLocalLocation();
        LocalPoint playerLocal = Microbot.getClient().getLocalPlayer().getLocalLocation();

        if (bryoLocal == null || playerLocal == null) {
            Microbot.log("❌ Couldn't get local positions for player or Bryophyta");
            return;
        }

        int dx = Math.abs(bryoLocal.getSceneX() - playerLocal.getSceneX());
        int dy = Math.abs(bryoLocal.getSceneY() - playerLocal.getSceneY());
        int distance = Math.max(dx, dy); // approximate tile distance in scene

        Microbot.log("📍 Local distance to Bryophyta: " + distance + " tiles");

        if (distance <= 2) {
            Microbot.log("⚠️ Too close to Bryophyta, trying to move away...");

            // Try finding a tile at least 3 tiles away in local space
            for (int lx = -4; lx <= 4; lx++) {
                for (int ly = -4; ly <= 4; ly++) {
                    if (Math.abs(lx) + Math.abs(ly) < 3) continue; // must be at least 3 tiles away

                    WorldPoint candidate = Microbot.getClient().getLocalPlayer()
                            .getWorldLocation()
                            .dx(lx)
                            .dy(ly);

                    if (Rs2Walker.canReach(candidate)) {
                        Rs2Walker.walkFastCanvas(candidate);
                        Microbot.log("✅ Moved to safe tile: " + candidate);
                        return;
                    }
                }
            }
            Microbot.log("❌ Couldn't find a safe walkable tile away from Bryophyta");
        } else {
            Microbot.log("🟢 Already out of melee range.");
        }
    }


    public void debugStayAwayFromBryophyta() {
        var npcs = Rs2Npc.getNpcs().collect(Collectors.toList());

        Microbot.log("Scanning NPCs...");
        for (var npc : npcs) {
            Microbot.log("NPC Found: " + npc.getName() + " | ID: " + npc.getId() + " | Location: " + npc.getWorldLocation());
        }

        var bryophyta = npcs.stream()
                .filter(n -> n.getName() != null && n.getName().toLowerCase().contains("bryophyta"))
                .findFirst()
                .orElse(null);

        if (bryophyta == null) {
            Microbot.log("❌ Could not find Bryophyta. NPC may be instanced or misnamed.");
            return;
        }

        WorldPoint bryoLoc = bryophyta.getWorldLocation();
        WorldPoint playerLoc = Rs2Player.getWorldLocation();

        Microbot.log("✅ Bryophyta Location: " + bryoLoc);
        Microbot.log("🧍 Player Location: " + playerLoc);
        Microbot.log("📏 Distance: " + playerLoc.distanceTo(bryoLoc));

        if (playerLoc.distanceTo(bryoLoc) <= 2) {
            Microbot.log("🚨 Within melee range. Searching for safe tile...");

            for (int dx = -5; dx <= 5; dx++) {
                for (int dy = -5; dy <= 5; dy++) {
                    WorldPoint candidate = new WorldPoint(playerLoc.getX() + dx, playerLoc.getY() + dy, playerLoc.getPlane());
                    if (candidate.distanceTo(bryoLoc) > 2 && Rs2Walker.canReach(candidate)) {
                        Microbot.log("✅ Safe tile found: " + candidate);
                        Rs2Walker.walkFastCanvas(candidate);
                        return;
                    }
                }
            }
            Microbot.log("❌ No safe tiles found that are >2 tiles away.");
        } else {
            Microbot.log("🟢 Already out of melee range.");
        }
        if (config.magicBoss()) {if (!Rs2Inventory.wield(STAFF_OF_FIRE)) {
            Microbot.log("wielding staff of fire was unsuccesful");
        }}
    }

    public void lootBoss() {
        Microbot.log("Looting boss");
        LootingParameters bossLootParams = new LootingParameters(
                20,
                1,
                1,
                0,
                false,
                false,
                bryophytaDrops
        );
        for (String lootItem: bryophytaDrops){
            Microbot.log("Attempting to loot " + lootItem);
            if(Rs2Inventory.isFull()){
                Rs2Inventory.interact(FOOD, "Eat");
                Microbot.log("eated at");
                sleep(1200);
                Rs2Inventory.interact(FOOD, "Eat");
                Microbot.log("eated at");
                sleep(1200);
                Rs2Inventory.interact(FOOD, "Eat");
                Microbot.log("eated at");
                sleep(1200);
                Rs2Inventory.interact(FOOD, "Eat");
                Microbot.log("eated at");
                sleep(1200);
            }
            if(Rs2Inventory.emptySlotCount() < 4) {
                Rs2Inventory.interact(FOOD, "Eat");
                Microbot.log("eated at");
                sleep(1200);
                Rs2Inventory.interact(FOOD, "Eat");
                Microbot.log("eated at");
                sleep(1200);
            }
            if(Rs2Inventory.emptySlotCount() < 4) {
                Rs2Inventory.interact(FOOD, "Eat");
                Microbot.log("eated at");
                sleep(1200);
                Rs2Inventory.interact(FOOD, "Eat");
                Microbot.log("eated at");
                sleep(1200);
            }
            if(Rs2GroundItem.lootItemsBasedOnNames(bossLootParams)){
                Microbot.log("Looting " + lootItem);
                sleepUntil(() -> Rs2Inventory.contains(lootItem), 2000);
            }
        }
    }


    public void walkToMossGiants() {

        if (BreakHandlerScript.breakIn <= 180) {
            Microbot.log("you're gonna break soon, may as well idle at bank for a couple mins and restock food");
            Rs2Bank.walkToBankAndUseBank();
            if(Rs2Bank.isOpen()) {Rs2Bank.withdrawAll(FOOD);}
            sleep(150000,180000);
            return;
        }

        if (Rs2Walker.getDistanceBetween(Rs2Player.getWorldLocation(), VARROCK_SQUARE) < 10 && Rs2Player.getWorldLocation().getPlane() == 0) {
            if (!Rs2Inventory.hasItemAmount(SWORDFISH, 15)) {
                Microbot.log("you're at varrock square and could restock food, let's do that");
                state = MossKillerState.BANK;
                return;
            }
        }


        int currentPitch = Rs2Camera.getPitch(); // Assume Rs2Camera.getPitch() retrieves the current pitch value.
        int currentZoom = Rs2Camera.getZoom(); // Assume Rs2Camera.getZoom() retrieves the current zoom level.
        // Ensure the pitch is within the desired range
        if (currentPitch < 350) {
            int pitchValue = Rs2Random.between(360, 400); // Random value within the range
            Rs2Camera.setPitch(pitchValue); // Adjust the pitch
        }

        if (currentZoom < 300) {
            int zoomValue = Rs2Random.between(380, 300);
            Rs2Camera.setZoom(zoomValue);
        }

        if(config.keyThreshold() == 1 && Rs2Inventory.contains(MOSSY_KEY) && Rs2Inventory.contains(BRONZE_AXE)) {
            bossMode = true;
        }

        WorldPoint playerLocation = Rs2Player.getWorldLocation();

        if(!Rs2Inventory.contains(FOOD)) {
            state = MossKillerState.WALK_TO_BANK;
        }

        toggleRunEnergy();

        System.out.println("getting here to walk to sewer entrance");

        if (Rs2Prayer.isOutOfPrayer() || Rs2Player.getBoostedSkillLevel(PRAYER) < Rs2Player.getRealSkillLevel(PRAYER)) {
            Rs2Walker.walkTo(3255, 3483,0);
            Rs2GameObject.interact(14860, "Pray");
            sleep(10000);
        }

        if (Rs2Walker.getDistanceBetween(playerLocation, SEWER_ENTRANCE) > 3 && playerLocation.getPlane() == 0) {
            if (Rs2Walker.getDistanceBetween(playerLocation, VARROCK_WEST_BANK) < 10 || Rs2Walker.getDistanceBetween(playerLocation, VARROCK_SQUARE) < 10) { // if near bank
                Rs2Walker.walkTo(SEWER_ENTRANCE, 5);
                sleepUntil(() -> Rs2Walker.getDistanceBetween(playerLocation, SEWER_ENTRANCE) < 3 && !Rs2Player.isMoving(), 3000);
                return;
            }
        }

        System.out.println("getting here after walking to sewer entrance");

        if (Rs2Walker.getDistanceBetween(playerLocation, SEWER_ENTRANCE) < 10) {
            if (Rs2GameObject.exists(882)) { // open manhole
                System.out.println("interacting sewer entrance");
                Rs2GameObject.interact(882, "Climb-down");
                sleep(2500,4500);
                return;
            }
            if (Rs2GameObject.exists(881)) { // closed manhole
                System.out.println("interacting opening manhole");
                Rs2GameObject.interact(881, "Open");
                return;
            }
        }

        if (Rs2Walker.getDistanceBetween(playerLocation, MOSS_GIANT_SPOT) > 10) {
                        if (bossMode) {
                            BreakHandlerScript.setLockState(true);
                            if (Rs2Inventory.contains(MOSSY_KEY)) {
                                if (eatAt(70)) {
                                    sleep(1900,2200);
                                    eatAt(80);
                                }
                                Microbot.log("Walking to outside boss gate spot");
                                if (Rs2Walker.getDistanceBetween(playerLocation, OUTSIDE_BOSS_GATE_SPOT) > 10) {
                                    Rs2Walker.walkTo(OUTSIDE_BOSS_GATE_SPOT, 10);
                                    sleepUntil(() -> Rs2Walker.getDistanceBetween(playerLocation, OUTSIDE_BOSS_GATE_SPOT) <= 10 && !Rs2Player.isMoving(), 600);}
                                else if (Rs2Walker.getDistanceBetween(playerLocation, OUTSIDE_BOSS_GATE_SPOT) < 10) {
                                    Rs2Walker.walkFastCanvas(OUTSIDE_BOSS_GATE_SPOT, true);
                                    sleepUntil(() -> Rs2Walker.getDistanceBetween(playerLocation, OUTSIDE_BOSS_GATE_SPOT) < 5 && !Rs2Player.isMoving(), 600);
                                }

                                if (bossMode && Rs2Walker.getDistanceBetween(playerLocation, OUTSIDE_BOSS_GATE_SPOT) < 5) {
                                    if (Rs2Player.isInCombat()) {sleepUntil(()-> !Rs2Player.isInCombat(), 25000);}
                                    if (Rs2GameObject.exists(32534) && Rs2GameObject.interact(32534, "Open")) {
                                        sleepUntil(Rs2Dialogue::isInDialogue);
                                        if (Rs2Dialogue.isInDialogue()) {
                                            sleep(500);
                                            Rs2Keyboard.keyPress(KeyEvent.VK_SPACE);
                                            sleep(1000, 3000);
                                            Rs2Keyboard.typeString("1");
                                            sleep(2500, 3000);
                                            if (!Rs2Dialogue.isInDialogue()) {
                                                state = MossKillerState.FIGHT_BOSS;
                                                return;
                                            }
                                        }
                                    }
                                }
                                return;
                            } else {
                                state = MossKillerState.BANK;
                            }
                        } else {
                            Rs2Walker.walkTo(MOSS_GIANT_SPOT);
                        }
                    }

            if (Rs2Walker.getDistanceBetween(playerLocation, MOSS_GIANT_SPOT) < 7) {
                state = MossKillerState.FIGHT_MOSS_GIANTS;
                return;
            }

            state = MossKillerState.WALK_TO_MOSS_GIANTS;
        }



    public void handleBanking(){
        if(bossMode && !Rs2Inventory.contains(MOSSY_KEY) && Rs2Walker.getDistanceBetween(Rs2Player.getWorldLocation(), VARROCK_WEST_BANK) > 6) {
            state = MossKillerState.WALK_TO_BANK;
            return;
        }

        if(!bossMode && Rs2Inventory.hasItem(AIR_RUNE) &&
                Rs2Inventory.hasItem(LAW_RUNE) &&
                Rs2Inventory.hasItem(FIRE_RUNE) &&
                Rs2Inventory.hasItemAmount(FOOD, 25) &&
                !Rs2Equipment.isNaked()) {
            state = MossKillerState.WALK_TO_MOSS_GIANTS;
            return;
        } else if (bossMode && !Rs2Inventory.hasItemAmount(FOOD, 22)) {
            state = MossKillerState.WALK_TO_BANK;
        }

        banking();

        sleep(500, 1000);
    }

    public void banking() {

        if(Rs2Bank.openBank()) {
            sleepUntil(() -> Rs2Bank.isOpen(), 60000);
            Rs2Bank.depositAll();
            sleepUntil(() -> Rs2Inventory.isEmpty());
            sleep(1000, 1500);
            if(!Rs2Bank.hasItem(AIR_RUNE) || !Rs2Bank.hasItem(LAW_RUNE) || !Rs2Bank.hasItem(FIRE_RUNE) || !Rs2Bank.hasItem(FOOD)){
                state = MossKillerState.EXIT_SCRIPT;
                return;
            }
            int keyTotal = Rs2Bank.count("Mossy key");
            Microbot.log("Key Total: " + keyTotal);
            if (keyTotal >= config.keyThreshold()){
                Microbot.log("keyTotal >= config threshold");
                bossMode = true;
                Rs2Bank.withdrawAllButOne(MOSSY_KEY);
                // Rs2Bank.withdrawOne(MOSSY_KEY);
                Microbot.log("Sleeping until mossy key");
                sleepUntil(() -> Rs2Inventory.contains(MOSSY_KEY));
                sleep(1000, 1300);
                Rs2Bank.withdrawOne(BRONZE_AXE);
                sleepUntil(() -> Rs2Inventory.contains(BRONZE_AXE));
                sleep(200, 600);
                if (config.magicBoss()) {
                    Rs2Bank.withdrawAllButOne(CHAOS_RUNE);
                    sleepUntil(() -> Rs2Inventory.contains(CHAOS_RUNE));
                    sleep(1000, 1300);
                    if (config.magicBoss()) {
                        if (!Rs2Equipment.isWearing(STAFF_OF_FIRE)) {
                            Rs2Bank.withdrawAndEquip(STAFF_OF_FIRE);
                            sleep(1200);
                        }
                    }
                }
                for (int id : strengthPotionIds) {
                    if (Rs2Bank.hasItem(id)) {
                        Rs2Bank.withdrawOne(id);
                        break;
                    }
                }
                sleep(1000, 1300);

            } else if(bossMode && keyTotal > 0) {
                Microbot.log("bossMode and keyTotal > 0");
                Rs2Bank.withdrawAllButOne(MOSSY_KEY);
                sleepUntil(() -> Rs2Inventory.contains(MOSSY_KEY));
                sleep(1000, 1300);
                Rs2Bank.withdrawOne(BRONZE_AXE);
                sleepUntil(() -> Rs2Inventory.contains(BRONZE_AXE));
                sleep(600, 1200);
                if (config.magicBoss()) {
                    Rs2Bank.withdrawAllButOne(CHAOS_RUNE);
                    sleepUntil(() -> Rs2Inventory.contains(CHAOS_RUNE));
                    sleep(1000, 1300);
                    if (config.magicBoss()) {
                        if (!Rs2Equipment.isWearing(STAFF_OF_FIRE)) {
                            Rs2Bank.withdrawAndEquip(STAFF_OF_FIRE);
                            sleep(1200);
                        }
                    }
                }
                for (int id : strengthPotionIds) {
                    if (Rs2Bank.hasItem(id)) {
                        Rs2Bank.withdrawOne(id);
                        break;
                    }
                }
                sleep(1000, 1300);
            } else if(keyTotal == 0){
                Microbot.log("keyTotal == 0");
                bossMode = false;
            }

            Microbot.log(String.valueOf(config.isSlashWeaponEquipped()));

            if(!config.isSlashWeaponEquipped()){
                Rs2Bank.withdrawOne(KNIFE);
                sleep(500, 1200);
            }

            // Randomize withdrawal order and add sleep between each to mimic human behavior
            withdrawItemWithRandomSleep(AIR_RUNE, FIRE_RUNE, LAW_RUNE, FOOD);
            if(config.alchLoot()) {Rs2Bank.withdrawAll(NATURE_RUNE);}
            Rs2Bank.withdrawAll(FOOD);
            sleepUntil(() -> Rs2Inventory.contains(FOOD));
            sleep(500, 1000);
            if (Rs2Inventory.containsAll(new int[]{AIR_RUNE, FIRE_RUNE, LAW_RUNE, FOOD})) {
                if(Rs2Bank.closeBank()){

                    state = MossKillerState.WALK_TO_MOSS_GIANTS;
                }
            }


        }

        if(!Rs2Bank.openBank()) {
            Rs2Bank.walkToBank();
            Rs2Bank.walkToBankAndUseBank();
        }
    }

    private void withdrawItemWithRandomSleep(int... itemIds) {
        for (int itemId : itemIds) {
            Rs2Bank.withdrawAll(itemId);
            sleepUntil(() -> Rs2Inventory.contains(itemId), 3000);
            sleep(300, 700);
        }
    }

    private void getBronzeAxeFromInstance() {
        if(Rs2Inventory.isFull()) {Rs2Inventory.interact(FOOD, "Eat");}
        sleep(1200,1800);
        Rs2GameObject.interact( 32536, "Take-axe");
        sleepUntil(() -> Rs2Inventory.contains(BRONZE_AXE), 10000);
        eatAt(70);
        if (!Rs2Inventory.contains(BRONZE_AXE)) {
            Rs2GameObject.interact( 32536, "Take-axe");
            sleepUntil(() -> Rs2Inventory.contains(BRONZE_AXE));
        }
    }



    public void walkToVarrockWestBank(){
        BreakHandlerScript.setLockState(false);
        WorldPoint playerLocation = Rs2Player.getWorldLocation();
        toggleRunEnergy();
        if(!bossMode && Rs2Inventory.containsAll(new int[]{AIR_RUNE, FIRE_RUNE, LAW_RUNE, FOOD})){
            state = MossKillerState.WALK_TO_MOSS_GIANTS;
            return;
        }
        if(Rs2Walker.getDistanceBetween(playerLocation, VARROCK_WEST_BANK) > 6){
            if (playerLocation.getY() > 6000) {state = MossKillerState.TELEPORT;}
            Rs2Walker.walkTo(VARROCK_WEST_BANK, 4);
        } else {
            System.out.println("distance to varrock west bank < 5, bank now");
            state = MossKillerState.BANK;
        }
    }

    public void varrockTeleport(){
        WorldPoint playerLocation = Rs2Player.getWorldLocation();
        Microbot.log(String.valueOf(Rs2Walker.getDistanceBetween(playerLocation, VARROCK_SQUARE)));
        sleep(1000, 2000);
        if(Rs2Walker.getDistanceBetween(playerLocation, VARROCK_SQUARE) <= 10 && playerLocation.getY() < 5000){
            state = MossKillerState.WALK_TO_BANK;
            return;
        }
        if(Rs2Inventory.containsAll(AIR_RUNE, FIRE_RUNE, LAW_RUNE)){
            Rs2Magic.cast(MagicAction.VARROCK_TELEPORT);
            if (BreakHandlerScript.breakIn <= 30) {
                sleep(10000,15000);
            }
        } else {
            state = MossKillerState.WALK_TO_BANK;
        }
        sleep(2000, 3500);

    }

    public void toggleRunEnergy(){
        if(Microbot.getClient().getEnergy() > 4000 && !Rs2Player.isRunEnabled()){
            Rs2Player.toggleRunEnergy(true);
        }
    }


    public void getInitiailState(){
        WorldPoint playerLocation = Rs2Player.getWorldLocation();
        if(Rs2Walker.getDistanceBetween(playerLocation, VARROCK_SQUARE) < 10 || Rs2Walker.getDistanceBetween(playerLocation, VARROCK_WEST_BANK) < 10){
            state = MossKillerState.WALK_TO_BANK;
            return;
        }

        if(Rs2Walker.getDistanceBetween(playerLocation, MOSS_GIANT_SPOT) < 10){
            state = MossKillerState.FIGHT_MOSS_GIANTS;
            return;
        }

        if(Rs2Walker.getDistanceBetween(playerLocation, VARROCK_SQUARE) > 10 || Rs2Walker.getDistanceBetween(playerLocation, VARROCK_WEST_BANK) > 10){
            state = MossKillerState.WALK_TO_BANK;
            return;
        }


        Microbot.log("Must start near varrock square, bank, or moss giant spot.");
        state = MossKillerState.EXIT_SCRIPT;
    }

    public void init(){

        getInitiailState();

        if(!Rs2Combat.enableAutoRetialiate()){
            Microbot.log("Could not turn on auto retaliate.");
            state = MossKillerState.EXIT_SCRIPT;
        }

        isStarted = true;
    }
}
