package net.runelite.client.plugins.microbot.monkscript;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;

@ConfigGroup("monkkiller")
public interface MonkKillerConfig extends Config {

    @ConfigItem(
            keyName = "defenseLevel",
            name = "Stop Defence When",
            description = "Stops the script when this defence level is reached"
    )
    @Range(
            min = 1,
            max = 99
    )
    default int defenseLevel() {
        return 70; // Default value set to 60
    }
}
