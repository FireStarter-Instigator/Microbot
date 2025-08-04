package net.runelite.client.plugins.microbot.Stew;

import com.google.inject.Provides;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.AnimationID;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.clan.ClanChannel;
import net.runelite.api.clan.ClanRank;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameTick;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.microbot.Microbot;
import net.runelite.client.plugins.microbot.util.inventory.Rs2Inventory;
import net.runelite.client.plugins.microbot.util.player.Rs2Player;
import net.runelite.client.ui.overlay.OverlayManager;

import javax.inject.Inject;
import java.awt.*;
import java.io.PrintStream;
import java.time.Duration;
import java.time.Instant;

import static net.runelite.client.plugins.microbot.util.Global.sleep;

@PluginDescriptor(
        name = PluginDescriptor.Bee + "Stew",
        description = "Stew maker plugin",
        tags = {"stew", "burning", "cooking"},
        enabledByDefault = false
)
@Slf4j
public class StewPlugin extends Plugin {
    @Inject
    private StewConfig config;
    @Provides
    StewConfig provideConfig(ConfigManager configManager) {
        return configManager.getConfig(StewConfig.class);
    }

    @Inject
    private OverlayManager overlayManager;
    @Inject
    private StewOverlay stewOverlay;

    @Inject
    StewScript stewScript;
    @Inject
    TraderScript traderScript;
    @Inject
    ClanInviterScript clanInviterScript;
    @Inject
    BurnBakingScript burnBakingScript;

    public int targetWorld = 399;
    private Thread inventoryWatcher;
    private volatile boolean inventoryIdle = false;
    private boolean debugPrinted = false;

    private static Instant lastCookAnimationTime = Instant.EPOCH;
    private static final int[] COOKING_ANIMATIONS = {
            AnimationID.COOKING_RANGE,
            AnimationID.COOKING_FIRE
    };

    @Override
    protected void startUp() throws AWTException {
        System.setOut(new PrintStream(System.out) {
            @Override
            public void println(String x) {
                if ("0 - 0".equals(x)) {
                    new Exception("Printed 0 - 0 from here").printStackTrace();
                }
                super.println(x);
            }
        });
        stewScript.run(config);
        traderScript.run(config);
        clanInviterScript.run(config);
        burnBakingScript.run();
        startInventoryWatcher();
    }

    private void startInventoryWatcher() {
        inventoryWatcher = new Thread(() -> {

            int previousCount = (int) Rs2Inventory.items().count();

            while (!Thread.currentThread().isInterrupted()) {
                sleep(1000); // Don't hammer the CPU

                int currentCount = (int) Rs2Inventory.items().count();

                if (currentCount != previousCount) {
                    inventoryIdle = false;
                    previousCount = currentCount;
                    debugPrinted = false; // reset debug flag if change occurs
                } else {
                    inventoryIdle = true;

                    // Optional debug
                    if (!debugPrinted) {
                        System.out.println("Inventory unchanged: " + previousCount + " - " + currentCount);
                        debugPrinted = true;
                    }
                }
            }
        }, "InventoryWatcher");

        inventoryWatcher.start();
    }

    public boolean stewStuck() {
        return burnBakingScript.stewStuck = stuck;
    }

    @Subscribe
    public void onChatMessage(ChatMessage event) {

        if (config.trader()) {
            if (event.getMessage().equals("Other player declined trade.")) {
                Microbot.log("detected declined trade message");
                traderScript.DeclinedTradeMessage = true;
            }
        }

        if (config.clanInviter()) {
            if (event.getMessage().toLowerCase().contains("is already in your clan.")) {
                Microbot.log("registered already in clan message");
                clanInviterScript.AlreadyInClanMessage = true;
            }
        }

        if (event.getType() == ChatMessageType.CLAN_CHAT) {
            String message = event.getMessage().toLowerCase();
            String sender = event.getName(); // The name of the message sender

            ClanChannel clanChannel = Microbot.getClient().getClanChannel();
            if (clanChannel == null) {
                System.out.println("Clan channel not available");
                return;
            }

            // Check if the sender is in the clan channel with ADMINISTRATOR rank or higher
            boolean isHighRank = clanChannel.getMembers().stream()
                    .anyMatch(m -> m.getName().equalsIgnoreCase(sender)
                            && m.getRank().getRank() >= ClanRank.ADMINISTRATOR.getRank());

            if (!isHighRank) {
                System.out.println("User " + sender + " tried to use command but is not an administrator or higher.");
                return;
            }

            // At this point, sender is an ADMINISTRATOR or higher
            System.out.println("Administrator " + sender + " issued a command: " + message);
            if (message.startsWith("hop") && message.length() > 3) {
                try {
                    // Extract world number (e.g., "//hop316" -> 316)
                    int worldNumber = Integer.parseInt(message.substring(3));
                    targetWorld = worldNumber;
                    System.out.println("Command received: Hop to world " + worldNumber);
                } catch (NumberFormatException e) {
                    System.out.println("Invalid world number format");
                }
            }

        }
    }

    protected void shutDown() {
        stewScript.shutdown();
        traderScript.shutdown();
        clanInviterScript.shutdown();
        burnBakingScript.shutdown();
        overlayManager.remove(stewOverlay);
        if (inventoryWatcher != null) {
            inventoryWatcher.interrupt();
        }
        System.out.println("Plugin shutting down");
    }

    private int tickCount = 0;
    public boolean stuck = false;

    @Subscribe
    public void onGameTick(GameTick tick)
    {
        if (!Rs2Player.isMoving() && !Rs2Player.isAnimating() && Microbot.cook && inventoryIdle) {
            tickCount++;
        } else {
            tickCount = 0;
            stuck = false;
        }

        if (tickCount >= 250) {
            Microbot.log("250 ticks without moving, animating or inventory change and while cooking");
            stuck = true;
            Microbot.log("Stuck is true in plugin");
        }

        if (Microbot.cook) update();
    }

    public static boolean isCooking() {
        return Duration.between(lastCookAnimationTime, Instant.now()).getSeconds() < 3;
    }


    public static void update() {
        Client client = Microbot.getClient();
        if (client == null || client.getLocalPlayer() == null) return;

        Player player = client.getLocalPlayer();
        int animation = player.getAnimation();

        for (int cookingAnim : COOKING_ANIMATIONS) {
            if (animation == cookingAnim) {
                lastCookAnimationTime = Instant.now();
                break;
            }
        }
    }

    }

