package com.yonzee.autosendmessage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class AutoSendMessageConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("autosendmessage.json");

    private List<MessageEntry> entries = new ArrayList<>();
    private boolean enabled = true;
    private boolean globalLoop = false; // 全局循环设置

    public static class MessageEntry {
        public String name = "新消息";
        public String content = "";
        public int interval = 5; // 秒
        public boolean loop = false;
        public boolean enabled = true;
        public boolean isCommand = false;

        public MessageEntry() {}

        public MessageEntry(String name, String content, int interval, boolean loop, boolean enabled, boolean isCommand) {
            this.name = name;
            this.content = content;
            this.interval = interval;
            this.loop = loop;
            this.enabled = enabled;
            this.isCommand = isCommand;
        }
    }

    public List<MessageEntry> getEntries() {
        return entries;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isGlobalLoop() {
        return globalLoop;
    }

    public void setGlobalLoop(boolean globalLoop) {
        this.globalLoop = globalLoop;
    }

    public void addEntry(MessageEntry entry) {
        entries.add(entry);
    }

    public void removeEntry(int index) {
        if (index >= 0 && index < entries.size()) {
            entries.remove(index);
        }
    }

    public static AutoSendMessageConfig load() {
        try {
            if (Files.exists(CONFIG_PATH)) {
                return GSON.fromJson(new FileReader(CONFIG_PATH.toFile()), AutoSendMessageConfig.class);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return new AutoSendMessageConfig();
    }

    public void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (FileWriter writer = new FileWriter(CONFIG_PATH.toFile())) {
                GSON.toJson(this, writer);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}