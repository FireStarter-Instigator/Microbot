package net.runelite.client.plugins.microbot.accountselector;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;

@ConfigGroup("AutoLoginConfig")
public interface AutoLoginConfig extends Config {
    @ConfigSection(
            name = "General",
            description = "General",
            position = 0,
            closedByDefault = false
    )
    String generalSection = "general";

    @ConfigItem(
            keyName = "World",
            name = "World",
            description = "World",
            position = 0,
            section = generalSection
    )
    default int world() { return 360; }

    @ConfigItem(
            keyName = "Is Member",
            name = "Is Member",
            description = "use Member worlds",
            position = 0,
            section = generalSection
    )
    default boolean isMember() { return false; }

    @ConfigItem(
            keyName = "RandomWorld",
            name = "RandomWorld",
            description = "use random worlds",
            position = 0,
            section = generalSection
    )
    default boolean useRandomWorld() { return true; }

    @ConfigItem(
            keyName = "account1Username",
            name = "Account 1 Username",
            description = "Primary account username"
    )
    default String account1Username() {
        return "baxter.ernestine177480@outlook.com";
    }

    @ConfigItem(
            keyName = "account1Password",
            name = "Account 1 Password",
            description = "Primary account password"
    )
    default String account1Password() {
        return "xcl7ngcl";
    }

    @ConfigItem(
            keyName = "account2Username",
            name = "Account 2 Username",
            description = "Secondary account username"
    )
    default String account2Username() {
        return "mejia.gwyn46872@gmail.com";
    }

    @ConfigItem(
            keyName = "account2Password",
            name = "Account 2 Password",
            description = "Secondary account password"
    )
    default String account2Password() {
        return "5ikld7gq";
    }


    @ConfigItem(
            keyName = "account3 Username",
            name = "Account 3 Username",
            description = "Secondary account username"
    )
    default String account3Username() {
        return "casper.vance41080@yahoo.com";
    }

    @ConfigItem(
            keyName = "account3Password",
            name = "Account 3 Password",
            description = "3rd account password"
    )
    default String account3Password() {
        return "kelhjm59";
    }

    @ConfigItem(
            keyName = "account4Username",
            name = "Account 4 Username",
            description = "4th account username"
    )
    default String account4Username() {
        return "hines.clemie129033@gmail.com";
    }

    @ConfigItem(
            keyName = "account4Password",
            name = "Account 4 Password",
            description = "4th account password"
    )
    default String account4Password() {
        return "ourexde2";
    }

    @ConfigItem(
            keyName = "account5Username",
            name = "Account 5 Username",
            description = "5th account username"
    )
    default String account5Username() {
        return "holmes.bartholomew54684@yahoo.com";
    }

    @ConfigItem(
            keyName = "account5Password",
            name = "Account 5 Password",
            description = "5th account password"
    )
    default String account5Password() {
        return "ipvsr0ej";
    }

    @ConfigItem(
            keyName = "account6Username",
            name = "Account 6 Username",
            description = "6th account username"
    )
    default String account6Username() {
        return "knight.nan24304@yahoo.com";
    }

    @ConfigItem(
            keyName = "account6Password",
            name = "Account 6 Password",
            description = "6th account password"
    )
    default String account6Password() {
        return "ordyhb5u";
    }

    @ConfigItem(
            keyName = "account7Username",
            name = "Account 7 Username",
            description = "7th account username"
    )
    default String account7Username() {
        return "acosta.jayvion4080@aol.com";
    }

    @ConfigItem(
            keyName = "account7Password",
            name = "Account 7 Password",
            description = "7th account password"
    )
    default String account7Password() {
        return "1jxvi3m8";
    }

}
