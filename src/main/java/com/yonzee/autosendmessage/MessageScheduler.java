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
    private int currentIndex = 0; // 当前发送的条目索引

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

        // 如果没有启用的条目，直接返回
        boolean hasEnabledEntry = false;
        for (AutoSendMessageConfig.MessageEntry entry : config.getEntries()) {
            if (entry.enabled) {
                hasEnabledEntry = true;
                break;
            }
        }

        if (!hasEnabledEntry) {
            return;
        }

        long currentTime = System.currentTimeMillis();

        // 从当前索引开始查找下一个可发送的条目
        int startIndex = currentIndex;
        boolean found = false;

        do {
            if (currentIndex >= config.getEntries().size()) {
                currentIndex = 0; // 循环到开头
                if (!config.isGlobalLoop()) {
                    break; // 如果全局循环未开启，停止发送
                }
            }

            AutoSendMessageConfig.MessageEntry entry = config.getEntries().get(currentIndex);

            if (entry.enabled && !entry.content.trim().isEmpty()) {
                long lastSent = lastSentTimes.getOrDefault(currentIndex, 0L);
                long intervalMs = entry.interval * 1000L;

                if (currentTime - lastSent >= intervalMs) {
                    sendMessage(client, entry);
                    lastSentTimes.put(currentIndex, currentTime);

                    // 移动到下一个条目
                    currentIndex++;
                    if (currentIndex >= config.getEntries().size()) {
                        currentIndex = 0;
                        if (!config.isGlobalLoop()) {
                            break; // 如果全局循环未开启，停止发送
                        }
                    }
                    found = true;
                    break;
                } else {
                    // 如果当前条目还没到发送时间，继续检查下一个
                    currentIndex++;
                }
            } else {
                // 跳过未启用的条目
                currentIndex++;
            }

            // 防止无限循环
            if (currentIndex >= config.getEntries().size()) {
                currentIndex = 0;
                if (!config.isGlobalLoop()) {
                    break;
                }
            }

        } while (currentIndex != startIndex);
    }

    private void sendMessage(MinecraftClient client, AutoSendMessageConfig.MessageEntry entry) {
        String message = entry.content.trim();

        if (client.player != null) {
            try {
                if (entry.isCommand) {
                    // 使用 sendChatCommand 发送命令
                    if (message.startsWith("/")) {
                        message = message.substring(1);
                    }
                    client.player.networkHandler.sendChatCommand(message);
                } else {
                    // 发送普通聊天消息
                    client.player.networkHandler.sendChatMessage(message);
                }

                // 发送反馈给玩家
                String prefix = entry.isCommand ? "§6[指令] " : "§b[消息] ";
                client.player.sendMessage(Text.literal("§a[AutoSend] " + prefix + "§f" +
                        (entry.isCommand ? "/" : "") + message), false);
            } catch (Exception e) {
                e.printStackTrace();
                client.player.sendMessage(Text.literal("§c[AutoSend] §7发送失败: " + e.getMessage()), false);
            }
        }
    }

    public void reset() {
        lastSentTimes.clear();
        currentIndex = 0;
    }

    public void resetAllTimers() {
        lastSentTimes.clear();
    }
}