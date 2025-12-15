package com.yonzee.autosendmessage;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AutoSendMessage implements ModInitializer {
    public static final String MOD_ID = "autosendmessage";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static AutoSendMessageConfig config;
    private static MessageScheduler scheduler;

    @Override
    public void onInitialize() {
        LOGGER.info("AutoSendMessage Mod Initializing");

        // Load config
        config = AutoSendMessageConfig.load();

        // Initialize scheduler
        scheduler = new MessageScheduler(config);

        LOGGER.info("AutoSendMessage Mod Initialized");
    }

    public static AutoSendMessageConfig getConfig() {
        return config;
    }

    public static MessageScheduler getScheduler() {
        return scheduler;
    }
}