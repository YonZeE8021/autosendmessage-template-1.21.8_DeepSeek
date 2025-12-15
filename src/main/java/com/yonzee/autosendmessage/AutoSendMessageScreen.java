package com.yonzee.autosendmessage;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.*;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;

public class AutoSendMessageScreen extends Screen {
    private final Screen parent;
    private final AutoSendMessageConfig config;
    private final List<EntryWidget> entryWidgets = new ArrayList<>();

    private static final int ENTRY_HEIGHT = 50;
    private static final int PADDING = 10;

    public AutoSendMessageScreen(Screen parent) {
        super(Text.literal("Auto Send Message"));
        this.parent = parent;
        this.config = AutoSendMessage.getConfig();
    }

    @Override
    protected void init() {
        super.init();

        // Header
        addDrawableChild(new TextWidget(
                width / 2 - 100, 20, 200, 20,
                Text.literal("自动消息发送器").formatted(Formatting.GOLD, Formatting.BOLD),
                textRenderer
        ));

        // Global toggle
        ButtonWidget globalToggleButton = ButtonWidget.builder(
                config.isEnabled() ? Text.literal("全局启用") : Text.literal("全局禁用"),
                button -> {
                    boolean newState = !config.isEnabled();
                    config.setEnabled(newState);
                    config.save();
                    button.setMessage(newState ? Text.literal("全局启用") : Text.literal("全局禁用"));
                }
        ).position(width / 2 - 100, 45).size(100, 20).build();
        addDrawableChild(globalToggleButton);

        // Toggle all entries
        ButtonWidget toggleAllButton = ButtonWidget.builder(Text.literal("全部启用/禁用"), button -> {
            boolean allEnabled = config.getEntries().stream().allMatch(e -> e.enabled);
            for (AutoSendMessageConfig.MessageEntry entry : config.getEntries()) {
                entry.enabled = !allEnabled;
            }
            config.save();
            refreshEntries();
        }).position(width / 2 + 5, 45).size(95, 20).build();
        addDrawableChild(toggleAllButton);

        // Entry list area
        int startY = 80;
        entryWidgets.clear();

        for (int i = 0; i < config.getEntries().size(); i++) {
            AutoSendMessageConfig.MessageEntry entry = config.getEntries().get(i);
            EntryWidget widget = new EntryWidget(i, startY + i * (ENTRY_HEIGHT + 5), entry);
            entryWidgets.add(widget);
            addDrawableChild(widget.deleteButton);
            addDrawableChild(widget.enabledButton);
            addDrawableChild(widget.nameField);
            addDrawableChild(widget.messageField);
            addDrawableChild(widget.intervalField);
            addDrawableChild(widget.loopButton);
            addDrawableChild(widget.commandButton);
            addDrawableChild(widget.resetButton);
        }

        // Control buttons
        ButtonWidget addButton = ButtonWidget.builder(Text.literal("添加新消息"), button -> {
            config.addEntry(new AutoSendMessageConfig.MessageEntry());
            config.save();
            refreshEntries();
        }).position(width / 2 - 155, height - 30).size(100, 20).build();
        addDrawableChild(addButton);

        ButtonWidget saveButton = ButtonWidget.builder(Text.literal("保存并关闭"), button -> {
            saveEntries();
            config.save();
            close();
        }).position(width / 2 - 50, height - 30).size(100, 20).build();
        addDrawableChild(saveButton);

        ButtonWidget cancelButton = ButtonWidget.builder(Text.literal("取消"), button -> close())
                .position(width / 2 + 55, height - 30).size(100, 20).build();
        addDrawableChild(cancelButton);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // ESC键关闭界面
        if (keyCode == 256) { // ESC key
            saveEntries();
            config.save();
            close();
            return true;
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void refreshEntries() {
        if (client != null) {
            client.setScreen(new AutoSendMessageScreen(parent));
        }
    }

    private void saveEntries() {
        for (EntryWidget widget : entryWidgets) {
            if (widget.index < config.getEntries().size()) {
                AutoSendMessageConfig.MessageEntry entry = config.getEntries().get(widget.index);
                entry.name = widget.nameField.getText();
                entry.content = widget.messageField.getText();
                try {
                    entry.interval = Integer.parseInt(widget.intervalField.getText());
                    if (entry.interval < 1) entry.interval = 1;
                    if (entry.interval > 3600) entry.interval = 3600;
                } catch (NumberFormatException e) {
                    entry.interval = 5;
                }
                entry.loop = widget.loopButton.isToggled();
                entry.enabled = widget.enabledButton.isToggled();
                entry.isCommand = widget.commandButton.isToggled();
            }
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        // 在1.21.8中，我们需要使用不同的方法来绘制背景
        // 避免调用renderBackground，因为它会应用模糊效果
        // 我们使用填充矩形来创建简单的背景
        context.fillGradient(0, 0, this.width, this.height, 0xC0101010, 0xD0101010);

        super.render(context, mouseX, mouseY, delta);

        // Draw labels
        context.drawText(textRenderer, "名称", PADDING, 95, 0xFFFFFF, false);
        context.drawText(textRenderer, "内容", 100, 95, 0xFFFFFF, false);
        context.drawText(textRenderer, "间隔(秒)", width - 220, 95, 0xFFFFFF, false);
        context.drawText(textRenderer, "循环", width - 150, 95, 0xFFFFFF, false);
        context.drawText(textRenderer, "指令", width - 100, 95, 0xFFFFFF, false);
    }

    @Override
    public void close() {
        saveEntries();
        config.save();
        super.close();
    }

    private class EntryWidget {
        final int index;
        final int y;
        final ButtonWidget deleteButton;
        final ToggleButtonWidget enabledButton;
        final TextFieldWidget nameField;
        final TextFieldWidget messageField;
        final TextFieldWidget intervalField;
        final ToggleButtonWidget loopButton;
        final ToggleButtonWidget commandButton;
        final ButtonWidget resetButton;

        EntryWidget(int index, int y, AutoSendMessageConfig.MessageEntry entry) {
            this.index = index;
            this.y = y;

            // Delete button
            deleteButton = ButtonWidget.builder(Text.literal("×").formatted(Formatting.RED), button -> {
                config.removeEntry(index);
                config.save();
                if (client != null) {
                    client.setScreen(new AutoSendMessageScreen(parent));
                }
            }).position(PADDING, y).size(20, 20).build();

            // Enabled toggle
            enabledButton = new ToggleButtonWidget(PADDING + 25, y, 20, 20, entry.enabled);

            // Name field
            nameField = new TextFieldWidget(textRenderer, 50, y, 150, 20, Text.literal("名称"));
            nameField.setText(entry.name);
            nameField.setMaxLength(50);

            // Message field
            messageField = new TextFieldWidget(textRenderer, 210, y, width - 450, 20, Text.literal("消息内容"));
            messageField.setText(entry.content);
            messageField.setMaxLength(256);

            // Interval field
            intervalField = new TextFieldWidget(textRenderer, width - 220, y, 60, 20, Text.literal("间隔"));
            intervalField.setText(String.valueOf(entry.interval));
            intervalField.setMaxLength(4);

            // Loop toggle
            loopButton = new ToggleButtonWidget(width - 150, y, 20, 20, entry.loop);

            // Command toggle
            commandButton = new ToggleButtonWidget(width - 100, y, 20, 20, entry.isCommand);

            // Reset button
            resetButton = ButtonWidget.builder(Text.literal("重置计时"), button -> {
                AutoSendMessage.getScheduler().resetEntry(index);
            }).position(width - 70, y).size(60, 20).build();
        }
    }
}