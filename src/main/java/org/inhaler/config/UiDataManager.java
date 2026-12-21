package org.inhaler.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import org.inhaler.module.ModuleManager;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Persistent data for the GUI-only Friends, Targets and Profiles panels. */
public final class UiDataManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("inhaler").resolve("ui.json");

    private static final Map<String, List<String>> LISTS = new LinkedHashMap<>();
    private static final Map<String, Map<String, Boolean>> PROFILES = new LinkedHashMap<>();
    private static final Map<String, Boolean> SETTINGS = new LinkedHashMap<>();

    static {
        LISTS.put("friends", new ArrayList<>());
        LISTS.put("targets", new ArrayList<>());
        SETTINGS.put("dim_background", true);
        SETTINGS.put("compact_rows", false);
    }

    private UiDataManager() {}

    public static void load() {
        if (!Files.exists(FILE)) return;
        try {
            String json = Files.readString(FILE);
            StoredData stored = GSON.fromJson(json, StoredData.class);
            if (stored == null) return;
            if (stored.lists != null) {
                for (String key : List.of("friends", "targets")) {
                    List<String> values = stored.lists.get(key);
                    if (values != null) LISTS.put(key, new ArrayList<>(values));
                }
            }
            if (stored.profiles != null) {
                PROFILES.clear();
                stored.profiles.forEach((name, states) -> {
                    if (name != null && states != null) PROFILES.put(name, new LinkedHashMap<>(states));
                });
            }
            if (stored.settings != null) SETTINGS.putAll(stored.settings);
        } catch (IOException | RuntimeException exception) {
            System.err.println("[Inhaler] Could not read GUI data: " + exception.getMessage());
        }
    }

    public static boolean setting(String key) { return SETTINGS.getOrDefault(key, false); }

    public static void setSetting(String key, boolean value) {
        if (!SETTINGS.containsKey(key)) return;
        SETTINGS.put(key, value);
        save();
    }

    public static void toggleSetting(String key) { setSetting(key, !setting(key)); }

    public static List<String> entries(String kind) {
        return Collections.unmodifiableList(LISTS.getOrDefault(kind, List.of()));
    }

    public static boolean addEntry(String kind, String value) {
        if (!LISTS.containsKey(kind) || value == null) return false;
        String clean = value.trim();
        if (clean.isEmpty() || clean.length() > 32) return false;
        List<String> values = LISTS.get(kind);
        if (values.stream().anyMatch(existing -> existing.equalsIgnoreCase(clean))) return false;
        values.add(clean);
        save();
        return true;
    }

    public static void removeEntry(String kind, String value) {
        List<String> values = LISTS.get(kind);
        if (values != null && values.remove(value)) save();
    }

    public static List<String> profiles() {
        return PROFILES.keySet().stream().sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    public static boolean saveProfile(String name) {
        String clean = cleanProfileName(name);
        if (clean == null) return false;
        Map<String, Boolean> states = new LinkedHashMap<>();
        for (ModuleManager.Module module : ModuleManager.all()) {
            states.put(module.id(), module.enabled());
        }
        PROFILES.put(clean, states);
        save();
        return true;
    }

    public static boolean loadProfile(String name) {
        Map<String, Boolean> states = PROFILES.get(name);
        if (states == null) return false;
        for (ModuleManager.Module module : ModuleManager.all()) {
            boolean enabled = states.getOrDefault(module.id(), false);
            module.setEnabled(enabled);
            ConfigManager.setEnabled(module.id(), enabled);
        }
        return true;
    }

    public static void deleteProfile(String name) {
        if (PROFILES.remove(name) != null) save();
    }

    private static String cleanProfileName(String name) {
        if (name == null) return null;
        String clean = name.trim();
        if (clean.isEmpty() || clean.length() > 24) return null;
        return clean;
    }

    private static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            StoredData stored = new StoredData();
            stored.lists = LISTS;
            stored.profiles = PROFILES;
            stored.settings = SETTINGS;
            Files.writeString(FILE, GSON.toJson(stored));
        } catch (IOException exception) {
            System.err.println("[Inhaler] Could not save GUI data: " + exception.getMessage());
        }
    }

    private static final class StoredData {
        private Map<String, List<String>> lists = new LinkedHashMap<>();
        private Map<String, Map<String, Boolean>> profiles = new LinkedHashMap<>();
        private Map<String, Boolean> settings = new LinkedHashMap<>();
    }
}
