package net.runelite.client.plugins.microbot.example;

import net.runelite.api.Skill;
import net.runelite.client.plugins.microbot.Microbot;
import net.runelite.client.plugins.microbot.Script;
import net.runelite.client.plugins.microbot.util.inventory.Rs2Inventory;
import net.runelite.client.plugins.microbot.util.inventory.Rs2ItemModel;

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

               useApplePieOrHalf();
               sleep(5000);
            } catch (Exception ex) {
                System.out.println("Error en loop: " + ex.getMessage());
            }

        }, 0, 1000, TimeUnit.MILLISECONDS);

        return true;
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