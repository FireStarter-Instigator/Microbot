package net.runelite.client.plugins.microbot.BoL;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("BoL")
public interface BoLConfig extends Config {
    // avoid logging out
    @ConfigItem(
            keyName = "neverLogOut",
            name = "Never log out",
            description = "Never log out"
    )
    default boolean neverLogout() {
        return false;
    }

    @ConfigItem(
            keyName = "eatPie",
            name = "eatPie",
            description = "eatPie when walking"
    )
    default boolean eatPie() {
        return false;
    }

    @ConfigItem(
            keyName = "Dialogues",
            name = "Dialogues",
            description = "every tick runs continue dialogues"
    )
    default boolean Dialogues() {
        return false;
    }

}
