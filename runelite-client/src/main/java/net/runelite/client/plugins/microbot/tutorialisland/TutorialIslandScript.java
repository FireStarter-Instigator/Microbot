package net.runelite.client.plugins.microbot.tutorialisland;

import com.google.gson.Gson;
import net.runelite.api.*;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.widgets.Widget;
import net.runelite.client.plugins.microbot.Microbot;
import net.runelite.client.plugins.microbot.Script;
import net.runelite.client.plugins.microbot.globval.enums.InterfaceTab;
import net.runelite.client.plugins.microbot.util.antiban.Rs2Antiban;
import net.runelite.client.plugins.microbot.util.antiban.Rs2AntibanSettings;
import net.runelite.client.plugins.microbot.util.bank.Rs2Bank;
import net.runelite.client.plugins.microbot.util.camera.Rs2Camera;
import net.runelite.client.plugins.microbot.util.dialogues.Rs2Dialogue;
import net.runelite.client.plugins.microbot.util.equipment.Rs2Equipment;
import net.runelite.client.plugins.microbot.util.gameobject.Rs2GameObject;
import net.runelite.client.plugins.microbot.util.inventory.Rs2Inventory;
import net.runelite.client.plugins.microbot.util.keyboard.Rs2Keyboard;
import net.runelite.client.plugins.microbot.util.magic.Rs2Magic;
import net.runelite.client.plugins.microbot.util.math.Rs2Random;
import net.runelite.client.plugins.microbot.util.misc.Rs2UiHelper;
import net.runelite.client.plugins.microbot.util.npc.Rs2Npc;
import net.runelite.client.plugins.microbot.util.npc.Rs2NpcModel;
import net.runelite.client.plugins.microbot.util.player.NameGenerator;
import net.runelite.client.plugins.microbot.util.player.Rs2Player;
import net.runelite.client.plugins.microbot.util.reflection.Rs2Reflection;
import net.runelite.client.plugins.microbot.util.settings.Rs2SpellBookSettings;
import net.runelite.client.plugins.microbot.util.tabs.Rs2Tab;
import net.runelite.client.plugins.microbot.util.tile.Rs2Tile;
import net.runelite.client.plugins.microbot.util.walker.Rs2Walker;
import net.runelite.client.plugins.microbot.util.widget.Rs2Widget;
import net.runelite.client.plugins.skillcalculator.skills.MagicAction;

import javax.inject.Inject;
import java.awt.event.KeyEvent;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

import static net.runelite.client.plugins.microbot.util.dialogues.Rs2Dialogue.*;
import static net.runelite.client.plugins.microbot.util.settings.Rs2Settings.*;

public class TutorialIslandScript extends Script {
    private static final String INVITE_LIST_FILE = System.getProperty("user.home") + File.separator + ".runelite" + File.separator + "invite_list.json";
    private final Gson gson = new Gson();
    public static double version = 1.3;
    public static Status status = Status.NAME;
    final int CharacterCreation = 679;
    final int[] CharacterCreation_Arrows = new int[]{13, 17, 21, 25, 29, 33, 37, 44, 48, 52, 56, 60};
    private final TutorialislandPlugin plugin;
    private final int NameCreation = 558;
    private boolean toggledSettings = false;
    private boolean toggledMusic = false;
    private int randomizeCounter = 0;
    private int randomizeLimit = Rs2Random.between(10, 20); // Random once
    private boolean firstRun = true;
    private static int rangedAttackCounter = 0;

    @Inject
    public TutorialIslandScript(TutorialislandPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean run(TutorialIslandConfig config) {
        Microbot.enableAutoRunOn = true;
        Rs2Antiban.resetAntibanSettings();
        Rs2AntibanSettings.naturalMouse = true;
        mainScheduledFuture = scheduledExecutorService.scheduleWithFixedDelay(() -> {
            try {
                if (!Microbot.isLoggedIn()) return;
                if (!super.run()) return;

                CalculateStatus();

                if (hasContinue()) {
                    clickContinue();
                    return;
                }

                if (Rs2Player.isMoving() || Rs2Player.isAnimating() || Microbot.pauseAllScripts) return;

                switch (status) {
                    case NAME:
                        Widget nameSearchBar = Rs2Widget.getWidget(NameCreation, 12); // enterName Field text

                        String nameSearchBarText = nameSearchBar.getText();

                        if (nameSearchBarText.endsWith("*")) {
                            nameSearchBarText = nameSearchBarText.substring(0, nameSearchBarText.length() - 1);
                        }

                        if (!nameSearchBarText.isEmpty()) {
                            Rs2Widget.clickWidget(NameCreation, 7); // enterName Field
                            Rs2Random.waitEx(2200, 300);

                            for (int i = 0; i < nameSearchBarText.length(); i++) {
                                Rs2Keyboard.keyPress(KeyEvent.VK_BACK_SPACE);
                                Rs2Random.waitEx(1800, 100);
                            }

                            return;
                        }

                        String name = new NameGenerator(Rs2Random.between(7, 10)).getName();
                        Rs2Widget.clickWidget(NameCreation, 7); // enterName Field
                        Rs2Random.waitEx(1200, 300);
                        Rs2Keyboard.typeString(name);
                        Rs2Random.waitEx(2400, 600);
                        Rs2Widget.clickWidget(NameCreation, 18); // lookupName Button
                        Rs2Random.waitEx(4800, 600);

                        Widget responseWidget = Rs2Widget.getWidget(NameCreation, 13); // responseText Widget

                        if (responseWidget != null) {
                            String widgetText = responseWidget.getText();
                            String cleanedWidgetText = Rs2UiHelper.stripColTags(widgetText);
                            String expectedText = "Great! The display name " + name + " is available";
                            boolean nameAvailable = cleanedWidgetText.startsWith(expectedText);

                            if (nameAvailable) {
                                Rs2Widget.clickWidget(NameCreation, 19); // setName Button
                                Rs2Random.waitEx(4800, 600);

                                sleepUntil(() -> !isNameCreationVisible());
                            }
                        }
                        break;
                    case CHARACTER:
                        RandomizeCharacter();
                        //Rs2Antiban.takeMicroBreakByChance();
                        break;
                    case GETTING_STARTED:
                        GettingStarted();
                        //Rs2Antiban.takeMicroBreakByChance();
                        break;
                    case SURVIVAL_GUIDE:
                        SurvivalGuide();
                        //Rs2Antiban.takeMicroBreakByChance();
                        break;
                    case COOKING_GUIDE:
                        CookingGuide();
                        //Rs2Antiban.takeMicroBreakByChance();
                        break;
                    case QUEST_GUIDE:
                        QuestGuide();
                        //Rs2Antiban.takeMicroBreakByChance();
                        break;
                    case MINING_GUIDE:
                        MiningGuide();
                        //Rs2Antiban.takeMicroBreakByChance();
                        break;
                    case COMBAT_GUIDE:
                        CombatGuide();
                        //Rs2Antiban.takeMicroBreakByChance();
                        break;
                    case BANKER_GUIDE:
                        BankerGuide();
                        //Rs2Antiban.takeMicroBreakByChance();
                        break;
                    case PRAYER_GUIDE:
                        PrayerGuide();
                        //Rs2Antiban.takeMicroBreakByChance();
                        break;
                    case MAGE_GUIDE:
                        MageGuide();
                        break;
                    case FINISHED:
                        shutdown();
                        break;
                }
            } catch (Exception ex) {
                System.out.println(ex.getMessage());
            }
        }, 0, 600, TimeUnit.MILLISECONDS);
        return true;
    }

    @Override
    public void shutdown() {
        super.shutdown();
        //Rs2Antiban.resetAntibanSettings();
    }

    private boolean isNameCreationVisible() {
        return Rs2Widget.isWidgetVisible(NameCreation, 2);
    }

    private boolean isCharacterCreationVisible() {
        return Rs2Widget.isWidgetVisible(CharacterCreation, 4);
    }

    public void CalculateStatus() {
        if (isNameCreationVisible()) {
            status = Status.NAME;
        } else if (isCharacterCreationVisible()) {
            status = Status.CHARACTER;
        } else if (Microbot.getVarbitPlayerValue(281) < 10) {
            status = Status.GETTING_STARTED;
        } else if (Microbot.getVarbitPlayerValue(281) >= 10 && Microbot.getVarbitPlayerValue(281) < 120) {
            status = Status.SURVIVAL_GUIDE;
        } else if (Microbot.getVarbitPlayerValue(281) >= 120 && Microbot.getVarbitPlayerValue(281) < 200) {
            status = Status.COOKING_GUIDE;
        } else if (Microbot.getVarbitPlayerValue(281) >= 200 && Microbot.getVarbitPlayerValue(281) <= 250) {
            status = Status.QUEST_GUIDE;
        } else if (Microbot.getVarbitPlayerValue(281) >= 260 && Microbot.getVarbitPlayerValue(281) <= 360) {
            status = Status.MINING_GUIDE;
        } else if (Microbot.getVarbitPlayerValue(281) > 360 && Microbot.getVarbitPlayerValue(281) < 510) {
            status = Status.COMBAT_GUIDE;
        } else if (Microbot.getVarbitPlayerValue(281) >= 510 && Microbot.getVarbitPlayerValue(281) < 540) {
            status = Status.BANKER_GUIDE;
        } else if (Microbot.getVarbitPlayerValue(281) >= 540 && Microbot.getVarbitPlayerValue(281) < 610) {
            status = Status.PRAYER_GUIDE;
        } else if (Microbot.getVarbitPlayerValue(281) >= 610 && Microbot.getVarbitPlayerValue(281) < 1000) {
            status = Status.MAGE_GUIDE;
        } else if (Microbot.getVarbitPlayerValue(281) == 1000) {
            status = Status.FINISHED;
        }
    }

    public void RandomizeCharacter() {
        if (randomizeCounter >= randomizeLimit) {
            Rs2Widget.clickWidget(CharacterCreation, 74); // confirm Button
            Rs2Random.waitEx(1200, 300);
            sleepUntil(() -> !isCharacterCreationVisible());
        }

        int randomIndex = (int) Math.floor(Math.random() * CharacterCreation_Arrows.length);
        int item = CharacterCreation_Arrows[randomIndex];
        item += Math.random() < 0.8 ? 2 : 3; // Select Up / Down Arrow for random index
        Widget widget = Rs2Widget.getWidget(CharacterCreation, item);

        for (int i = 0; i < Rs2Random.between(1, 6); i++) {
            Rs2Widget.clickWidget(widget.getId());
            Rs2Random.waitEx(450, 250);
        }

        randomizeCounter++;
    }

    public void GettingStarted() {
        var npc = Rs2Npc.getNpc(NpcID.GIELINOR_GUIDE);

        if (hasContinue()) return;

        if (Microbot.getVarbitPlayerValue(281) < 3) {
            if (isInDialogue()) {
                Rs2Keyboard.typeString(Integer.toString(Rs2Random.between(1, 3)));
                return;
            }

            if (Rs2Npc.interact(npc, "Talk-to")) {
                sleepUntil(Rs2Dialogue::isInDialogue);
            }
        } else if (Microbot.getVarbitPlayerValue(281) < 8) {
            System.out.println("we're below 8");

            if (!toggledSettings) {
                if (firstRun) {Microbot.log("about to press settings widget");
                    sleep(1200);
                    Rs2Widget.clickWidget(10747945); //the settings widget?
                    Microbot.log("just pressed settings widget");
                    sleep(1200);
                    System.out.println("yeet");
                    // Ensure "Display" widget is clicked first
                    Rs2Reflection.invokeMenu(
                            -1,
                            7602244,
                            MenuAction.CC_OP.getId(),
                            1,
                            -1,
                            "Display",
                            "",
                            0, 0
                    );
                    sleep(5000); // Short delay to allow display menu to open
                    // Click "Resizable - Modern layout"
                    var widget = Rs2Widget.findWidget("Resizable - Modern layout");
                    System.out.println("Skeet");

                    if (widget != null) {
                        System.out.println("Got widget");


                        try {
                            System.out.println("Bounds: " + widget.getBounds());
                        } catch (Exception e) {
                            System.out.println("Exception on getBounds: " + e.getMessage());
                        }

                        try {
                            var canvas = widget.getCanvasLocation();
                            System.out.println("Canvas Location: " + canvas);
                        } catch (Exception e) {
                            System.out.println("Exception on getCanvasLocation: " + e.getMessage());
                        }
                    }

                    try {
                        var canvas = widget.getCanvasLocation();
                        System.out.println("Canvas Location: " + canvas);
                        Microbot.getMouse().click(canvas);
                        System.out.println("Clicked widget canvas location");
                    } catch (Exception e) {
                        System.out.println("Exception on getCanvasLocation: " + e.getMessage());
                    }
                    sleep(5000);
                    var widget2 = Rs2Widget.findWidget("Fixed - Classic layout");
                    if (widget2 != null) {
                        Microbot.getMouse().click(widget2.getCanvasLocation());
                    }

                    System.out.println("leet");
                    if (Rs2Tab.getCurrentTab() != InterfaceTab.SETTINGS) {Rs2Tab.switchToSettingsTab();}
                    sleep(5000);
                    Rs2Widget.clickWidget(10747945);
                    boolean clicked = Rs2Widget.clickWidget("All settings", true);
                    System.out.println("[TutorialIsland] Attempted to click 'All settings' button by text: " + clicked);
                    toggledSettings = clicked;
                    Rs2Random.waitEx(3600, 300);
                    Microbot.log("before hitting searchbar");
                    sleep(3200);
                    Rs2Widget.clickWidget(SETTINGS_SEARCHBAR);
                    sleep(3200);
                    Microbot.log("typing trade");
                    Rs2Keyboard.typeString("trade");
                    sleep(3200);
                    Rs2Widget.clickWidget("Accept trade delay");
                    sleep(1200);
                    Rs2Random.waitEx(3600, 300);
                    for (int i = 0; i < 10; i++) {
                        Rs2Keyboard.keyPress(KeyEvent.VK_BACK_SPACE);
                        sleep(50, 250); // Optional: small delay to mimic human input
                    }
                    sleep(1200);
                    hideRoofs(false);
                    sleep(1200);
                    for (int i = 0; i < 10; i++) {
                        Rs2Keyboard.keyPress(KeyEvent.VK_BACK_SPACE);
                        sleep(50, 250); // Optional: small delay to mimic human input
                    }
                    sleep(1200);
                    disableLevelUpNotifications(true);
                    sleep(1200);
                    for (int i = 0; i < 10; i++) {
                        Rs2Keyboard.keyPress(KeyEvent.VK_BACK_SPACE);
                        sleep(50, 250); // Optional: small delay to mimic human input
                    }

                    sleep(1200);
                    firstRun = false;
                    return;
                }

            }

            if (plugin.isToggleMusic() && !toggledMusic) {
                turnOffMusic();
                Rs2Random.waitEx(3600, 300);
                Rs2Widget.clickWidget(SETTINGS_SEARCHBAR);
                sleep(1200);
                toggledMusic = true;
                Rs2Random.waitEx(1200, 300);
                return;
            }

            Rs2Camera.setZoom(Rs2Random.between(400, 450));
            Rs2Random.waitEx(300, 100);
            Rs2Camera.setPitch(280);

            sleepUntil(() -> Rs2Camera.getPitch() > 250);

            if (Rs2Npc.interact(npc, "Talk-to")) {
                sleepUntil(Rs2Dialogue::isInDialogue);
            }

        } else {
            if (Rs2Npc.interact(npc, "Talk-to")) {
                sleepUntil(Rs2Dialogue::isInDialogue);
            }
        }
    }

    public void SurvivalGuide() {
        var npc = Rs2Npc.getNpc(NpcID.SURVIVAL_EXPERT);

        if (Microbot.getVarbitPlayerValue(281) == 10 || Microbot.getVarbitPlayerValue(281) == 20 || Microbot.getVarbitPlayerValue(281) == 60) {
            if (!Rs2Npc.hasLineOfSight(npc)) {
                Rs2Walker.walkTo(npc.getWorldLocation(), 4);
                Rs2Player.waitForWalking();
            }
            if (Rs2Npc.interact(npc, "talk-to")) {
                sleepUntil(Rs2Dialogue::isInDialogue);
            }
        } else if (Microbot.getVarbitPlayerValue(281) < 40) {
            Rs2Random.waitEx(1200, 300);
            var widget = Rs2Widget.findWidget("Inventory", true);
            Rs2Widget.clickWidget(widget); // switchToInventoryTab
            Rs2Random.waitEx(1200, 300);
        } else if (Microbot.getVarbitPlayerValue(281) < 50) {
            fishShrimp();
        } else if (Microbot.getVarbitPlayerValue(281) < 70) {
            var widget = Rs2Widget.findWidget("Skills", true);
            Rs2Widget.clickWidget(widget); // switchToSkillsTab
            Rs2Random.waitEx(1200, 300);
            if (Rs2Npc.interact(npc, "talk-to")) {
                sleepUntil(Rs2Dialogue::isInDialogue);
            }
        } else if (Microbot.getVarbitPlayerValue(281) <= 90) {
            if (!Rs2Inventory.hasItem("Bronze Axe") || !Rs2Inventory.hasItem("Tinderbox")) {
                if (Rs2Npc.interact(npc, "talk-to")) {
                    sleepUntil(Rs2Dialogue::isInDialogue);
                }
                return;
            }
            if (!Rs2Inventory.contains("Raw shrimps")) {
                fishShrimp();
                return;
            }
            if (!Rs2Inventory.contains("Logs") && (!Rs2GameObject.exists(ObjectID.FIRE_26185) || Rs2Player.getRealSkillLevel(Skill.WOODCUTTING) == 0)) {
                CutTree();
                return;
            }
            if (!Rs2GameObject.exists(ObjectID.FIRE_26185)) {
                LightFire();
                return;
            }
            Rs2Inventory.useItemOnObject(ItemID.RAW_SHRIMPS_2514, ObjectID.FIRE_26185);
        }
    }

    public void MageGuide() {
        var npc = Rs2Npc.getNpc(NpcID.MAGIC_INSTRUCTOR);

        if (Microbot.getVarbitPlayerValue(281) == 610 || Microbot.getVarbitPlayerValue(281) == 620) {
            WorldPoint worldPoint = new WorldPoint(3141, 3088, 0);
            WorldPoint targetPoint = (npc != null) ? npc.getWorldLocation() : worldPoint;
            int distance = Rs2Player.distanceTo(targetPoint);

            if (distance > 8) {
                Rs2Walker.walkTo(targetPoint, 8);
            } else {
                if (Rs2Npc.interact(npc, "Talk-to")) {
                    sleepUntil(Rs2Dialogue::isInDialogue);
                }
            }
        } else if (Microbot.getVarbitPlayerValue(281) == 630) {
            var widget = Rs2Widget.findWidget("Magic", true);
            Rs2Widget.clickWidget(widget); // switchToMagicTab
            Rs2Random.waitEx(1200, 300);
        } else if (Microbot.getVarbitPlayerValue(281) == 640) {
            if (Rs2Npc.interact(npc, "Talk-to")) {
                sleepUntil(Rs2Dialogue::isInDialogue);
            }
        } else if (Microbot.getVarbitPlayerValue(281) == 650) {
            Rs2SpellBookSettings.toggleIconResizing(false);
            Rs2NpcModel chicken = Rs2Npc.getNpcs("chicken").findFirst().orElse(null);
            walkToArea();
            Rs2Magic.castOn(MagicAction.WIND_STRIKE, chicken);
        } else if (Microbot.getVarbitPlayerValue(281) == 670) {
            Rs2Dialogue.clickContinue();
            if (isInDialogue()) {
                if (Rs2Widget.hasWidget("Do you want to go to the mainland?")) {
                    Rs2Keyboard.typeString("1");
                    return;
                }
                if (hasSelectAnOption()) {
                    Widget widgetOptions = Rs2Widget.getWidget(219, 1);
                    Widget[] dynamicWidgetOptions = widgetOptions.getDynamicChildren();

                    for (int i = 0; i < dynamicWidgetOptions.length; i++) {
                        String optionText = dynamicWidgetOptions[i].getText();

                        if (optionText.contains("Yes, send me to the mainland") || optionText.contains("No, I'm not planning to do that")) {
                            Rs2Keyboard.typeString(String.valueOf(i));
                            break;
                        }
                    }
                }
            } else {
                if (Rs2Npc.interact(npc, "Talk-to")) {
                    sleepUntil(Rs2Dialogue::isInDialogue);
                }
            }
        }
    }

    List<WorldPoint> targetTiles = Arrays.asList(
            new WorldPoint(3138, 3091, 0),
            new WorldPoint(3139, 3091, 0),
            new WorldPoint(3140, 3091, 0)
    );

    public void walkToArea() {
        while (Microbot.isLoggedIn() && targetTiles.stream().noneMatch(tile -> tile.equals(Rs2Player.getWorldLocation()))) {
            // Pick a random tile from the list
            int index = ThreadLocalRandom.current().nextInt(targetTiles.size());
            WorldPoint destination = targetTiles.get(index);

            Rs2Walker.walkFastCanvas(destination);

            sleep(5000);

            if (targetTiles.stream().anyMatch(tile -> tile.equals(Rs2Player.getWorldLocation()))) {
                break;
            }
        }

    }

    public void PrayerGuide() {
        var npc = Rs2Npc.getNpc(NpcID.BROTHER_BRACE);

        if (Microbot.getVarbitPlayerValue(281) == 640 || Microbot.getVarbitPlayerValue(281) == 550 || Microbot.getVarbitPlayerValue(281) == 540) {
            Rs2Walker.walkTo(new WorldPoint(3124, 3106, 0));
            if (Rs2Npc.interact(npc, "Talk-to")) {
                sleepUntil(Rs2Dialogue::isInDialogue);
            }
        } else if (Microbot.getVarbitPlayerValue(281) == 560) {
            var widget = Rs2Widget.findWidget("Prayer", true);
            Rs2Widget.clickWidget(widget); // switchToPrayerTab
            Rs2Random.waitEx(1200, 300);
        } else if (Microbot.getVarbitPlayerValue(281) == 570) {
            if (Rs2Npc.interact(npc, "Talk-to")) {
                sleepUntil(Rs2Dialogue::isInDialogue);
            }
        } else if (Microbot.getVarbitPlayerValue(281) == 580) {
            var widget = Rs2Widget.findWidget("Friends list", true);
            Rs2Widget.clickWidget(widget); // switchToFriendsTab
            Rs2Random.waitEx(1200, 300);
        } else if (Microbot.getVarbitPlayerValue(281) == 600) {
            if (Rs2Npc.interact(npc, "Talk-to")) {
                sleepUntil(Rs2Dialogue::isInDialogue);
            }
        }
    }

    public void BankerGuide() {
        var npc = Rs2Npc.getNpc(NpcID.ACCOUNT_GUIDE);

        if (Microbot.getVarbitPlayerValue(281) == 510) {
            Rs2GameObject.interact(ObjectID.BANK_BOOTH_10083);
            sleepUntil(() -> Microbot.getVarbitPlayerValue(281) != 510);


        } else if (Microbot.getVarbitPlayerValue(281) == 520) {
            if (Rs2Widget.isWidgetVisible(289, 5)) {
                Widget widgetOptions = Rs2Widget.getWidget(289, 4);
                Widget[] dynamicWidgetOptions = widgetOptions.getDynamicChildren();

                for (Widget dynamicWidgetOption : dynamicWidgetOptions) {
                    String widgetText = dynamicWidgetOption.getText();

                    if (widgetText != null) {
                        if (widgetText.equalsIgnoreCase("Want more bank space?")) {
                            Rs2Widget.clickWidget(289, 7);
                            Rs2Random.waitEx(1200, 300);
                            break;
                        }
                    }
                }
            }

            Rs2Bank.closeBank();
            sleepUntil(() -> !Rs2Bank.isOpen());
            Rs2GameObject.interact(26815); //interactWithPollBooth
            sleepUntil(() -> Microbot.getVarbitPlayerValue(281) != 520);
        } else if (Microbot.getVarbitPlayerValue(281) == 525 || Microbot.getVarbitPlayerValue(281) == 530) {
            if (Rs2Widget.isWidgetVisible(310, 2)) {
                Widget widgetOptions = Rs2Widget.getWidget(310, 2);
                Widget[] dynamicWidgetOptions = widgetOptions.getDynamicChildren();

                for (Widget dynamicWidgetOption : dynamicWidgetOptions) {
                    String[] actionsText = dynamicWidgetOption.getActions();

                    if (actionsText != null) {
                        if (Arrays.stream(actionsText).anyMatch(at -> at.equalsIgnoreCase("close"))) {
                            Rs2Widget.clickWidget(dynamicWidgetOption);
                            Rs2Random.waitEx(1200, 300);
                            break;
                        }
                    }
                }
            }

            Rs2Walker.walkTo(npc.getWorldLocation(), 3);
            Rs2Player.waitForWalking();
            if (Rs2Npc.interact(npc, "Talk-to")) {
                sleepUntil(Rs2Dialogue::isInDialogue);
            }
        } else if (Microbot.getVarbitPlayerValue(281) == 531) {
            var widget = Rs2Widget.findWidget("Account Management", true);
            Rs2Widget.clickWidget(widget); // switchToAccountManagementTab
            Rs2Random.waitEx(1200, 300);
        } else if (Microbot.getVarbitPlayerValue(281) == 532) {
            if (Rs2Dialogue.isInDialogue()) {
                clickContinue();
                return;
            }
            if (Rs2Npc.interact(npc, "Talk-to")) {
                sleepUntil(Rs2Dialogue::isInDialogue);
            }
        }
    }

    public void CombatGuide() {
        var npc = Rs2Npc.getNpc(NpcID.COMBAT_INSTRUCTOR);

        if (Microbot.getVarbitPlayerValue(281) <= 370) {
            Rs2Walker.walkTo(new WorldPoint(Rs2Random.between(3106, 3108), Rs2Random.between(9508, 9510), 0));
            Rs2Player.waitForWalking();
            if (Rs2Npc.interact(npc, "Talk-to")) {
                sleepUntil(Rs2Dialogue::isInDialogue);
            }
        } else if (Microbot.getVarbitPlayerValue(281) <= 410) {
            if (isInDialogue()) {
                clickContinue();
                return;
            }
            var widget = Rs2Widget.findWidget("Worn Equipment", true);
            Rs2Widget.clickWidget(widget); // switchToEquipmentMenu
            Rs2Random.waitEx(1600, 400);
            Rs2Widget.clickWidget(387, 1); //openEquipmentStats
            sleepUntil(() -> Rs2Widget.getWidget(84, 1) != null);
            Rs2Random.waitEx(1900, 300);
            Rs2Widget.clickWidget("Bronze dagger");
            Rs2Random.waitEx(2400, 300);

            if (Rs2Widget.isWidgetVisible(84, 3)) {
                Widget widgetOptions = Rs2Widget.getWidget(84, 3);
                Widget[] dynamicWidgetOptions = widgetOptions.getDynamicChildren();

                for (Widget dynamicWidgetOption : dynamicWidgetOptions) {
                    String[] actionsText = dynamicWidgetOption.getActions();

                    if (actionsText != null) {
                        if (Arrays.stream(actionsText).anyMatch(at -> at.equalsIgnoreCase("close"))) {
                            Rs2Widget.clickWidget(dynamicWidgetOption);
                            Rs2Random.waitEx(1200, 300);
                            break;
                        }
                    }
                }
            }

            if (Rs2Npc.interact(npc, "Talk-to")) {
                sleepUntil(Rs2Dialogue::isInDialogue);
            }
        } else if (Microbot.getVarbitPlayerValue(281) == 500) {
            Rs2Walker.walkTo(new WorldPoint(3111, 9526, Rs2Player.getWorldLocation().getPlane()));
            Rs2Player.waitForWalking();
            Rs2GameObject.interact("Ladder", "Climb-up");
            sleepUntil(() -> Microbot.getVarbitPlayerValue(281) != 500);
        } else if (Microbot.getVarbitPlayerValue(281) == 480 || Microbot.getVarbitPlayerValue(281) == 490) {
            Rs2Inventory.wield("Shortbow");
            Rs2Random.waitEx(1900, 300);
            Rs2Inventory.wield("Bronze arrow");
            Rs2Random.waitEx(1900, 300);
            Rs2Walker.walkTo(new WorldPoint(3110, 9523, 0), 4);
            Rs2Player.waitForWalking();
            Microbot.log("ABOUT TO ATTACK RAT IN RANGED");
            Rs2Dialogue.clickContinue();
            sleep(1200);
            Rs2Dialogue.clickContinue();
            sleep(1800);
            walkToRandomAdjacentTile();
            sleep(1800);
            Rs2Npc.attack1("Giant rat");
            if (Rs2Player.getInteracting() != null) {
                sleepUntil(() -> Rs2Player.getInteracting() == null);
            }
            rangedAttackCounter++;
            if (rangedAttackCounter >= 20) {
                Microbot.log("Reached 20 ranged attack attempts. Logging out to reset npc list.");
                Rs2Player.logout();
                rangedAttackCounter = 0;
            }
        } else if (Microbot.getVarbitPlayerValue(281) == 470) {
            Rs2Walker.walkTo(npc.getWorldLocation());
            Rs2Player.waitForWalking();
            if (Rs2Npc.interact(npc, "Talk-to")) {
                sleepUntil(Rs2Dialogue::isInDialogue);
            }
        } else if (Microbot.getVarbitPlayerValue(281) >= 420) {
            if (Microbot.getClient().getLocalPlayer().isInteracting() || Rs2Player.isAnimating()) return;
            if (Rs2Equipment.isWearing("Bronze sword")) {
                var widget = Rs2Widget.findWidget("Combat Options", true);
                Rs2Widget.clickWidget(widget); // switchToQuestTab
                Rs2Random.waitEx(1200, 300);
                WorldPoint worldPoint = new WorldPoint(3105, 9517, 0);
                Rs2Walker.walkTo(worldPoint, 3);
                Rs2Player.waitForWalking();
                Rs2Npc.attack("Giant rat");
            } else {
                Rs2Tab.switchToInventoryTab();
                Rs2Random.waitEx(600, 100);
                Rs2Inventory.wield("Bronze sword");
                Rs2Random.waitEx(600, 100);
                Rs2Inventory.wield("Wooden shield");
            }
        }
    }

    public void walkToRandomAdjacentTile() {
        WorldPoint currentTile = Rs2Player.getWorldLocation();
        List<WorldPoint> adjacentTiles = new ArrayList<>();

        // Add 4 orthogonally adjacent tiles
        adjacentTiles.add(new WorldPoint(currentTile.getX() + 1, currentTile.getY(), currentTile.getPlane()));
        adjacentTiles.add(new WorldPoint(currentTile.getX() - 1, currentTile.getY(), currentTile.getPlane()));
        adjacentTiles.add(new WorldPoint(currentTile.getX(), currentTile.getY() + 1, currentTile.getPlane()));
        adjacentTiles.add(new WorldPoint(currentTile.getX(), currentTile.getY() - 1, currentTile.getPlane()));

        // Shuffle to randomize
        Collections.shuffle(adjacentTiles);

        for (WorldPoint tile : adjacentTiles) {
                Rs2Walker.walkFastCanvas(tile);
                break;
        }
    }

    public void MiningGuide() {
        var npc = Rs2Npc.getNpc(NpcID.MINING_INSTRUCTOR);

        if (Microbot.getVarbitPlayerValue(281) == 260) {
            Rs2Walker.walkTo(new WorldPoint(Rs2Random.between(3082, 3085), Rs2Random.between(9502, 9505), 0));
            if (Rs2Npc.interact(npc, "Talk-to")) {
                sleepUntil(Rs2Dialogue::isInDialogue);
            }
        } else {
            if (Rs2Inventory.contains("Bronze dagger")) {
                Rs2GameObject.interact(ObjectID.GATE_9718, "Open");
                sleepUntil(() -> Microbot.getVarbitPlayerValue(281) > 360);
                return;
            }
            if (Rs2Inventory.contains("Bronze bar") && Rs2Inventory.contains("Hammer")) {
                Rs2GameObject.interact("Anvil", "Smith");
                sleepUntil(Rs2Widget::isSmithingWidgetOpen);
                Rs2Widget.clickWidget(312, 9); // Smith Bronze Dagger
                Rs2Random.waitEx(1200, 300);
                sleepUntil(() -> Rs2Inventory.contains("Bronze dagger") && !Rs2Player.isAnimating(1800));
                return;
            }
            if (Rs2Inventory.contains("Bronze bar") && !Rs2Inventory.contains("Hammer")) {
                if (Rs2Npc.interact(npc, "Talk-to")) {
                    sleepUntil(Rs2Dialogue::isInDialogue);
                }
                return;
            }
            if (Rs2Inventory.contains("Bronze pickaxe") && (!Rs2Inventory.contains("Copper ore") || !Rs2Inventory.contains("Tin ore"))) {
                List<Integer> rockIds = new ArrayList<>();
                if (!Rs2Inventory.contains("Copper ore")) {
                    rockIds.add(ObjectID.COPPER_ROCKS);
                }
                if (!Rs2Inventory.contains("Tin ore")) {
                    rockIds.add(ObjectID.TIN_ROCKS);
                }

                Collections.shuffle(rockIds);
                int rockId = rockIds.get(0);

                Rs2GameObject.interact(rockId, "Mine");
                sleepUntil(() -> {
                    if (rockId == ObjectID.COPPER_ROCKS) {
                        return Rs2Inventory.contains("Copper ore") && !Rs2Player.isAnimating(1800);
                    } else {
                        return Rs2Inventory.contains("Tin ore") && !Rs2Player.isAnimating(1800);
                    }
                });
            } else if (Rs2Inventory.contains("Copper ore") && Rs2Inventory.contains("Tin ore")) {
                int[] ores = {ItemID.TIN_ORE, ItemID.COPPER_ORE};
                Collections.shuffle(Arrays.asList(ores));
                Rs2Inventory.useItemOnObject(ores[0], ObjectID.FURNACE_10082);
                sleepUntil(() -> Rs2Inventory.contains("Bronze bar") && !Rs2Player.isAnimating(1800));
            }
        }
    }

    public void QuestGuide() {
        var npc = Rs2Npc.getNpc(NpcID.QUEST_GUIDE);

        if (Microbot.getVarbitPlayerValue(281) == 200 || Microbot.getVarbitPlayerValue(281) == 210) {
            Rs2Walker.walkTo(new WorldPoint(Rs2Random.between(3083, 3086), Rs2Random.between(3127, 3129), 0));
            Rs2GameObject.interact(9716, "Open");
            Rs2Random.waitEx(1200, 300);
        } else if (Microbot.getVarbitPlayerValue(281) == 220 || Microbot.getVarbitPlayerValue(281) == 240) {
            Rs2Npc.interact(npc, "Talk-to");
            sleepUntil(Rs2Dialogue::isInDialogue);
        } else if (Microbot.getVarbitPlayerValue(281) == 230) {
            var widget = Rs2Widget.findWidget("Quest List", true);
            Rs2Widget.clickWidget(widget); // switchToQuestTab
            Rs2Random.waitEx(1200, 300);
        } else {
            Rs2Tab.switchToInventoryTab();
            Rs2Random.waitEx(600, 100);
            Rs2GameObject.interact(9726, "Climb-down");
            Rs2Random.waitEx(2400, 100);
        }
    }

    public void CookingGuide() {
        var npc = Rs2Npc.getNpc(NpcID.MASTER_CHEF);

        if (Microbot.getVarbitPlayerValue(281) == 120) {
            Rs2Random.waitEx(1200, 300);
            Rs2Keyboard.keyPress(KeyEvent.VK_ESCAPE);
            Rs2GameObject.interact(ObjectID.GATE_9470, "Open");
            sleepUntil(() -> Microbot.getVarbitPlayerValue(281) != 120);
        } else if (Microbot.getVarbitPlayerValue(281) == 130) {
            Rs2GameObject.interact(ObjectID.DOOR_9709, "Open");
            sleepUntil(() -> Microbot.getVarbitPlayerValue(281) != 130);
        } else if (Microbot.getVarbitPlayerValue(281) == 140) {
            if (Rs2Npc.interact(npc, "Talk-to")) {
                sleepUntil(Rs2Dialogue::isInDialogue);
            }
        } else if (Microbot.getVarbitPlayerValue(281) >= 150 && Microbot.getVarbitPlayerValue(281) < 200) {
            if (!Rs2Inventory.contains("Bread dough") && !Rs2Inventory.contains("Bread")) {
                Rs2Inventory.combine("Bucket of water", "Pot of flour");
                sleepUntil(() -> Rs2Inventory.contains("Dough"), 2000);
            } else if (Rs2Inventory.contains("Bread dough")) {
                Rs2Inventory.interact("Bread dough");
                Rs2GameObject.interact(9736, "Use");
                sleepUntil(() -> Rs2Inventory.contains("Bread"));
            } else if (Rs2Inventory.contains("Bread")) {
                if (Rs2GameObject.interact(9710, "Open")) {
                    Rs2Random.waitEx(2400, 100);
                }
            }
        }
    }

    public void LightFire() {
        if (Rs2Player.isStandingOnGameObject()) {
            WorldPoint nearestWalkable = Rs2Tile.getNearestWalkableTileWithLineOfSight(Rs2Player.getWorldLocation());
            Rs2Walker.walkFastCanvas(nearestWalkable);
            Rs2Player.waitForWalking();
        }
        Rs2Inventory.combine("Logs", "Tinderbox");
        sleepUntil(() -> !Rs2Inventory.hasItem("Logs") && !Rs2Player.isAnimating(2400));
    }

    public void CutTree() {
        Rs2GameObject.interact("Tree", "Chop down");
        sleepUntil(() -> Rs2Inventory.hasItem("Logs") && !Rs2Player.isAnimating(2400));
    }

    public void fishShrimp() {
        Rs2Npc.interact(NpcID.FISHING_SPOT_3317, "Net");
        sleepUntil(() -> Rs2Inventory.contains("Raw shrimps"));
    }

    enum Status {
        NAME,
        CHARACTER,
        GETTING_STARTED,
        SURVIVAL_GUIDE,
        COOKING_GUIDE,
        QUEST_GUIDE,
        MINING_GUIDE,
        COMBAT_GUIDE,
        BANKER_GUIDE,
        PRAYER_GUIDE,
        IRONMAN_GUIDE,
        MAGE_GUIDE,
        FINISHED
    }
}
