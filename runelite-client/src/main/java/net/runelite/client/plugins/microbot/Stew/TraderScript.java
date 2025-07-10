package net.runelite.client.plugins.microbot.Stew;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.runelite.api.MenuAction;
import net.runelite.api.Player;
import net.runelite.api.clan.ClanChannel;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.plugins.microbot.Microbot;
import net.runelite.client.plugins.microbot.Script;
import net.runelite.client.plugins.microbot.util.inventory.Rs2Inventory;
import net.runelite.client.plugins.microbot.util.inventory.Rs2ItemModel;
import net.runelite.client.plugins.microbot.util.keyboard.Rs2Keyboard;
import net.runelite.client.plugins.microbot.util.menu.NewMenuEntry;
import net.runelite.client.plugins.microbot.util.player.Rs2Player;
import net.runelite.client.plugins.microbot.util.player.Rs2PlayerModel;
import net.runelite.client.plugins.microbot.util.widget.Rs2Widget;

import java.awt.*;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static net.runelite.client.plugins.microbot.util.walker.Rs2Walker.walkFastCanvas;
import static net.runelite.client.plugins.microbot.util.walker.Rs2Walker.walkTo;

public class TraderScript extends Script {
    private static final String COMPLETED_TRADES_FILE = System.getProperty("user.home") + File.separator + ".runelite" + File.separator + "completed_trades.json";
    private final Gson gson = new Gson(); // Add this line
    private Set<String> completedTrades;
    public static WorldPoint MULE = new WorldPoint(3334, 3303,0);

    public boolean DeclinedTradeMessage = false;
    public Rs2PlayerModel nearestClanMember;
    public boolean run(StewConfig config) {
        Microbot.enableAutoRunOn = false;
        mainScheduledFuture = scheduledExecutorService.scheduleWithFixedDelay(() -> {
            try {
                if (!config.trader()) return;
                if (config.clanInviter()) return;
                if (!super.run()) return;
                long startTime = System.currentTimeMillis();
                completedTrades = loadCompletedTrades();
                if (Rs2Player.getWorldLocation().distanceTo(MULE) > 10) {
                    walkTo(MULE);
                }
                if (Rs2Player.getWorldLocation().distanceTo(MULE) > 5) {
                    walkFastCanvas(MULE);
                }
                getNearestClanMember();
                sleep(2500);
                if (nearestClanMember != null) {
                    Player targetPlayer = nearestClanMember.getPlayer();
                    Microbot.log("Target player name: " + targetPlayer.getName());
                    System.out.println("My player name: " + Microbot.getClient().getLocalPlayer().getName());

                    // Make sure we're not targeting ourselves
                    if (!targetPlayer.getName().equalsIgnoreCase(Microbot.getClient().getLocalPlayer().getName())
                            && !completedTrades.contains(targetPlayer.getName().toLowerCase())) {
                        if (Rs2Widget.getWidget(21954561) == null) {
                            Microbot.log("Attempting to trade with: " + nearestClanMember.getPlayer().getName());
                            Rs2Player.trade(nearestClanMember);}
                        sleepUntil(() -> Rs2Widget.getWidget(21954561) != null, 60000);
                        Microbot.log("passed the sleep, and should be in a trade windows");
                        if (Rs2Widget.getWidget(21954561) != null) {sleep(2500);
                            offerCertificates();
                            sleep(2500);
                        Rs2Widget.clickWidget(21954570);
                        Microbot.log("Clicked first accept");

                        // Wait until first accept widget disappears
                        sleepUntil(() -> Rs2Widget.getWidget(21954570) == null, 30000);

                        sleep(1250);
                        Rs2Widget.clickWidget(21889049);
                        Microbot.log("Clicked second accept");

                        // Wait until second accept widget disappears
                        sleepUntil(() -> Rs2Widget.getWidget(21889049) == null, 30000);
                        sleep(2000);
                        if (!DeclinedTradeMessage) {Microbot.log("Trade completed successfully");
                        // Add player to completed trades
                        addCompletedTrade(targetPlayer.getName());} else {
                            Microbot.log("Trade failed, did not add player to completed list");
                            DeclinedTradeMessage = false;
                        }
                        }
                    } else {
                        System.out.println("ERROR: Trying to target self!");
                    }
                    }
                sleep(2500);
                long endTime = System.currentTimeMillis();
                long totalTime = endTime - startTime;
                Microbot.log("Total time for loop " + totalTime);

            } catch (Exception ex) {
                System.out.println(ex.getMessage());
            }
        }, 0, 1000, TimeUnit.MILLISECONDS);
        return true;
    }

    public static boolean offerCertificates() {
        int[] itemIds = {1922, 1943, 2143, 322}; // Cert IDs
        int quantity = 420;

        try {
            for (int itemId : itemIds) {
                Rs2ItemModel item = Rs2Inventory.items().stream()
                        .filter(it -> it != null && it.getId() == itemId)
                        .findFirst()
                        .orElse(null);

                if (item == null) {
                    Microbot.log("Could not find item ID: " + itemId);
                    return false;
                }

                int slotIndex = item.getSlot(); // ✅ Use actual slot index
                int param0 = slotIndex;

                String itemName = item.getName();

                Rectangle itemBounds = Rs2Inventory.itemBounds(item);
                if (itemBounds == null) {
                    itemBounds = new Rectangle(1, 1);
                }

                Microbot.log("Offering: " + itemName + " (Slot " + slotIndex + ", param0=" + param0 + ")");

                Microbot.doInvoke(new NewMenuEntry(
                        "Offer-X",
                        param0,
                        22020096,
                        MenuAction.CC_OP.getId(),
                        5,
                        itemId,
                        itemName
                ), itemBounds);

                boolean dialogAppeared = sleepUntil(() ->
                        Rs2Widget.isWidgetVisible(162, 32) ||
                                Rs2Widget.isWidgetVisible(548, 92) ||
                                Rs2Widget.isWidgetVisible(219, 1), 5000);

                if (!dialogAppeared) {
                    Microbot.log("Quantity dialog didn't appear for: " + itemName);
                    return false;
                }

                sleep(1800);
                Rs2Keyboard.typeString(String.valueOf(quantity));
                sleep(1200);
                Rs2Keyboard.enter();

                Microbot.log("Offered " + quantity + " of " + itemName);

                sleepUntil(() ->
                        !Rs2Widget.isWidgetVisible(162, 32) &&
                                !Rs2Widget.isWidgetVisible(548, 92) &&
                                !Rs2Widget.isWidgetVisible(219, 1), 3000);

                sleep(600);

                // ✅ Add delay between each item (except after the last one)
                if (itemId != itemIds[itemIds.length - 1]) {
                    sleep(500); // 1.5 second delay between items
                }
            }

            return true;

        } catch (Exception e) {
            Microbot.logStackTrace("offerCertificates", e);
            return false;
        }
    }

    public Rs2PlayerModel getNearestClanMember() {
        final AtomicReference<Rs2PlayerModel> result = new AtomicReference<>();
        final CountDownLatch latch = new CountDownLatch(1);

        Microbot.getClientThread().runOnClientThreadOptional(() -> {
            try {
                String myName = Microbot.getClient().getLocalPlayer().getName();
                ClanChannel cc = Microbot.getClient().getClanChannel();

                Rs2PlayerModel nearest = Rs2Player.getPlayers(p -> {
                    String name = p.getPlayer().getName();

                    return cc != null
                            && !name.equalsIgnoreCase(myName)
                            && !completedTrades.contains(name.toLowerCase())
                            && cc.getMembers().stream().anyMatch(m ->
                            m.getName().equalsIgnoreCase(name)
                                    && m.getRank().getRank() < 100 // rank below ADMINISTRATOR
                    );
                }, true).findFirst().orElse(null);

                result.set(nearest);
                this.nearestClanMember = nearest;
            } finally {
                latch.countDown();
            }
            return null;
        });

        try {
            latch.await(1000, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        return result.get();
    }

    private Set<String> loadCompletedTrades() {
        File file = new File(COMPLETED_TRADES_FILE);

        if (!file.exists()) {
            System.out.println("No completed trades file found, creating new one");
            return new HashSet<>();
        }

        try (FileReader reader = new FileReader(file)) {
            Type setType = new TypeToken<Set<String>>(){}.getType();
            Set<String> loaded = gson.fromJson(reader, setType);
            return loaded != null ? loaded : new HashSet<>();
        } catch (IOException e) {
            System.out.println("Error loading completed trades: " + e.getMessage());
            return new HashSet<>();
        }
    }

    private void saveCompletedTrades() {
        try (FileWriter writer = new FileWriter(COMPLETED_TRADES_FILE)) {
            gson.toJson(completedTrades, writer);
            System.out.println("Saved completed trades to file");
        } catch (IOException e) {
            System.out.println("Error saving completed trades: " + e.getMessage());
        }
    }

    private void addCompletedTrade(String playerName) {
        completedTrades.add(playerName.toLowerCase());
        saveCompletedTrades();
        System.out.println("Added " + playerName + " to completed trades list");
    }

    public static boolean offerItem(int itemId, int quantity) {
        try {
            Rs2ItemModel item = Rs2Inventory.items().stream()
                    .filter(i -> i.getId() == itemId)
                    .findFirst()
                    .orElse(null);

            if (item == null) {
                Microbot.log("Item not found");
                return false;
            }

            // Get item bounds with fallback
            Rectangle itemBounds = Rs2Inventory.itemBounds(item);
            if (itemBounds == null) {
                itemBounds = new Rectangle(1, 1);
            }

            // Use the correct identifier = 5 for "Offer-X"
            Microbot.doInvoke(new NewMenuEntry(
                    "Offer-X",
                    18,                           // param0
                    22020096,                     // param1 (trade inventory container)
                    MenuAction.CC_OP.getId(),
                    5,                            // identifier = 5 for "Offer-X"
                    item.getId(),
                    item.getName()
            ), itemBounds);

            Microbot.log("Clicked Offer-X, waiting for dialog...");

            // Wait longer for the quantity input dialog
            boolean dialogAppeared = sleepUntil(() -> Rs2Widget.isWidgetVisible(162, 32) ||
                    Rs2Widget.isWidgetVisible(548, 92) ||
                    Rs2Widget.isWidgetVisible(219, 1), 5000); // Increased from 3000 to 5000

            if (!dialogAppeared) {
                Microbot.log("Quantity dialog didn't appear");
                return false;
            }

            Microbot.log("Dialog appeared, waiting a bit more for focus...");

            // Extra sleep to ensure dialog has focus
            sleep(1800);

            Microbot.log("Typing quantity: " + quantity);

            // Use typeString to type the quantity
            Rs2Keyboard.typeString(String.valueOf(quantity));

            // Longer delay before pressing Enter
            sleep(  1200);

            // Press Enter to confirm
            Rs2Keyboard.enter();

            return true;

        } catch (Exception e) {
            Microbot.logStackTrace("offerItem", e);
            return false;
        }
    }



    @Override
    public void shutdown() {
        super.shutdown();
    }
}