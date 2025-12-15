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
    private ScrollableWidget scrollableWidget;
    private double scrollAmount = 0.0;
    private double maxScroll = 0.0;

    private static final int ENTRY_HEIGHT = 50;
    private static final int PADDING = 10;
    private static final int VISIBLE_ENTRIES = 6; // 可见条目数量

    public AutoSendMessageScreen(Screen parent) {
        super(Text.literal("自动消息发送器"));
        this.parent = parent;
        this.config = AutoSendMessage.getConfig();
    }

    @Override
    protected void init() {
        super.init();

        // 计算滚动区域
        int totalHeight = config.getEntries().size() * (ENTRY_HEIGHT + 5);
        int visibleHeight = VISIBLE_ENTRIES * (ENTRY_HEIGHT + 5);
        maxScroll = Math.max(0, totalHeight - visibleHeight + 20);

        // Header
        addDrawableChild(new TextWidget(
                width / 2 - 100, 20, 200, 20,
                Text.literal("自动消息发送器").formatted(Formatting.GOLD, Formatting.BOLD),
                textRenderer
        ));

        // 全局启用/禁用按钮（带颜色）
        ButtonWidget globalToggleButton = ButtonWidget.builder(
                config.isEnabled() ?
                        Text.literal("自动发送：§a启用").formatted(Formatting.GREEN) :
                        Text.literal("自动发送：§c禁用").formatted(Formatting.RED),
                button -> {
                    boolean newState = !config.isEnabled();
                    config.setEnabled(newState);
                    config.save();
                    button.setMessage(newState ?
                            Text.literal("自动发送：§a启用").formatted(Formatting.GREEN) :
                            Text.literal("自动发送：§c禁用").formatted(Formatting.RED));
                }
        ).position(width / 2 - 100, 45).size(100, 20).build();
        addDrawableChild(globalToggleButton);

        // 全局循环按钮
        ButtonWidget globalLoopButton = ButtonWidget.builder(
                config.isGlobalLoop() ?
                        Text.literal("循环：§a启用") :
                        Text.literal("循环：§c禁用"),
                button -> {
                    boolean newState = !config.isGlobalLoop();
                    config.setGlobalLoop(newState);
                    config.save();
                    button.setMessage(newState ?
                            Text.literal("循环：§a启用") :
                            Text.literal("循环：§c禁用"));
                }
        ).position(width / 2 + 5, 45).size(95, 20).build();
        addDrawableChild(globalLoopButton);

        // 创建条目列表区域（可滚动）
        createEntryList();

        // 控制按钮
        ButtonWidget addMessageButton = ButtonWidget.builder(Text.literal("添加新消息"), button -> {
            config.addEntry(new AutoSendMessageConfig.MessageEntry());
            config.save();
            refreshScreen();
        }).position(width / 2 - 155, height - 60).size(100, 20).build();
        addDrawableChild(addMessageButton);

        ButtonWidget addCommandButton = ButtonWidget.builder(Text.literal("添加新指令"), button -> {
            AutoSendMessageConfig.MessageEntry entry = new AutoSendMessageConfig.MessageEntry();
            entry.name = "新指令";
            entry.isCommand = true;
            config.addEntry(entry);
            config.save();
            refreshScreen();
        }).position(width / 2 - 50, height - 60).size(100, 20).build();
        addDrawableChild(addCommandButton);

        ButtonWidget saveButton = ButtonWidget.builder(Text.literal("保存并关闭"), button -> {
            saveEntries();
            config.save();
            close();
        }).position(width / 2 + 55, height - 60).size(100, 20).build();
        addDrawableChild(saveButton);

        // 重置所有计时按钮
        ButtonWidget resetAllButton = ButtonWidget.builder(Text.literal("重置所有计时"), button -> {
            AutoSendMessage.getScheduler().resetAllTimers();
        }).position(width / 2 - 155, height - 35).size(150, 20).build();
        addDrawableChild(resetAllButton);

        ButtonWidget cancelButton = ButtonWidget.builder(Text.literal("取消"), button -> close())
                .position(width / 2 + 5, height - 35).size(100, 20).build();
        addDrawableChild(cancelButton);
    }

    private void createEntryList() {
        entryWidgets.clear();

        int startY = 80;
        int visibleStartIndex = (int)(scrollAmount / (ENTRY_HEIGHT + 5));
        int visibleEndIndex = Math.min(visibleStartIndex + VISIBLE_ENTRIES, config.getEntries().size());

        for (int i = visibleStartIndex; i < visibleEndIndex; i++) {
            AutoSendMessageConfig.MessageEntry entry = config.getEntries().get(i);
            int displayY = startY + (i - visibleStartIndex) * (ENTRY_HEIGHT + 5) - (int)scrollAmount % (ENTRY_HEIGHT + 5);

            // 只创建可见区域内的条目
            if (displayY >= startY - ENTRY_HEIGHT && displayY <= height - 100) {
                EntryWidget widget = new EntryWidget(i, displayY, entry);
                entryWidgets.add(widget);
                addDrawableChild(widget.deleteButton);
                addDrawableChild(widget.enabledButton);
                addDrawableChild(widget.nameField);
                addDrawableChild(widget.messageField);
                addDrawableChild(widget.intervalField);
                addDrawableChild(widget.loopButton);
                addDrawableChild(widget.commandButton);
            }
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        // 处理鼠标滚轮滚动
        double newScroll = scrollAmount - verticalAmount * 20;
        scrollAmount = Math.max(0, Math.min(maxScroll, newScroll));
        clearAndInit(); // 重新初始化以更新显示
        return true;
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

    private void refreshScreen() {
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
        // 绘制背景
        context.fillGradient(0, 0, this.width, this.height, 0xC0101010, 0xD0101010);

        // 绘制滚动区域背景
        context.fill(5, 75, width - 5, height - 70, 0x80000000);

        // 绘制滚动条
        if (maxScroll > 0) {
            int scrollbarHeight = (int)((height - 150) * (height - 150) / (config.getEntries().size() * (ENTRY_HEIGHT + 5) + 20));
            int scrollbarY = 80 + (int)((height - 150 - scrollbarHeight) * (scrollAmount / maxScroll));
            context.fill(width - 10, scrollbarY, width - 5, scrollbarY + scrollbarHeight, 0xFF888888);
        }

        super.render(context, mouseX, mouseY, delta);

        // 绘制列标题
        context.drawText(textRenderer, "名称", 30, 85, 0xFFFFFF, false);
        context.drawText(textRenderer, "内容", 120, 85, 0xFFFFFF, false);
        context.drawText(textRenderer, "间隔(秒)", width - 220, 85, 0xFFFFFF, false);
        context.drawText(textRenderer, "循环", width - 150, 85, 0xFFFFFF, false);
        context.drawText(textRenderer, "指令", width - 100, 85, 0xFFFFFF, false);
        context.drawText(textRenderer, "启用", 10, 85, 0xFFFFFF, false);

        // 显示当前条目数量和滚动提示
        String infoText = String.format("条目: %d/%d", (int)(scrollAmount / (ENTRY_HEIGHT + 5)) + 1, config.getEntries().size());
        context.drawText(textRenderer, infoText, width - 120, 60, 0xAAAAAA, false);

        if (maxScroll > 0) {
            context.drawText(textRenderer, "使用鼠标滚轮滚动", width - 150, height - 55, 0x888888, false);
        }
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

        EntryWidget(int index, int y, AutoSendMessageConfig.MessageEntry entry) {
            this.index = index;
            this.y = y;

            // 删除按钮
            deleteButton = ButtonWidget.builder(Text.literal("×").formatted(Formatting.RED), button -> {
                config.removeEntry(index);
                config.save();
                refreshScreen();
            }).position(PADDING, y).size(20, 20).build();

            // 启用开关
            enabledButton = new ToggleButtonWidget(PADDING, y + 25, 20, 20, entry.enabled);

            // 名称输入框
            nameField = new TextFieldWidget(textRenderer, 30, y, 85, 20, Text.literal("名称"));
            nameField.setText(entry.name);
            nameField.setMaxLength(20);

            // 消息/指令内容输入框
            messageField = new TextFieldWidget(textRenderer, 120, y, width - 350, 20,
                    entry.isCommand ? Text.literal("指令内容") : Text.literal("消息内容"));
            messageField.setText(entry.content);
            messageField.setMaxLength(256);

            // 间隔输入框
            intervalField = new TextFieldWidget(textRenderer, width - 220, y, 60, 20, Text.literal("间隔"));
            intervalField.setText(String.valueOf(entry.interval));
            intervalField.setMaxLength(4);

            // 循环开关
            loopButton = new ToggleButtonWidget(width - 150, y, 20, 20, entry.loop);

            // 指令开关
            commandButton = new ToggleButtonWidget(width - 100, y, 20, 20, entry.isCommand);
            commandButton.active = false; // 禁止切换，类型在添加时确定
        }
    }
}