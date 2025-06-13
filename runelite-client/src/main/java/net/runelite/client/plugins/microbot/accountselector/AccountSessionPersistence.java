package net.runelite.client.plugins.microbot.accountselector;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import lombok.Getter;
import lombok.Setter;
import net.runelite.client.plugins.microbot.Microbot;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;

public class AccountSessionPersistence {
    @Setter
    private static String fileName = null;
    private static final Gson gson = new Gson();
    private static final Type mapType = new TypeToken<Map<Integer, Microbot.AccountSessionData>>(){}.getType();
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

        String tmpFile = fileName + ".tmp";

        try (FileWriter writer = new FileWriter(tmpFile)) {
            JsonObject root = new JsonObject();
            root.addProperty("totalPluginRuntime", totalPluginRuntime);
            root.add("accounts", gson.toJsonTree(Microbot.accountSessionMap));

            writer.write(root.toString());
            writer.flush();
        } catch (Exception e) {
            Microbot.log("Failed to write temp session file: " + e.getMessage());
            e.printStackTrace();
            return;
        }

        try {
            // Only create backup if original file exists
            File originalFile = new File(fileName);
            if (originalFile.exists()) {
                Files.copy(Paths.get(fileName), Paths.get(fileName + ".bak"), StandardCopyOption.REPLACE_EXISTING);
            }

            Files.move(Paths.get(tmpFile), Paths.get(fileName), StandardCopyOption.REPLACE_EXISTING);
            Microbot.log("Session map safely saved to: " + fileName + " at " + java.time.LocalTime.now());
        } catch (Exception e) {
            Microbot.log("Failed to replace original session file: " + e.getMessage());
            e.printStackTrace();
        }
    }


    public static void loadSessionMap() {
        if (fileName == null) {
            Microbot.log("No session file name set, skipping load.");
            return;
        }
        File file = new File(fileName);
        if (!file.exists()) {
            Microbot.log("No session file found at: " + fileName);
            return;
        }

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
            }

            Microbot.log("Loaded saved session data from: " + fileName);
        } catch (Exception e) {
            Microbot.log("Failed to load session data: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static boolean safeManualSave() {
        if (fileName == null) {
            Microbot.log("No file name set. Cannot save session data.");
            return false;
        }

        File file = new File(fileName);
        if (file.exists()) {
            Microbot.log("WARNING: File already exists: " + fileName + ". Manual save skipped to prevent overwriting existing data.");
            return false;
        }

        saveSessionMap(); // This will do the actual writing
        return true;
    }

}
