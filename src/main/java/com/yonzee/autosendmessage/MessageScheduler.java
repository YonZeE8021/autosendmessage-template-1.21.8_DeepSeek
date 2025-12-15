package com.yonzee.autosendmessage;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.util.HashMap;
import java.util.Map;

public class MessageScheduler {
    private final AutoSendMessageConfig config;
    private final Map<Integer, Long> lastSentTimes = new HashMap<>();
    private boolean registered = false;

    public MessageScheduler(AutoSendMessageConfig config) {
        this.config = config;
        registerEvents();
    }

    private void registerEvents() {
        if (!registered) {
            ClientTickEvents.END_CLIENT_TICK.register(this::onClientTick);
            ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> reset());
            registered = true;
        }
    }

    private void onClientTick(MinecraftClient client) {
        if (!config.isEnabled() || client.player == null || client.world == null) {
            return;
        }

        long currentTime = System.currentTimeMillis();

        for (int i = 0; i < config.getEntries().size(); i++) {
            AutoSendMessageConfig.MessageEntry entry = config.getEntries().get(i);

            if (!entry.enabled || entry.content.trim().isEmpty()) {
                continue;
            }

            long lastSent = lastSentTimes.getOrDefault(i, 0L);
            long intervalMs = entry.interval * 1000L;

            if (currentTime - lastSent >= intervalMs) {
                sendMessage(client, entry);
                lastSentTimes.put(i, currentTime);

                if (!entry.loop) {
                    entry.enabled = false;
                    config.save();
                }
            }
        }
    }

    private void sendMessage(MinecraftClient client, AutoSendMessageConfig.MessageEntry entry) {
        String message = entry.content.trim();

        if (client.player != null) {
            if (entry.isCommand) {
                // 在1.21.8中，发送命令的方法可能是不同的
                // 我们先尝试直接发送带有斜杠的消息
                if (!message.startsWith("/")) {
                    message = "/" + message;
                }
                // 发送命令
                client.player.networkHandler.sendChatMessage(message);
            } else {
                // 发送普通聊天消息
                client.player.networkHandler.sendChatMessage(message);
            }

            // Send feedback to player
            client.player.sendMessage(Text.literal("§a[AutoSend] §7发送: §f" + message), false);
        }
    }

    public void reset() {
        lastSentTimes.clear();
    }

    public void resetEntry(int index) {
        lastSentTimes.remove(index);
    }
}