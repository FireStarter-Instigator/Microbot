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
            position = 1,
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
            keyName = "invertMossToggle",
            name = "Invert MossKiller Start",
            description = "Start MossKiller before MonkKiller instead of after",
            position = 3
    )
    default boolean invertMossToggle() {
        return false;
    }

    @ConfigItem(
            keyName = "startingAccountIndex",
            name = "Starting Account Index",
            description = "Which account index to start with (0-11)",
            position = 4
    )
    default int startingAccountIndex() {
        return 0; // Default behavior stays the same
    }

<<<<<<< Updated upstream
=======
    @ConfigItem(
            keyName = "sessionFileName",
            name = "Session File Name",
            description = "Custom filename for account session tracking data (e.g., session-data-1.json)",
            position = 8
    )
    default String sessionFileName() {
        return "account-session-data-freshies.json";
    }

    @ConfigItem(
            keyName = "usePersistentSessionData",
            name = "Use Saved Session State",
            description = "Start from the lowest-played account and persist turn/activity tracking instead of using config-based toggles.",
            position = 9
    )
    default boolean usePersistentSessionData() {
        return true;
    }


>>>>>>> Stashed changes
    @ConfigSection(
            name = "Accounts",
            description = "Accounts",
            position = 2,
            closedByDefault = true
    )
    String accountsSection = "accounts";

    // Account 1
    @ConfigItem(keyName = "account1Username", name = "Account 1 Username", description = "", section = accountsSection
    )
    default String account1Username() { return "rich.tomie960498@outlook.com"; }

    @ConfigItem(keyName = "account1Password", name = "Account 1 Password", description = "", section = accountsSection)
    default String account1Password() { return "tpakg3il"; }

    // Account 2
    @ConfigItem(keyName = "account2Username", name = "Account 2 Username", description = "", section = accountsSection)
    default String account2Username() { return "drema.gibbs89232@hotmail.com"; }

    @ConfigItem(keyName = "account2Password", name = "Account 2 Password", description = "", section = accountsSection)
    default String account2Password() { return "envg0hle"; }

    // Account 3
    @ConfigItem(keyName = "account3Username", name = "Account 3 Username", description = "", section = accountsSection)
    default String account3Username() { return "milly.allison50350@outlook.com"; }

    @ConfigItem(keyName = "account3Password", name = "Account 3 Password", description = "", section = accountsSection)
    default String account3Password() { return "cm9fmr0a"; }

    // Account 4
    @ConfigItem(keyName = "account4Username", name = "Account 4 Username", description = "", section = accountsSection)
    default String account4Username() { return "baker.graydon103936@mail.com"; }

    @ConfigItem(keyName = "account4Password", name = "Account 4 Password", description = "", section = accountsSection)
    default String account4Password() { return "116cjdtr"; }

    // Account 5
    @ConfigItem(keyName = "account5Username", name = "Account 5 Username", description = "", section = accountsSection)
    default String account5Username() { return "baxter.ernestine177480@outlook.com"; }

    @ConfigItem(keyName = "account5Password", name = "Account 5 Password", description = "", section = accountsSection)
    default String account5Password() { return "xcl7ngcl"; }

    // Account 6
    @ConfigItem(keyName = "account6Username", name = "Account 6 Username", description = "", section = accountsSection)
    default String account6Username() { return "mejia.gwyn46872@gmail.com"; }

    @ConfigItem(keyName = "account6Password", name = "Account 6 Password", description = "", section = accountsSection)
    default String account6Password() { return "5ikld7gq"; }

    // Account 7
    @ConfigItem(keyName = "account7Username", name = "Account 7 Username", description = "", section = accountsSection)
    default String account7Username() { return "casper.vance41080@yahoo.com"; }

    @ConfigItem(keyName = "account7Password", name = "Account 7 Password", description = "", section = accountsSection)
    default String account7Password() { return "kelhjm59"; }

    // Account 8
    @ConfigItem(keyName = "account8Username", name = "Account 8 Username", description = "", section = accountsSection)
    default String account8Username() { return "knight.nan24304@yahoo.com"; }

    @ConfigItem(keyName = "account8Password", name = "Account 8 Password", description = "", section = accountsSection)
    default String account8Password() { return "ordyhb5u"; }

    // Account 9
    @ConfigItem(keyName = "account9Username", name = "Account 9 Username", description = "", section = accountsSection)
    default String account9Username() { return "acosta.jayvion4080@aol.com"; }

    @ConfigItem(keyName = "account9Password", name = "Account 9 Password", description = "", section = accountsSection)
    default String account9Password() { return "1jxvi3m8"; }

    // Account 10
    @ConfigItem(keyName = "account10Username", name = "Account 10 Username", description = "", section = accountsSection)
    default String account10Username() { return "malik.woodard36120@aol.com"; }

    @ConfigItem(keyName = "account10Password", name = "Account 10 Password", description = "", section = accountsSection)
    default String account10Password() { return "kxshuvif"; }

    // Account 11
    @ConfigItem(keyName = "account11Username", name = "Account 11 Username", description = "", position = 10, section = accountsSection)
    default String account11Username() { return "ari.pineda87300@outlook.com"; }

    @ConfigItem(keyName = "account11Password", name = "Account 11 Password", description = "", position = 11, section = accountsSection)
    default String account11Password() { return "mrk5wr3k"; }

    // Account 12
    @ConfigItem(keyName = "account12Username", name = "Account 12 Username", description = "", position = 12, section = accountsSection)
    default String account12Username() { return "morales.nina236880@outlook.com"; }

    @ConfigItem(keyName = "account12Password", name = "Account 12 Password", description = "", position = 13, section = accountsSection)
    default String account12Password() { return "vtsdzjlf"; }
}
