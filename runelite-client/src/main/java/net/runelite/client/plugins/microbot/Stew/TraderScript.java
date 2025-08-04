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
import net.runelite.client.plugins.microbot.util.math.Rs2Random;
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
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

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
                if (Rs2Inventory.isEmpty() && Microbot.isLoggedIn() && Rs2Player.getLocalPlayer() != null) {
                    //walkToBank(BankLocation.FALADOR_WEST);
                    Rs2Player.logout();
                    sleep(2500);
                    Rs2Player.logout();
                    /// / they need to have autologin off (traders) if they're not hopping to shopper class
                    shutdown();
                    /// /theoretical shopper plugin hop (currently not implemented)
                    //Microbot.runShopper = true;
                }

                /// /////// multiple trader support
                if(!config.massClanTrade()) {getNearestClanMember();} else {getNearestClanMember1();}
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
                        sleepUntil(() -> Rs2Widget.getWidget(21954561) != null, 20000);
                        Microbot.log("passed the sleep, and should be in a trade windows");
                        if (Rs2Widget.getWidget(21954561) != null) {sleep(2500);
                            if (offerCertificates()) {
                                sleep(2500);
                                offerCertificates1(); //give 50% anchovies compared to stew ingredients
                            }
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
        int[] itemIds = {1922, 1943, 2141}; // Cert IDs //2141 is cooked chicken, 2143 is cooked meat
        int quantity = 840;

        try {
            for (int itemId : itemIds) {
                Rs2ItemModel item = Rs2Inventory.items()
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

    public static void offerCertificates1() {
        int[] itemIds = {322}; // Cert IDs
        int quantity = 420;

        try {
            for (int itemId : itemIds) {
                Rs2ItemModel item = Rs2Inventory.items()
                        .filter(it -> it != null && it.getId() == itemId)
                        .findFirst()
                        .orElse(null);

                if (item == null) {
                    Microbot.log("Could not find item ID: " + itemId);
                    return;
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
                    return;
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

            }

        } catch (Exception e) {
            Microbot.logStackTrace("offerCertificates", e);
        }
    }

    public Rs2PlayerModel getNearestClanMember() {
        final AtomicReference<Rs2PlayerModel> result = new AtomicReference<>();
        final CountDownLatch latch = new CountDownLatch(1);

        Microbot.getClientThread().runOnClientThreadOptional(() -> {
            try {
                String myName = Microbot.getClient().getLocalPlayer().getName();
                ClanChannel cc = Microbot.getClient().getClanChannel();

                Rs2PlayerModel[] candidates = Rs2Player.getPlayers(p -> {
                    String name = p.getPlayer().getName();

                    return cc != null
                            && !name.equalsIgnoreCase(myName)
                            && !completedTrades.contains(name.toLowerCase())
                            && cc.getMembers().stream().anyMatch(m ->
                            m.getName().equalsIgnoreCase(name)
                                    && m.getRank().getRank() < 100 // rank below ADMINISTRATOR
                    );
                }, true).toArray(Rs2PlayerModel[]::new);

                Rs2PlayerModel nearest = candidates.length == 0 ? null :
                        candidates[(int)(Math.random() * candidates.length)];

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

    private List<Rs2PlayerModel> getAllEligibleClanMembers() {
        final List<Rs2PlayerModel> eligiblePlayers = new java.util.ArrayList<>();
        final CountDownLatch latch = new CountDownLatch(1);

        Microbot.getClientThread().runOnClientThreadOptional(() -> {
            try {
                String myName = Microbot.getClient().getLocalPlayer().getName();
                ClanChannel cc = Microbot.getClient().getClanChannel();

                if (cc == null) return null;

                Rs2Player.getPlayers(p -> {
                    String name = p.getPlayer().getName();

                    boolean isEligible = !name.equalsIgnoreCase(myName)
                            && cc.getMembers().stream().anyMatch(m ->
                            m.getName().equalsIgnoreCase(name) &&
                                    m.getRank().getRank() < 100);


                    if (isEligible) {
                        eligiblePlayers.add(p);
                    }
                    return false; // do not stop search early
                }, true);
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

        return eligiblePlayers;
    }


    public Rs2PlayerModel getNearestClanMember1() {
        List<Rs2PlayerModel> allEligible = getAllEligibleClanMembers().stream()
                .filter(p -> !completedTrades.contains(p.getPlayer().getName().toLowerCase()))
                .collect(Collectors.toList());

        if (allEligible.size() < 2) {
            Microbot.log("none or one Eligible player for trade");
            return null; // No one beyond the first to consider
        }

        // Random index from second element (index 1) to the last (index size - 1)
        int index = Rs2Random.between(1, allEligible.size() - 1);
        Rs2PlayerModel chosen = allEligible.get(index);

        this.nearestClanMember = chosen;
        return chosen;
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
        int maxRetries = 3;
        int retryDelayMs = 2500;

        for (int attempt = 0; attempt < maxRetries; attempt++) {
            try {
                // Use FileChannel for locking instead of FileWriter
                Path filePath = Paths.get(COMPLETED_TRADES_FILE);

                try (FileChannel channel = FileChannel.open(filePath,
                        StandardOpenOption.WRITE,
                        StandardOpenOption.CREATE,
                        StandardOpenOption.TRUNCATE_EXISTING)) {

                    FileLock lock = channel.tryLock();

                    if (lock != null) {
                        try {
                            // Convert to JSON and write
                            String jsonData = gson.toJson(completedTrades);
                            ByteBuffer buffer = ByteBuffer.wrap(jsonData.getBytes(StandardCharsets.UTF_8));
                            channel.write(buffer);

                            System.out.println("Saved completed trades to file");
                            return; // Success!

                        } finally {
                            lock.release();
                        }
                    } else {
                        // File is locked, wait and retry
                        if (attempt < maxRetries - 1) {
                            System.out.println("File locked, retrying in " + retryDelayMs + "ms...");
                            Thread.sleep(retryDelayMs);
                        }
                    }
                }

            } catch (IOException | InterruptedException e) {
                System.out.println("Error saving completed trades (attempt " + (attempt + 1) + "): " + e.getMessage());
                if (attempt < maxRetries - 1) {
                    try {
                        Thread.sleep(retryDelayMs);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
            }
        }

        System.out.println("Failed to save completed trades after " + maxRetries + " attempts");
    }

    private void saveCompletedTrades1() {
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
            Rs2ItemModel item = Rs2Inventory.items()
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