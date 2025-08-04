package net.runelite.client.plugins.microbot.Stew;

import com.google.gson.Gson;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.Player;
import net.runelite.api.clan.ClanChannel;
import net.runelite.client.plugins.microbot.Microbot;
import net.runelite.client.plugins.microbot.Script;
import net.runelite.client.plugins.microbot.util.camera.Rs2Camera;
import net.runelite.client.plugins.microbot.util.menu.NewMenuEntry;
import net.runelite.client.plugins.microbot.util.player.Rs2Player;
import net.runelite.client.plugins.microbot.util.player.Rs2PlayerModel;
import net.runelite.client.plugins.microbot.util.widget.Rs2Widget;
import org.apache.commons.lang3.RandomUtils;

import java.awt.*;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

public class ClanInviterScript extends Script {

    private static final String INVITE_LIST_FILE = System.getProperty("user.home") + File.separator + ".runelite" + File.separator + "invite_list.json";    private final Gson gson = new Gson();
    private Set<String> inviteList;
    public boolean AlreadyInClanMessage = false;
    private final Set<String> blacklistedPlayers = new HashSet<>();

    public boolean run(StewConfig config) {
        Microbot.enableAutoRunOn = false;
        inviteList = loadInviteList();
        mainScheduledFuture = scheduledExecutorService.scheduleWithFixedDelay(() -> {
            try {
                if (!config.clanInviter()) return;
                if (config.trader()) return;
                if (!super.run()) return;
                long startTime = System.currentTimeMillis();

                Rs2PlayerModel targetForInvite = getNearestNonClanMemberFromInviteList();
                if (targetForInvite != null) {
                    Player targetPlayer = targetForInvite.getPlayer();
                    Microbot.log("Found player to invite: " + targetPlayer.getName());

                    inviteToClan(targetForInvite);

                } else {
                    Microbot.log("No eligible players found for clan invite");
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

    private Set<String> loadInviteList() {
        File file = new File(INVITE_LIST_FILE);

        if (!file.exists()) {
            System.out.println("No invite list file found at: " + INVITE_LIST_FILE);
            return new HashSet<>();
        }

        try (FileReader reader = new FileReader(file)) {
            String[] inviteArray = gson.fromJson(reader, String[].class);
            return inviteArray != null ? new HashSet<>(Arrays.asList(inviteArray)) : new HashSet<>();
        } catch (IOException e) {
            Microbot.log("Error loading invite list: " + e.getMessage());
            return new HashSet<>();
        }
    }

    public Rs2PlayerModel getNearestNonClanMemberFromInviteList() {
        final AtomicReference<Rs2PlayerModel> result = new AtomicReference<>();
        final CountDownLatch latch = new CountDownLatch(1);

        Microbot.getClientThread().runOnClientThreadOptional(() -> {
            try {
                String myName = Microbot.getClient().getLocalPlayer().getName();
                ClanChannel cc = Microbot.getClient().getClanChannel();

                Rs2PlayerModel nearest = Rs2Player.getPlayers(p -> {
                    String name = p.getPlayer().getName();

                    boolean isNotBlacklisted = !blacklistedPlayers.contains(name.toLowerCase());

                    // Must be on invite list
                    boolean isOnInviteList = inviteList.contains(name.toLowerCase());

                    // Must not be me
                    boolean isNotMe = !name.equalsIgnoreCase(myName);

                    // Must NOT be in clan already
                    boolean isNotInClan = cc == null ||
                            cc.getMembers().stream().noneMatch(m -> m.getName().equalsIgnoreCase(name));

                    return isOnInviteList && isNotMe && isNotInClan & isNotBlacklisted;
                }, true).findFirst().orElse(null);

                result.set(nearest);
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

    /**
     * Integrated clan invitation logic from RecruiterScript
     */
    private void inviteToClan(Rs2PlayerModel playerModel) {
        Player targetPlayer = playerModel.getPlayer();
        String playerName = targetPlayer.getName();

        Microbot.log("Processing player: " + playerName);

        // Turn camera to the player
        Rs2Camera.turnTo(playerModel);
        sleep(1000);

        // Move mouse to player
        moveMouseToPlayer(targetPlayer);

        // Find the "Recruit" action in the right-click menu
        MenuAction menuAction = findRecruitAction();

        // If the "Recruit" option is available, invoke it
        if (menuAction != null) {
            // Create a new menu entry for the "Recruit" action
            NewMenuEntry recruitMenuEntry = new NewMenuEntry(
                    "Recruit",                          // The action name (Recruit)
                    playerName,                         // The player's name
                    playerModel.getId(),                // The player's identifier
                    MenuAction.of(menuAction.getId()),  // The MenuAction ID
                    0,                                  // param0
                    0,                                  // param1
                    false                               // forceLeftClick
            );

            // Set this menu entry as the target menu
            Microbot.targetMenu = recruitMenuEntry;

            // Invoke the "Recruit" action
            Microbot.doInvoke(recruitMenuEntry, playerModel.getCanvasTilePoly().getBounds());
            System.out.println("Invoked 'Recruit' on player: " + playerName);
            sleepUntil(() -> !Rs2Player.isMoving());
            sleep(600);
            if (AlreadyInClanMessage) {
                AlreadyInClanMessage = false;
                blacklistedPlayers.add(playerName.toLowerCase());
                Microbot.log("Blacklisted player: " + playerName + " for being already in clan");
            return;
            }
            // Attempt to invite to clan with retry logic
            inviteToClanWithRetry(playerName);
        } else {
            System.out.println("No 'Recruit' option found for player: " + playerName);
        }
    }

    /**
     * Simulates hovering the mouse over the player to trigger menu population.
     */
    private void moveMouseToPlayer(Player player) {
        if (player == null) {
            return;
        }

        // Get the player's bounding box (canvas tile poly)
        Shape playerBounds = player.getCanvasTilePoly();
        if (playerBounds != null) {
            Rectangle playerRectangle = playerBounds.getBounds();
            Point randomPoint = getRandomPointInRectangle(playerRectangle);

            // Move the mouse to this point (hover)
            if (randomPoint != null) {
                System.out.println("Hovering over player: " + player.getName());
                Microbot.getMouse().move(randomPoint.getX(), randomPoint.getY());
                sleep(500); // Small delay to allow the menu to populate
            }
        }
    }

    /**
     * Generates a random point within a rectangle for mouse hover.
     */
    private Point getRandomPointInRectangle(Rectangle rectangle) {
        int x = rectangle.x + RandomUtils.nextInt(0, rectangle.width);
        int y = rectangle.y + RandomUtils.nextInt(0, rectangle.height);
        return new Point(x, y);
    }

    /**
     * Attempts to find the "Recruit" action in the player's right-click menu.
     */
    private MenuAction findRecruitAction() {
        MenuEntry[] menuEntries = Microbot.getClient().getMenuEntries();
        for (MenuEntry entry : menuEntries) {
            if ("Recruit".equals(entry.getOption())) {
                return entry.getType(); // Return the MenuAction if "Recruit" is found
            }
        }
        return null; // Return null if the "Recruit" option is not found
    }

    /**
     * Retry logic for clan invitation with multiple attempts
     */
    public void inviteToClanWithRetry(String playerName) {
        for (int attempt = 0; attempt < 3; attempt++) {
            sleep(600);

            boolean clicked = inviteToClanWidget(playerName); // Call method and check result
            if (clicked) {
                System.out.println("Successfully clicked 'Invite to join the clan' for " + playerName);
                break; // Exit loop on success
            } else {
                sleep(1000, 1500);
                System.out.println("Attempt " + (attempt + 1) + " failed to click 'Invite to join the clan' for " + playerName);
            }
        }
    }

    /**
     * Handles the actual clan invitation widget interaction
     */
    public boolean inviteToClanWidget(String playerName) {
        CompletableFuture<Boolean> resultFuture = new CompletableFuture<>();

        Microbot.getClientThread().invoke(() -> {
            System.out.println("Attempting to click 'Invite to join the clan' for player: " + playerName);

            // Construct the full widget text with the player name included
            String inviteText = "Invite " + playerName + " to join the clan.";

            // Use Rs2Widget to find and click the widget with this text
            boolean clicked = Rs2Widget.clickWidget(inviteText);

            if (clicked) {
                System.out.println("Successfully clicked 'Invite to join the clan' for " + playerName);
            } else {
                System.out.println("Failed to click 'Invite to join the clan' for " + playerName);
            }

            resultFuture.complete(clicked); // Complete the future with the result
        });

        try {
            return resultFuture.get(); // Wait for and return the result
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public void shutdown() {
        super.shutdown();
    }
}