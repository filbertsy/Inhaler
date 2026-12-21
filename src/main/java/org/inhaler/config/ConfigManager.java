package org.inhaler.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type MAP_TYPE = new TypeToken<Map<String, Boolean>>() {}.getType();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("inhaler").resolve("modules.json");
    private static final Map<String, Boolean> MODULES = new LinkedHashMap<>();

    private ConfigManager() {}

    public static boolean isEnabled(String id) {
        return MODULES.getOrDefault(id, false);
    }

    public static void setEnabled(String id, boolean enabled) {
        MODULES.put(id, enabled);
        save();
    }

    public static void load() {
        if (!Files.exists(FILE)) return;
        try {
            Map<String, Boolean> loaded = GSON.fromJson(Files.readString(FILE), MAP_TYPE);
            if (loaded != null) MODULES.putAll(loaded);
        } catch (IOException | RuntimeException exception) {
            System.err.println("[Inhaler] Could not read module config: " + exception.getMessage());
        }
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(MODULES, MAP_TYPE));
        } catch (IOException exception) {
            System.err.println("[Inhaler] Could not save module config: " + exception.getMessage());
        }
    }
}
