package org.inhaler;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.inhaler.config.ConfigManager;
import org.lwjgl.glfw.GLFW;

public final class InhalerClient implements ClientModInitializer {
    private static KeyBinding openGuiKey;

    @Override
    public void onInitializeClient() {
        ConfigManager.load();
        org.inhaler.config.UiDataManager.load();
        org.inhaler.module.ModuleManager.initialize();
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.inhaler.open_gui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "category.inhaler"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new InhalerScreen());
                } else if (client.currentScreen instanceof InhalerScreen) {
                    client.setScreen(null);
                }
            }
        });
    }

    public static MinecraftClient client() {
        return MinecraftClient.getInstance();
    }
}
