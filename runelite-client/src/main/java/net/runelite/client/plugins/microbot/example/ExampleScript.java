package net.runelite.client.plugins.microbot.example;

import net.runelite.api.*;
import net.runelite.api.clan.ClanChannel;
import net.runelite.client.plugins.microbot.Microbot;
import net.runelite.client.plugins.microbot.Script;
import net.runelite.client.plugins.microbot.util.inventory.Rs2Inventory;
import net.runelite.client.plugins.microbot.util.inventory.Rs2ItemModel;
import net.runelite.client.plugins.microbot.util.npc.Rs2NpcModel;
import net.runelite.client.plugins.microbot.util.player.Rs2Player;
import net.runelite.client.plugins.microbot.util.reflection.Rs2Reflection;
import net.runelite.client.plugins.microbot.util.tabs.Rs2Tab;

import java.util.concurrent.TimeUnit;

import static net.runelite.api.gameval.ItemID.*;


public class ExampleScript extends Script {


    public static boolean test = false;

    public boolean run(ExampleConfig config) {
        Microbot.enableAutoRunOn = false;

        mainScheduledFuture = scheduledExecutorService.scheduleWithFixedDelay(() -> {
            try {
                if (!Microbot.isLoggedIn()) return;
                if (!super.run()) return;
                Point mousePosition = Microbot.getClient().getMouseCanvasPosition();
                System.out.println("Mouse X: " + mousePosition.getX() + ", Mouse Y: " + mousePosition.getY());
                Microbot.getMouse().click(246,84);
                sleep(2000);
                Microbot.getMouse().click(330,208);

                sleep(1000);
            } catch (Exception ex) {
                System.out.println("Error en loop: " + ex.getMessage());
            }

            Microbot.log("end of cycle");
        }, 0, 1000, TimeUnit.MILLISECONDS);

        return true;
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
        }
    }

    public boolean checkNpcHasHealthBar() {
        final boolean[] hasHealthBar = {false};

        Microbot.getClientThread().invoke(() -> {
            Actor interacting = Rs2Player.getLocalPlayer().getInteracting();

            if (interacting instanceof NPC) {
                NPC npc = (NPC) interacting;
                Rs2NpcModel wrappedNpc = new Rs2NpcModel(npc);
                int healthRatio = wrappedNpc.getHealthRatio();
                hasHealthBar[0] = healthRatio > 0;
            }

            if (hasHealthBar[0]) {
                System.out.println("[NPC] Health bar is visible.");
            } else {
                System.out.println("[NPC] No health bar.");
            }
        });

        return hasHealthBar[0];
    }


    public void checkNpcHealth() {
        Microbot.getClientThread().invoke(() -> {
            Actor interacting = Rs2Player.getLocalPlayer().getInteracting();

            if (interacting == null) {
                System.out.println("[LOG] No actor is interacting with the player.");
                return;
            }

            System.out.println("[LOG] Interacting actor class: " + interacting.getClass().getSimpleName());

            if (interacting instanceof NPC) {
                NPC npc = (NPC) interacting;
                Rs2NpcModel wrappedNpc = new Rs2NpcModel(npc);

                System.out.println("[LOG] NPC ID: " + wrappedNpc.getId());
                System.out.println("[LOG] Calling getHealthRatio()...");

                int healthRatio = wrappedNpc.getHealthRatio();

                System.out.println("[LOG] NPC Health Ratio: " + healthRatio);
            } else {
                System.out.println("[WARNING] Interacting actor is not an NPC!");
            }
        });
    }

    private void useApplePieOrHalf() {
        Rs2ItemModel applePie = Rs2Inventory.get(APPLE_PIE);
        Rs2ItemModel halfOfApplePie = Rs2Inventory.get(HALF_AN_APPLE_PIE);

        Microbot.log("entering manual eat mode");
        if (applePie != null) {
            Rs2Inventory.hover1(applePie);
        } else if (halfOfApplePie != null) {
            Rs2Inventory.hover1(halfOfApplePie);
        }
    }


    private void burnLog() {
            Rs2Inventory.waitForInventoryChanges(() -> {
                //Rs2Inventory.use("tinderbox");
                Rs2ItemModel tinderbox = Rs2Inventory.get(TINDERBOX); // or use item ID
                if (tinderbox != null) {
                    Rs2Inventory.hover(tinderbox);
                }
                if (Microbot.getClient().getRealSkillLevel(Skill.WOODCUTTING) < 15 || Rs2Inventory.contains(LOGS)) Rs2Inventory.interact(LOGS); else
                if (Microbot.getClient().getRealSkillLevel(Skill.WOODCUTTING) > 14 && Rs2Inventory.contains(OAK_LOGS)) Rs2Inventory.interact(OAK_LOGS);
            }, 300, 100);

            sleep(5000);
    }

    @Override
    public void shutdown() {
        super.shutdown();
    }
}