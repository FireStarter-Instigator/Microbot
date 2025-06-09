package net.runelite.client.plugins.microbot.accountselector;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

import java.util.HashMap;
import java.util.Map;

@ConfigGroup("AutoLoginConfig")
public interface AutoLoginConfig extends Config {

    @ConfigItem(
            keyName = "usePersistentSessionData",
            name = "Use Persistent Session Data",
            description = "Use persistent session data"
    )
    default boolean usePersistentSessionData() {
        return true;
    }

    @ConfigItem(
            keyName = "useRandomWorld",
            name = "Use Random World",
            description = "Use random world selection"
    )
    default boolean useRandomWorld() {
        return true;
    }

    @ConfigItem(
            keyName = "world",
            name = "World",
            description = "Specific world to use if not random"
    )
    default int world() {
        return 301;
    }

    @ConfigItem(
            keyName = "isMember",
            name = "Is Member",
            description = "Whether the account is a member"
    )
    default boolean isMember() {
        return false;
    }

    @ConfigItem(
            keyName = "invertMossToggle",
            name = "Invert Moss Toggle",
            description = "Invert moss toggle logic"
    )
    default boolean invertMossToggle() {
        return false;
    }

    // Static utility method to load account data from resources
    static Map<String, AccountCredentials> loadAccountData(String fileName) {
        if (fileName == null || fileName.trim().isEmpty()) {
            System.err.println("No account data file specified");
            return new HashMap<>();
        }

        try {
            // Load from classpath (resources folder)
            ClassLoader classLoader = AutoLoginConfig.class.getClassLoader();
            java.io.InputStream inputStream = classLoader.getResourceAsStream(fileName);

            if (inputStream == null) {
                System.err.println("Account data file not found in resources: " + fileName);
                return new HashMap<>();
            }

            // Read the input stream to string
            String jsonContent = new String(inputStream.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            inputStream.close();

            Map<String, AccountCredentials> result = parseAccountDataFromJson(jsonContent);
            System.out.println("Successfully loaded " + result.size() + " accounts from resource: " + fileName);
            return result;

        } catch (Exception e) {
            System.err.println("Failed to load account data from resource: " + e.getMessage());
            e.printStackTrace();
            return new HashMap<>();
        }
    }

    // Helper method to parse JSON
    static Map<String, AccountCredentials> parseAccountDataFromJson(String json) {
        Map<String, AccountCredentials> result = new HashMap<>();

        try {
            JsonParser parser = new JsonParser();
            JsonObject rootObject = parser.parse(json).getAsJsonObject();

            // Check if accountData exists and is an array
            if (!rootObject.has("accountData")) {
                System.err.println("No 'accountData' field found in JSON");
                return result;
            }

            JsonArray accountDataArray = rootObject.getAsJsonArray("accountData");

            // Iterate through each account entry
            for (JsonElement element : accountDataArray) {
                JsonObject accountObject = element.getAsJsonObject();

                // Each object should have one key (the index) with credentials as value
                for (Map.Entry<String, JsonElement> entry : accountObject.entrySet()) {
                    String index = entry.getKey();
                    JsonObject credentials = entry.getValue().getAsJsonObject();

                    String username = credentials.get("username").getAsString();
                    String password = credentials.get("password").getAsString();

                    result.put(index, new AccountCredentials(username, password));
                }
            }

        } catch (Exception e) {
            System.err.println("Error parsing account data JSON: " + e.getMessage());
            e.printStackTrace();
        }

        return result;
    }
}