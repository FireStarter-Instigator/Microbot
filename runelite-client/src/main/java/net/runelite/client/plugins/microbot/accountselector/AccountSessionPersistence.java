package net.runelite.client.plugins.microbot.accountselector;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.runelite.client.plugins.microbot.Microbot;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;

public class AccountSessionPersistence {
    private static final String SAVE_FILE = "account-session-data.json";
    private static final Gson gson = new Gson();
    private static final Type mapType = new TypeToken<Map<Integer, Microbot.AccountSessionData>>(){}.getType();

    public static void saveSessionMap() {
        try (FileWriter writer = new FileWriter(SAVE_FILE)) {
            gson.toJson(Microbot.accountSessionMap, writer);
            Microbot.log("Session map saved.");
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

        try (FileReader reader = new FileReader(file)) {
            Map<Integer, Microbot.AccountSessionData> loadedMap = gson.fromJson(reader, mapType);
            if (loadedMap != null) {
                Microbot.accountSessionMap = new HashMap<>(loadedMap);
                Microbot.log("Loaded saved session data");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
