package net.runelite.client.plugins.microbot.Stew;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("example")
public interface StewConfig extends Config {

    @ConfigItem(
            keyName = "muleTrader",
            name = "Mule Trader ",
            description = "Enable this to be the mule trading over goods",
            position = 0
    )
    default boolean trader() {
        return false;
    }

    @ConfigItem(
            keyName = "clanInviter",
            name = "Clan Inviter",
            description = "Enable this to be the Clan Inviter",
            position = 0
    )
    default boolean clanInviter() {
        return false;
    }

    @ConfigItem(
            keyName = "massClanTrade",
            name = "Mass Clan Trade",
            description = "Trade all clan members below Administrator rank in order"
    )
    default boolean massClanTrade() {
        return false;
    }


}
