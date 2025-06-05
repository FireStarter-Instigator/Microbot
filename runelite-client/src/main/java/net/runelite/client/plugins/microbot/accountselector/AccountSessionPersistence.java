package net.runelite.client.plugins.microbot.accountselector;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
<<<<<<< Updated upstream
=======
import lombok.Getter;
import lombok.Setter;
>>>>>>> Stashed changes
import net.runelite.client.plugins.microbot.Microbot;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

public class AccountSessionPersistence {
    private static final String SAVE_FILE = "account-session-data.json";
    private static final Gson gson = new Gson();
    private static final Type mapType = new TypeToken<Map<Integer, Microbot.AccountSessionData>>(){}.getType();
<<<<<<< Updated upstream

    public static void saveSessionMap() {
        try (FileWriter writer = new FileWriter(SAVE_FILE)) {
            gson.toJson(Microbot.accountSessionMap, writer);
            Microbot.log("Session map saved.");
=======
    @Setter
    @Getter
    private static long totalPluginRuntime = 0;
    public static boolean fileExists() {
        return fileName != null && new File(fileName).exists();
    }

    public static void saveSessionMap() {
        if (fileName == null) {
            Microbot.log("Session map not saved: no file name set.");
            return;
        }
        try (FileWriter writer = new FileWriter(fileName)) {
            // Wrap the existing data with total runtime
            JsonObject root = new JsonObject();
            root.addProperty("totalPluginRuntime", totalPluginRuntime);
            root.add("accounts", gson.toJsonTree(Microbot.accountSessionMap));

            writer.write(root.toString());
            Microbot.log("Session map saved to: " + fileName);
>>>>>>> Stashed changes
        } catch (Exception e) {
            Microbot.log("Failed to save session map: " + e.getMessage());
            e.printStackTrace();
        }
    }


    public static void loadSessionMap() {
        File file = new File(SAVE_FILE);
        if (!file.exists()) {
            Microbot.log("No previous session map found. Starting fresh.");
            return;
        }

<<<<<<< Updated upstream
        try (FileReader reader = new FileReader(file)) {
            Map<Integer, Microbot.AccountSessionData> loadedMap = gson.fromJson(reader, mapType);
            if (loadedMap != null) {
                Microbot.accountSessionMap = new HashMap<>(loadedMap);
                Microbot.log("Loaded saved session data");
=======
        try {
            String content = new String(Files.readAllBytes(Paths.get(fileName)));

            // Try new format first
            if (content.trim().startsWith("{") && content.contains("totalPluginRuntime")) {
                JsonObject root = gson.fromJson(content, JsonObject.class);
                totalPluginRuntime = root.has("totalPluginRuntime") ? root.get("totalPluginRuntime").getAsLong() : 0;

                if (root.has("accounts")) {
                    Map<Integer, Microbot.AccountSessionData> loadedMap = gson.fromJson(root.get("accounts"), mapType);
                    if (loadedMap != null) {
                        Microbot.accountSessionMap = new HashMap<>(loadedMap);
                    }
                }
            } else {
                // Fallback to old format
                try (FileReader reader = new FileReader(file)) {
                    Map<Integer, Microbot.AccountSessionData> loadedMap = gson.fromJson(reader, mapType);
                    if (loadedMap != null) {
                        Microbot.accountSessionMap = new HashMap<>(loadedMap);
                    }
                    totalPluginRuntime = 0; // Reset for old files
                }
>>>>>>> Stashed changes
            }

            Microbot.log("Loaded saved session data from: " + fileName);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
