package org.inhaler.module;

import net.minecraft.client.MinecraftClient;
import org.inhaler.config.ConfigManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * Small client-module registry. Modules register here instead of being hard-coded
 * into the ClickGUI, so additional Minecraft features can be added independently.
 */
public final class ModuleManager {
    private static final List<Module> MODULES = new ArrayList<>();
    private static boolean initialized;
    private static double previousGamma = 1.0;

    private ModuleManager() {}

    public static void initialize() {
        if (initialized) return;
        initialized = true;

        register(new Module(
                "render.fullbright",
                "Fullbright",
                "Render",
                "Raises the game brightness while enabled.",
                enabled -> {
                    MinecraftClient client = MinecraftClient.getInstance();
                    if (client == null || client.options == null) return;
                    if (enabled) {
                        previousGamma = client.options.getGamma().getValue();
                        client.options.getGamma().setValue(16.0);
                    } else {
                        client.options.getGamma().setValue(previousGamma);
                    }
                }
        ));

        for (Module module : MODULES) {
            if (ConfigManager.isEnabled(module.id())) {
                module.setEnabled(true);
            }
        }
    }

    public static void register(Module module) {
        MODULES.add(module);
    }

    public static List<Module> all() {
        return Collections.unmodifiableList(MODULES);
    }

    public static List<Module> inCategory(String category) {
        return MODULES.stream()
                .filter(module -> module.category().equalsIgnoreCase(category))
                .toList();
    }

    public static void toggle(Module module) {
        module.setEnabled(!module.enabled());
        ConfigManager.setEnabled(module.id(), module.enabled());
    }

    public static final class Module {
        private final String id;
        private final String name;
        private final String category;
        private final String description;
        private final Consumer<Boolean> onToggle;
        private boolean enabled;

        public Module(String id, String name, String category, String description,
                      Consumer<Boolean> onToggle) {
            this.id = id;
            this.name = name;
            this.category = category;
            this.description = description;
            this.onToggle = onToggle;
        }

        public String id() { return id; }
        public String name() { return name; }
        public String category() { return category; }
        public String description() { return description; }
        public boolean enabled() { return enabled; }

        public void setEnabled(boolean enabled) {
            if (this.enabled == enabled) return;
            this.enabled = enabled;
            onToggle.accept(enabled);
        }
    }
}
