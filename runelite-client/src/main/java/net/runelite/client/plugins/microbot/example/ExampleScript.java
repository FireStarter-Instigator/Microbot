package net.runelite.client.plugins.microbot.example;

import net.runelite.api.Skill;
import net.runelite.client.plugins.microbot.Microbot;
import net.runelite.client.plugins.microbot.Script;
import net.runelite.client.plugins.microbot.util.inventory.Rs2Inventory;
import net.runelite.client.plugins.microbot.util.inventory.Rs2ItemModel;
import net.runelite.client.plugins.microbot.util.player.Rs2Player;

import java.util.List;
import java.util.concurrent.TimeUnit;

import static net.runelite.api.gameval.ItemID.*;
import static net.runelite.client.plugins.microbot.util.bank.Rs2Bank.isOpen;


public class ExampleScript extends Script {


    public static boolean test = false;

    public boolean run(ExampleConfig config) {
        Microbot.enableAutoRunOn = false;

        mainScheduledFuture = scheduledExecutorService.scheduleWithFixedDelay(() -> {
            try {
                if (!Microbot.isLoggedIn()) return;
                if (!super.run()) return;

                if (!Rs2Player.isInteracting()) {
                    List<Rs2ItemModel> bones = Rs2Inventory.getBones();

                    for (Rs2ItemModel bone : bones) {
                        Microbot.status = "Burying " + bone.name;

                        if (Rs2Inventory.hover1(bone)) {
                            Rs2Player.waitForAnimation(); // wait for bury to start
                            sleep(200, 250); // simulate reaction time
                            sleep(400, 600); // short delay before next
                        } else {
                            Microbot.log("Failed to hover over: " + bone.name);
                        }
                    }
                }
                sleep(1000,3000);
                Microbot.log("Bank is open: " + isOpen());
                //ShortestPathPlugin.walkToViaPanel(Rs2Bank.getNearestBank().getWorldPoint());
                sleep(1111);
            } catch (Exception ex) {
                System.out.println("Error en loop: " + ex.getMessage());
            }

        }, 0, 1000, TimeUnit.MILLISECONDS);

        return true;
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