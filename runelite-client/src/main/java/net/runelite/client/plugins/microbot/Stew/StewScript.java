package net.runelite.client.plugins.microbot.Stew;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.google.inject.Inject;
import net.runelite.api.GameState;
import net.runelite.api.MenuAction;
import net.runelite.api.clan.ClanChannel;
import net.runelite.api.clan.ClanChannelMember;
import net.runelite.api.clan.ClanRank;
import net.runelite.api.coords.WorldArea;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.plugins.microbot.Microbot;
import net.runelite.client.plugins.microbot.Script;
import net.runelite.client.plugins.microbot.globval.enums.InterfaceTab;
import net.runelite.client.plugins.microbot.util.bank.Rs2Bank;
import net.runelite.client.plugins.microbot.util.dialogues.Rs2Dialogue;
import net.runelite.client.plugins.microbot.util.gameobject.Rs2GameObject;
import net.runelite.client.plugins.microbot.util.inventory.Rs2Inventory;
import net.runelite.client.plugins.microbot.util.keyboard.Rs2Keyboard;
import net.runelite.client.plugins.microbot.util.math.Rs2Random;
import net.runelite.client.plugins.microbot.util.npc.Rs2Npc;
import net.runelite.client.plugins.microbot.util.player.Rs2Player;
import net.runelite.client.plugins.microbot.util.player.Rs2PlayerModel;
import net.runelite.client.plugins.microbot.util.reflection.Rs2Reflection;
import net.runelite.client.plugins.microbot.util.shop.Rs2Shop;
import net.runelite.client.plugins.microbot.util.tabs.Rs2Tab;
import net.runelite.client.plugins.microbot.util.widget.Rs2Widget;

import java.awt.event.KeyEvent;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static net.runelite.api.gameval.ItemID.*;
import static net.runelite.api.gameval.ItemID.Cert.BURNT_STEW;
import static net.runelite.api.gameval.VarbitID.TRADE_DELAY_DISABLED;
import static net.runelite.client.plugins.microbot.util.settings.Rs2Settings.*;
import static net.runelite.client.plugins.microbot.util.walker.Rs2Walker.walkFastCanvas;
import static net.runelite.client.plugins.microbot.util.walker.Rs2Walker.walkTo;
public class StewScript extends Script {

    @Inject
    StewPlugin plugin;

    public static boolean test = false;
    public static final WorldArea MULE_AREA = new WorldArea(3318, 3284, 18, 41, 0);;
    public static final WorldArea GE_AREA = new WorldArea(3133, 3452, 69, 68, 0);
    public static final WorldArea FALADOR_AREA = new WorldArea(2923, 3299, 154, 107, 0);
    public static final WorldArea FALADOR_SHOP_AREA = new WorldArea(2953, 3385, 8, 6, 0);
    public static final WorldArea LUMBRIDGE_AREA = new WorldArea(3189, 3183, 63, 62, 0);
    public static final WorldArea WIZARD_SKIP_AREA = new WorldArea(3222, 3446, 27, 27, 0);


    private boolean shortbow = false;
    private boolean muled = false;
    private boolean finalCall  = false;
    public static WorldPoint MULE = new WorldPoint(3329, 3300,0);
    public static WorldPoint CLAN_HALL_ENTRANCE = new WorldPoint(3183, 3471,0);
    public static WorldPoint SKIP_WIZARDS = new WorldPoint (3243, 3464,0);
    public static WorldPoint FALADOR_SHOP = new WorldPoint(2958, 3387,0);

    private Rs2PlayerModel highRankMemberModel;
    private volatile boolean cachedHighRankResult = false;
    private long lastCheckTime = 0;
    private static final long CHECK_INTERVAL = 5000; // 5 seconds
    private int PORTAL_ID_GE = 41724;

    public int targetWorldMule = 398;
    private final Gson gson = new Gson();
    private static final String INVITE_LIST_FILE = System.getProperty("user.home") + File.separator + ".runelite" + File.separator + "invite_list.json";
    private static final String DONE_FILE = System.getProperty("user.home") + File.separator + ".runelite" + File.separator + "finished_accounts.json";
    private Set<String> doneAccounts;


    public boolean run(StewConfig config) {
        Microbot.enableAutoRunOn = false;
        doneAccounts = loadDoneAccounts();
        mainScheduledFuture = scheduledExecutorService.scheduleWithFixedDelay(() -> {
            try {
                if (config.trader()) return;
                if (config.clanInviter()) return;
                if (Microbot.cook) {Microbot.log("Cook is true"); return;}
                if (!super.run()) {
                    System.out.println("super run is not true stew"); return;}
                if (!Rs2Player.hasCompletedTutorialIsland()) {
                    System.out.println("player not completed tut island"); return;}
                if (Microbot.clanHall) {clanHallMethod(); return;}
                if (LUMBRIDGE_AREA.contains(Rs2Player.getWorldLocation())
                        && Rs2Inventory.contains(BURNT_STEW)) {Microbot.goToShop = true;}
                if (Microbot.goToShop) {goToShopMethod(); return;}
                if (checkInventoryAndSetFlags()) {Microbot.log("Flag setter triggered, has food or food certificates in inventory"); return;}
                if (LUMBRIDGE_AREA.contains(Rs2Player.getWorldLocation()) && !shortbow){
                    Rs2Inventory.equip(SHORTBOW);
                    switchToFixed();
                    addBotToInviteList(Rs2Player.getLocalPlayer().getName());
                    walkTo(MULE);
                    shortbow = true;
                }
                if (shortbow && !muled && !MULE_AREA.contains(Rs2Player.getWorldLocation())) {
                    walkTo(MULE);}
                if (!muled && MULE_AREA.contains(Rs2Player.getWorldLocation())) {
                    if (Microbot.getClient().getWorld() != targetWorldMule) {
                        Microbot.hopToWorld(targetWorldMule);}
                    if (!Rs2Inventory.contains(1922)) {
                        if (Rs2Player.getWorldLocation().distanceTo(MULE) > 8) {
                            walkTo(MULE);
                        }
                        if (Rs2Player.getWorldLocation().distanceTo(MULE) > 5) {
                            walkFastCanvas(MULE);
                        }
                        if (checkForHighRankMembers() && !Rs2Dialogue.isInDialogue()) {
                            String targetPlayer = highRankMemberModel.getPlayer().getName();
                            WorldPoint location = highRankMemberModel.getPlayer().getWorldLocation();
                            int distance = Rs2Player.distanceTo(location);
                            Microbot.log("High rank member: " + targetPlayer + " at distance: " + distance);
                            if (!targetPlayer.equalsIgnoreCase(Microbot.getClient().getLocalPlayer().getName())) {
                                if (Rs2Widget.getWidget(21954561) == null) {
                                    Rs2Player.trade(highRankMemberModel);
                                }
                                sleepUntil(() -> Rs2Widget.getWidget(21954561) != null, 2000);
                                Microbot.log("no instant trade window after 2 seconds, trading all admins");
                                if(Rs2Widget.getWidget(21954561) == null) tradeAllHighRankMembersExceptFirst(); Microbot.log("all admins have been traded with, or trade window showed up");
                                sleep(2500);
                                Microbot.log("32.5 seconds waiting for trade window sleep before returning");
                                sleepUntil(() -> Rs2Widget.getWidget(21954561) != null, 30000);
                                if (Rs2Widget.getWidget(21954561) != null)
                                {
                                    Microbot.log("Trade window found! Waiting for other player to accept");
                                    boolean accepted = sleepUntil(StewScript::otherPlayerAcceptedSafe, 300000);

                                    if (accepted) {
                                        Microbot.log("Other player accepted - continuing with trade in 5 seconds");
                                        sleep(5000);
                                        Rs2Widget.clickWidget(21954570);
                                        Microbot.log("sent Click first accept");
                                        // Wait until first accept widget disappears
                                        sleepUntil(() -> Rs2Widget.getWidget(21954570) == null, 120000); // wait up to 5 seconds
                                        Rs2Widget.clickWidget(21889049);
                                        Microbot.log("sent click second accept");
                                        // Wait until second accept widget disappears
                                        sleepUntil(() -> Rs2Widget.getWidget(21889049) == null, 120000);
                                        // Continue with your trading logic here
                                    } else {
                                        Microbot.log("Timed out after 5 minutes - other player didn't accept");
                                        return; // or whatever cleanup you need
                                    }
                                }

                            }

                        }

                        if (Rs2Dialogue.isInDialogue()) {
                            Rs2Dialogue.keyPressForDialogueOption(1); //this should be accepting into a clan
                            sleep(10000);
                            boolean isInClan = Rs2Player.getPlayers(Rs2PlayerModel::isClanMember, true)
                                    .findAny()
                                    .isPresent();
                            if (isInClan) {
                                Microbot.log("I'm in clan, entering chat channel");
                                enterClanChannel();
                                sleep(5000);
                            }
                        }
                    }
                    boolean isInClan = Rs2Player.getPlayers(Rs2PlayerModel::isClanMember, true)
                            .findAny()
                            .isPresent();


                    if (isInClan && Rs2Inventory.contains(1922)) {
                        Microbot.clanHall = true;
                        muled = true;
                        Microbot.log("IS IN CLAN AND CERTIFICATE IN INVENTORY, ATTEMPTING LOGOUT");
                        Rs2Player.logout(); //gets them out of mule world
                        sleepUntil(() -> Microbot.getClient().getGameState() == GameState.LOGIN_SCREEN, 10000);
                        if (Microbot.getClient().getGameState() != GameState.LOGIN_SCREEN){Rs2Player.logout();}
                        sleepUntil(() -> Microbot.getClient().getGameState() == GameState.LOGIN_SCREEN, 60500 * 5);
                        return;
                    }

                    return;
                } else {Microbot.log("Have muled or not registering mule area, running sorter command");
                if (FALADOR_SHOP_AREA.contains(Rs2Player.getWorldLocation()) && Rs2Inventory.contains(BURNT_STEW)){
                    Microbot.goToShop = true;
                }}

                if (finalCall)
                {
                    Rs2Player.logout();
                    shutdown();
                }

                long startTime = System.currentTimeMillis();
                long endTime = System.currentTimeMillis();
                long totalTime = endTime - startTime;
                Microbot.log("Total time for loop " + totalTime);

            } catch (Exception ex) {
                System.out.println(ex.getMessage());
            }
        }, 0, 1000, TimeUnit.MILLISECONDS);
        return true;
    }

    public void tradeAllHighRankMembersExceptFirst() {
        ClanChannel clanChannel = Microbot.getClient().getClanChannel();
        if (clanChannel == null) return;

        List<ClanChannelMember> members = clanChannel.getMembers();

        List<Rs2PlayerModel> adminPlayers = Rs2Player.getPlayers(p -> {
            String name = p.getPlayer().getName();
            return members.stream().anyMatch(m ->
                    m.getName().equalsIgnoreCase(name) &&
                            m.getRank().getRank() == ClanRank.ADMINISTRATOR.getRank());
        }, true).collect(Collectors.toList());

        if (adminPlayers.size() < 2) return;

        for (int i = 1; i < adminPlayers.size(); i++) {
            Rs2PlayerModel admin = adminPlayers.get(i);
            String targetName = admin.getPlayer().getName();

            if (targetName.equalsIgnoreCase(Microbot.getClient().getLocalPlayer().getName())) {
                continue;
            }

            if (Rs2Dialogue.isInDialogue()) {
                Microbot.log("In dialogue, stopping admin trade loop.");
                break;
            }

            Microbot.log("Attempting trade with admin: " + targetName);
            if (Rs2Widget.getWidget(21954561) == null) {
                Rs2Player.trade(admin);
            }

            // Wait a short time to see if trade window opens from their response
            boolean tradeOpened = sleepUntil(() -> Rs2Widget.getWidget(21954561) != null, 2000);

            if (tradeOpened) {
                Microbot.log("Trade opened by " + targetName + ", stopping further admin trade attempts.");
                break; // Stop trading others to avoid canceling the current trade
            }

            Microbot.log("No trade response from " + targetName + ", trying next admin...");
        }
    }

    private void enterClanChannel1() {
        ClanChannel clanChannel = Microbot.getClient().getClanChannel();
        if (clanChannel == null) {
            Microbot.log("Clan channel is null");
            Rs2Tab.switchToGroupingTab();
            sleep(2400);
            Rs2Reflection.invokeMenu(
                    -1,                  // param0 (usually -1 for top-level buttons)
                    46333955,             // param1 (widget ID)
                    MenuAction.CC_OP.getId(), // opcode for interface actions
                    1,                   // identifier (button index)
                    -1,                  // itemId
                    "Your Clan", // option
                    "",                  // target text
                    0, 0                 // x, y (mouse pos, often ignored)
            );
            sleep(2400);
            Microbot.log("now trying invoke menu");
            Rs2Reflection.invokeMenu(
                    -1,                  // param0 (usually -1 for top-level buttons)
                    45940744,             // param1 (widget ID)
                    MenuAction.CC_OP.getId(), // opcode for interface actions
                    1,                   // identifier (button index)
                    -1,                  // itemId
                    "Chat", // option
                    "",                  // target text
                    0, 0                 // x, y (mouse pos, often ignored)
            );
            sleep(10000);
            Microbot.log("Switched to tab and smacked the chat button");
        }
    }

    private void enterClanChannel() {
        ClanChannel clanChannel = Microbot.getClient().getClanChannel();
        if (clanChannel == null) {
            Microbot.log("Clan channel is null");
            Rs2Tab.switchToGroupingTab();
            sleep(2400);
            Rs2Reflection.invokeMenu(
                    -1,                  // param0 (usually -1 for top-level buttons)
                    46333955,             // param1 (widget ID)
                    MenuAction.CC_OP.getId(), // opcode for interface actions
                    1,                   // identifier (button index)
                    -1,                  // itemId
                    "Your Clan", // option
                    "",                  // target text
                    0, 0                 // x, y (mouse pos, often ignored)
            );
            sleep(2400);
            Microbot.log("now trying invoke menu");
            Rs2Reflection.invokeMenu(
                    -1,                  // param0 (usually -1 for top-level buttons)
                    45940744,             // param1 (widget ID)
                    MenuAction.CC_OP.getId(), // opcode for interface actions
                    1,                   // identifier (button index)
                    -1,                  // itemId
                    "Chat", // option
                    "",                  // target text
                    0, 0                 // x, y (mouse pos, often ignored)
            );
            sleep(10000);
            sleep(5000);
            Microbot.log("now trying invoke menu");
            Rs2Reflection.invokeMenu(
                    -1,                  // param0 (usually -1 for top-level buttons)
                    45940744,             // param1 (widget ID)
                    MenuAction.CC_OP.getId(), // opcode for interface actions
                    1,                   // identifier (button index)
                    -1,                  // itemId
                    "Chat", // option
                    "",                  // target text
                    0, 0                 // x, y (mouse pos, often ignored)
            );
            Microbot.log("tried two attempts with a 15 second sleep inbetween");
            sleep(10000);
        }
        if (clanChannel == null) {Microbot.log("Clan channel is still null after 10 seconds, sending single invoke"); enterClanChannel1();}
    }

    private void clanHallMethod(){
        if(MULE_AREA.contains(Rs2Player.getWorldLocation())) {
            walkTo(SKIP_WIZARDS);
            return;
        }
        if (WIZARD_SKIP_AREA.contains(Rs2Player.getWorldLocation())) {
            walkTo(CLAN_HALL_ENTRANCE);
            return;
        }
        if (GE_AREA.contains(Rs2Player.getWorldLocation()) && !Microbot.finishedCooking) {
            walkTo(CLAN_HALL_ENTRANCE); //just incase you're not close enough to interact with the portal
            if (Microbot.getClient().getWorld() == targetWorldMule) {Rs2Player.logout();}
                Rs2GameObject.interact(PORTAL_ID_GE);
            sleepUntil(Rs2Dialogue::isInDialogue);
            if (Rs2Dialogue.isInDialogue()){
                Rs2Dialogue.keyPressForDialogueOption(1); //this should be accepting into the clan hall
            }
            sleep(15000); // the clan hall should of loaded in now 30 seconds
            return;
        }

        if (!GE_AREA.contains(Rs2Player.getWorldLocation()) && !MULE_AREA.contains(Rs2Player.getWorldLocation())) {
            /// /assuming now you're in clan hall because you're not at the wider ge area or the mule spot
            Microbot.cook = true;
        }
    }

    public boolean checkInventoryAndSetFlags() {
        // Check if certificate is in inventory
        if (Rs2Inventory.contains(1922)) {
            Microbot.log("WE FOUND 1922 = BOWL OF WATER CERTIFICATE, NOW HOPPING");
            muled = true;
            Microbot.clanHall = true;
            Rs2Player.logout();
            sleepUntil(()-> Microbot.getClient().getGameState() == GameState.LOGIN_SCREEN, 10000);
            if (Microbot.getClient().getGameState() != GameState.LOGIN_SCREEN) {
                Rs2Player.logout();
                sleep(15000);
            }
            if (Microbot.getClient().getGameState() != GameState.LOGIN_SCREEN) {
            List<Integer> f2pWorlds = Arrays.asList(
                    301, 308, 316, 326, 335, 382, 383, 384, 498, 451, 452, 453, 454, 455, 456, 475, 476, 469, 483, 552, 553, 554, 555
            );
            int randomIndex = Rs2Random.between(0, f2pWorlds.size() - 1);
            int randomF2PWorld = f2pWorlds.get(randomIndex);
            Microbot.hopToWorld(randomF2PWorld);}
            return true;
        }

        // Check if food is in inventory
        if (hasFood()) {
            Microbot.log("HAS FOOD IS TRUE, APPROPRIATELY?");
            muled = true;
            Microbot.clanHall = true;
            Microbot.cook = true;
            return true;
        }

        if (Rs2Inventory.isEmpty() && GE_AREA.contains(Rs2Player.getWorldLocation())){
            Microbot.clanHall = true;
        }

        return false;
    }

    // Helper method to check for food items
    private boolean hasFood() {
        return Rs2Inventory.contains(RAW_ANCHOVIES) ||
                Rs2Inventory.contains(ANCHOVIES) ||
                Rs2Inventory.contains(UNCOOKED_STEW) ||
                Rs2Inventory.contains("Incomplete stew") ||
                Rs2Inventory.contains(STEW) ||
                Rs2Inventory.contains(POTATO) ||
                Rs2Inventory.contains(COOKED_MEAT) ||
                Rs2Inventory.contains(ItemID.BURNT_STEW);
        // Add more food items as needed
    }

    private void goToShopMethod() {
        Microbot.log("=== ENTERING goToShopMethod ===");

        // First, handle world hopping with proper waiting
        if (!isInCorrectWorld()) {
            Microbot.log("Not in correct world, handling world hopping...");
            if (!handleWorldHopping()) {
                Microbot.log("World hopping failed or in progress, exiting method");
                return; // Exit if world hopping failed or is in progress
            }
        }

        // Location and movement logic
        if (!FALADOR_AREA.contains(Rs2Player.getWorldLocation())) {
            Microbot.log("Not in Falador area, walking to shop");
            walkTo(FALADOR_SHOP);
            return;
        }

        if (FALADOR_AREA.contains(Rs2Player.getWorldLocation())
                && !FALADOR_SHOP_AREA.contains(Rs2Player.getWorldLocation())) {
            Microbot.log("In Falador area but not shop area, walking to shop");
            walkTo(FALADOR_SHOP);
            walkFastCanvas(FALADOR_SHOP);
            return;
        }

        // Only proceed with shop logic if we're in the correct world
        if (isInCorrectWorld()) {
            Microbot.log("In correct world and location, handling shop logic");
            handleShopLogic();
        } else {
            Microbot.log("Not in correct world after world hopping check");
        }

        // Check if we're done
        if (!Rs2Inventory.contains(BURNT_STEW)) {
            Microbot.log("No more burnt stews, finishing up");
            Microbot.goToShop = false;
            finalCall = true;
            String playerName = Microbot.getClient().getLocalPlayer().getName();
            assert playerName != null;
            addDoneCharacter(playerName);
            Microbot.shutDownAutoLogin = true;
        }

        Microbot.log("=== EXITING goToShopMethod ===");
    }

    private void withdrawAndCheck(String itemName) {
        for (int attempt = 0; attempt < 5 && !Rs2Inventory.contains(itemName); attempt++) {
            if (attempt > 0) {
                Microbot.log(itemName + " was not withdrawn, retrying... (Attempt " + (attempt + 1) + ")");
            }
            Rs2Bank.withdrawAll(itemName);
            sleep(1200, 1800);
        }

        if (!Rs2Inventory.contains(itemName)) {
            Microbot.log("Failed to withdraw " + itemName + " after multiple attempts!");
        }
    }

    private boolean isInCorrectWorld() {
        int currentWorld = Microbot.getClient().getWorld();
        return currentWorld == plugin.targetWorld;
    }

    private boolean handleWorldHopping() {
        int currentWorld = Microbot.getClient().getWorld();
        int targetWorld = plugin.targetWorld;

        // If we're already in the correct world, no need to hop
        if (currentWorld == targetWorld) {
            return true;
        }

        // If currently hopping, wait for it to complete
        if (Microbot.isHopping()) {
            Microbot.log("Currently hopping, waiting...");
            sleepUntil(() -> !Microbot.isHopping(), 10000);
            return false; // Return false to retry the method after hop completes
        }

        // Close interfaces before hopping
        Rs2Shop.closeShop();
        sleep(1000); // Give time for interface to close

        Microbot.log("Hopping from world " + currentWorld + " to world " + targetWorld);
        boolean hopInitiated = Microbot.hopToWorld(targetWorld);

        if (hopInitiated) {
            Microbot.log("World hop initiated successfully");
            // Wait for the hop to complete
            sleepUntil(() -> !Microbot.isHopping(), 10000);

            // Verify we're in the correct world
            if (Microbot.getClient().getWorld() == targetWorld) {
                Microbot.log("Successfully hopped to world " + targetWorld);
                return true;
            } else {
                Microbot.log("World hop completed but not in expected world. Current: " +
                        Microbot.getClient().getWorld() + ", Expected: " + targetWorld);
                return false;
            }
        } else {
            Microbot.log("Failed to initiate world hop to " + targetWorld);
            return false;
        }
    }

    private void handleShopLogic() {
        if (Rs2Tab.getCurrentTab() != InterfaceTab.INVENTORY) {
            Rs2Keyboard.keyPress(KeyEvent.VK_ESCAPE);
            sleep(2000);
            Rs2Keyboard.keyPress(KeyEvent.VK_ESCAPE);}
        if (!Rs2Inventory.contains(BURNT_STEW)) {
            Rs2Bank.walkToBank1();
            sleep(15000);
            Rs2Bank.openBank1();
            sleep(15000);
            Rs2Bank.depositAll();
            sleep(5000);
            Rs2Bank.setWithdrawAsNote();
            sleep(5000);
            withdrawAndCheck("Burnt stew");
            sleep(5000);
            return;
        }
        Rs2Tab.switchToInventoryTab();
        Microbot.log("pressed escape to simulate default tab switch to inventory");
        // Opening the shop
        if (!Rs2Shop.isOpen()) {
            Rs2Shop.openShop("Shop Keeper");
            sleep(5000);
            if (!Rs2Shop.isOpen()) {
                Rs2Npc.interact("Shop Assistant", "trade");
                sleep(5000);
            }
        }

        if (Rs2Shop.isOpen()) {
            Microbot.log("Shop is open, checking stock...");
            boolean hasEnoughStock = Rs2Shop.hasMinimumStock("Burnt stew", 27);

            if (hasEnoughStock) {
                Microbot.log("Stock of shop is equal or over 27 - NOT selling");
            } else {
                Microbot.log("Stock is less than 27, attempting to sell...");

                // Check if we have burnt stew to sell
                if (Rs2Inventory.contains("Burnt stew")) {
                    Microbot.log("Player has burnt stew in inventory, selling...");

                    // Check shop state before selling
                    Microbot.log("Shop state before sell: " + Rs2Shop.isOpen());

                    Rs2Inventory.sellItem("Burnt stew", "10");

                    // Check immediately after sell call
                    sleep(500);
                    Microbot.log("Shop state 0.5s after sell: " + Rs2Shop.isOpen());

                    sleep(1000);
                    Microbot.log("Shop state 1s after sell: " + Rs2Shop.isOpen());

                    sleep(1500);
                    Microbot.log("Shop state 2.5s after sell: " + Rs2Shop.isOpen());

                    // Verify the sell worked
                    if (Rs2Shop.isOpen()) {
                        Microbot.log("Shop still open after sell attempt");
                    } else {
                        Microbot.log("Shop closed after sell attempt");
                        // Try to reopen if it closed
                        Rs2Shop.openShop("Shop Keeper");
                        sleep(2000);
                        if (!Rs2Shop.isOpen()) {
                            Rs2Npc.interact("Shop Assistant", "trade");
                            sleep(2000);
                        }
                    }
                } else {
                    Microbot.log("No burnt stew in inventory to sell");
                }
            }
        } else {
            Microbot.log("Shop is not open!");
        }
    }
    private void switchToFixed() {
        WorldPoint playerPoint = Rs2Player.getWorldLocation();
        sleep(5000);
        walkFastCanvas(playerPoint);
        sleep(2400);
        walkFastCanvas(playerPoint);
        Microbot.log("just finished double tapping ground to help get out of dialogues");
        sleep(2400);
        Rs2Tab.switchToSettingsTab();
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

        sleep(5000);
        // Check and enable Accept Aid if it's OFF
        int acceptAidStatus = Microbot.getClient().getVarpValue(VarPlayerID.OPTION_AID);
        if (acceptAidStatus == 0) {
            Rs2Reflection.invokeMenu(
                    -1,
                    7602205,
                    MenuAction.CC_OP.getId(),
                    1,
                    -1,
                    "Toggle Accept Aid",
                    "",
                    0, 0
            );
            Microbot.log("Enabled Accept Aid");
        } else {
            Microbot.log("Accept Aid already enabled");
        }
        sleep(5000);
        delayTrade(true);
        sleep(1200);
    }

    public static boolean otherPlayerAcceptedSafe() {
        final boolean[] result = {false};
        final boolean[] completed = {false};

        Microbot.getClientThread().invoke(() -> {
            try {
                Widget widget = Microbot.getClient().getWidget(InterfaceID.TRADEMAIN, 30);
                if (widget != null && !widget.isHidden()) {
                    String text = widget.getText();
                    Microbot.log("Widget text: " + text);
                    result[0] = text != null && text.contains("Other player has accepted");
                } else {
                    Microbot.log("Widget of other accepted trade is null or hidden");
                }
            } finally {
                synchronized (completed) {
                    completed[0] = true;
                    completed.notify();
                }
            }
        });

        // Wait for completion
        synchronized (completed) {
            while (!completed[0]) {
                try {
                    completed.wait();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return false;
                }
            }
        }

        return result[0];
    }

    public static boolean isTradeDelayDisabled() {
        return Microbot.getVarbitValue(TRADE_DELAY_DISABLED) == 1;
    }


    public static boolean delayTrade(boolean closeInterface) {
        if (!isTradeDelayDisabled()) {
            Rs2Tab.switchToSettingsTab();

            boolean isSettingsInterfaceVisible = Rs2Widget.isWidgetVisible(SETTINGS_INTERFACE);
            if (!isSettingsInterfaceVisible) {
                Rs2Widget.clickWidget(ALL_SETTINGS_BUTTON);
            }

            Microbot.log("before hitting searchbar");
            sleep(3200);
            Rs2Widget.clickWidget(SETTINGS_SEARCHBAR);
            sleep(3200);
            Microbot.log("typing trade");
            Rs2Keyboard.typeString("trade");
            sleep(3200);
            Rs2Widget.clickWidget("Accept trade delay");
            sleep(1200);
            if (closeInterface) {
                Rs2Keyboard.keyPress(KeyEvent.VK_ESCAPE);
                Rs2Tab.switchToInventoryTab();
            }
        }
        return isTradeDelayDisabled();
    }

    public boolean checkForHighRankMembers() {
        long currentTime = System.currentTimeMillis();

        // Only check every 5 seconds to avoid spam
        if (currentTime - lastCheckTime > CHECK_INTERVAL) {
            lastCheckTime = currentTime;
            updateHighRankStatus();
        }

        return cachedHighRankResult;
    }

    private void updateHighRankStatus() {
        Microbot.getClientThread().runOnClientThreadOptional(() -> {
            ClanChannel clanChannel = Microbot.getClient().getClanChannel();
            if (clanChannel == null) {
                cachedHighRankResult = false;
                highRankMemberModel = null; // Clear when no clan
                return null;
            }

            List<ClanChannelMember> members = clanChannel.getMembers();

            Optional<Rs2PlayerModel> highRankPlayer = Rs2Player.getPlayers(p -> {
                String name = p.getPlayer().getName();
                return members.stream().anyMatch(m ->
                        m.getName().equalsIgnoreCase(name) &&
                                m.getRank().getRank() == ClanRank.ADMINISTRATOR.getRank()
                );
            }, true).findFirst(); // Use findFirst() instead of findAny()

            if (highRankPlayer.isPresent()) {
                cachedHighRankResult = true;
                highRankMemberModel = highRankPlayer.get(); // Store the player model
                System.out.println("High rank member found: " + highRankMemberModel.getPlayer().getName());
            } else {
                cachedHighRankResult = false;
                highRankMemberModel = null; // Clear when no high rank nearby
            }

            return null;
        });
    }

    public Rs2PlayerModel getNextHighRankMember() {
        ClanChannel clanChannel = Microbot.getClient().getClanChannel();
        if (clanChannel == null) return null;

        List<ClanChannelMember> members = clanChannel.getMembers();

        // Collect all ADMINISTRATOR-ranked online players
        List<Rs2PlayerModel> adminPlayers = Rs2Player.getPlayers(p -> {
            String name = p.getPlayer().getName();
            return members.stream().anyMatch(m ->
                    m.getName().equalsIgnoreCase(name) &&
                            m.getRank().getRank() == ClanRank.ADMINISTRATOR.getRank());
        }, true).collect(Collectors.toList());

        if (adminPlayers.size() < 2) {
            return null; // No 2nd+ admin to return
        }

        // Pick randomly from index 1 to end (i.e. skip the first)
        int index = Rs2Random.between(1, adminPlayers.size() - 1);
        return adminPlayers.get(index);
    }


    public void addBotToInviteList(String botName) {
        if (botName == null || botName.trim().isEmpty()) {
            System.out.println("Bot name is null or empty, not adding to invite list");
            return;
        }

        Set<String> currentList = loadInviteList();
        String normalizedName = botName.toLowerCase().trim();

        // Check if already exists (case-insensitive)
        if (currentList.contains(normalizedName)) {
            System.out.println("Bot " + botName + " already in invite list");
            return;
        }

        // Add the new bot name
        currentList.add(normalizedName);

        // Save back to file
        saveInviteList(currentList);
        System.out.println("Added " + botName + " to invite list");
    }

    private void addDoneCharacter(String playerName) {
        doneAccounts.add(playerName.toLowerCase());
        saveDoneAccounts();
        System.out.println("Added " + playerName + " to DONE list");
    }

    private Set<String> loadDoneAccounts() {
        System.out.println("DONE_FILE: " + DONE_FILE);
        System.out.println("gson: " + gson);
        File file = new File(DONE_FILE);

        if (!file.exists()) {
            System.out.println("No DONE file found, creating new one");
            return new HashSet<>();
        }

        try (FileReader reader = new FileReader(file)) {
            Type setType = new TypeToken<Set<String>>() {}.getType();
            Set<String> loaded = gson.fromJson(reader, setType);
            return loaded != null ? loaded : new HashSet<>();
        } catch (IOException e) {
            System.out.println("Error loading DONE file: " + e.getMessage());
            return new HashSet<>();
        }
    }

    private void saveDoneAccounts() {
        try (FileWriter writer = new FileWriter(DONE_FILE)) {
            gson.toJson(doneAccounts, writer);
            System.out.println("Saved DONE characters to file");
        } catch (IOException e) {
            System.out.println("Error saving DONE file: " + e.getMessage());
        }
    }



    private Set<String> loadInviteList() {
        File file = new File(INVITE_LIST_FILE);

        if (!file.exists()) {
            return new HashSet<>();
        }

        try (FileReader reader = new FileReader(file)) {
            String[] inviteArray = gson.fromJson(reader, String[].class);
            return inviteArray != null ? new HashSet<>(Arrays.asList(inviteArray)) : new HashSet<>();
        } catch (IOException e) {
            System.out.println("Error loading invite list: " + e.getMessage());
            return new HashSet<>();
        }
    }

    private void saveInviteList(Set<String> inviteList) {
        try (FileWriter writer = new FileWriter(INVITE_LIST_FILE)) {
            String[] inviteArray = inviteList.toArray(new String[0]);
            gson.toJson(inviteArray, writer);
        } catch (IOException e) {
            System.out.println("Error saving invite list: " + e.getMessage());
        }
    }

    @Override
    public void shutdown() {

       shortbow = false;
       muled = false;
       finalCall  = false;
        super.shutdown();
    }
}