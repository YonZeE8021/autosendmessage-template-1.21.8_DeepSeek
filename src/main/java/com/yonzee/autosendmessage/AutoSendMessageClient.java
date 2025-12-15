package com.yonzee.autosendmessage;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class AutoSendMessageClient implements ClientModInitializer {
    private static KeyBinding openGuiKey;

    @Override
    public void onInitializeClient() {
        // 注册快捷键 (M键)
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.autosendmessage.opengui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_M,
                "category.autosendmessage.general"
        ));

        // 监听快捷键
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (openGuiKey.wasPressed() && client.player != null && client.currentScreen == null) {
                client.setScreen(new AutoSendMessageScreen(null));
            }
        });
    }
}