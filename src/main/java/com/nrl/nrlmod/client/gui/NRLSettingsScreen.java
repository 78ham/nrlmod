package com.nrl.nrlmod.client.gui;

import com.nrl.nrlmod.client.NRLRadioManager;
import com.nrl.nrlmod.config.NRLConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * NRL 管理面板 (v5 重构版)。
 * <p>
 * 4 个 Tab: 服务器 / 频道 / 消息 / 配置。
 * <p>
 * 重构要点:
 * 1. 去除设备 Tab (无实际用途)。
 * 2. 去除 Web 端口、登录功能 (纯 UDP 模式)。
 * 3. 合并原"群组"和"房间"为统一的"频道" Tab。
 * 4. 服务器列表起始 Y 修正, 不再与功能按钮重叠。
 * 5. 消息 Tab 添加时间戳、自己消息高亮、系统消息、回车发送、滚动。
 * 6. 服务器列表高亮当前连接的服务器, 切换后立即反馈。
 */
public class NRLSettingsScreen extends Screen {

    private static final String[] TAB_NAMES = {"服务器", "频道", "消息", "配置"};
    private int currentTab;

    /** 团队署名, 显示在面板右下角 */
    private static final String CREDIT_TEXT = "由 78han 团队研发";

    // 服务器 Tab
    private EditBox hostField, udpPortField, callSignField, ssidField, dmridField, passwordField;

    // 频道 Tab
    private EditBox channelSearchField;
    private static boolean showRoomAdmin = false;

    // 消息 Tab
    private EditBox messageField;
    private int messageScroll = 0;

    // 配置 Tab: 设备下拉
    private boolean inputDeviceDropdownOpen = false;
    private boolean outputDeviceDropdownOpen = false;
    private List<String> inputDevices = java.util.Collections.emptyList();
    private List<String> outputDevices = java.util.Collections.emptyList();

    // 通用列表按钮 (服务器/频道), tick 中按签名重建; 支持滚动
    private final List<Button> listButtons = new ArrayList<>();
    private String listSignature = "";
    private int listScroll = 0;

    // 输入框标签
    private static final class FieldLabel { String text; int x; int y; }
    private final List<FieldLabel> fieldLabels = new ArrayList<>();

    private int tickCount = 0;

    public NRLSettingsScreen() {
        this(0);
    }

    private NRLSettingsScreen(int tab) {
        super(Component.literal("NRL Radio Communicator"));
        this.currentTab = Math.max(0, Math.min(tab, TAB_NAMES.length - 1));
    }

    @Override
    protected void init() {
        fieldLabels.clear();
        listButtons.clear();
        listSignature = "";

        int tabW = Math.min(100, (this.width - 20) / TAB_NAMES.length);
        int tabStartX = (this.width - tabW * TAB_NAMES.length) / 2;
        for (int i = 0; i < TAB_NAMES.length; i++) {
            final int tabIdx = i;
            addRenderableWidget(Button.builder(
                            Component.literal((i == currentTab ? "[ " : "  ") + TAB_NAMES[i] + (i == currentTab ? " ]" : "  ")),
                            btn -> switchTab(tabIdx))
                    .bounds(tabStartX + i * tabW, 8, tabW - 2, 20)
                    .build());
        }

        NRLRadioManager radio = NRLRadioManager.getInstance();
        if (radio.getState() == NRLRadioManager.ConnectionState.DISCONNECTED) {
            saveConnectionConfig();
            radio.connect();
        }

        listScroll = 0;
        buildTab();
    }

    /**
     * 切换 Tab: 保存当前输入值后重建 Screen。
     */
    private void switchTab(int tab) {
        if (tab == currentTab) return;
        saveConnectionConfig();
        Minecraft.getInstance().gui.setScreen(new NRLSettingsScreen(tab));
    }

    private void buildTab() {
        switch (currentTab) {
            case 0 -> buildServerTab();
            case 1 -> buildChannelTab();
            case 2 -> buildMessageTab();
            case 3 -> {
                // 加载音频设备列表, 并在开头插入"系统默认"选项
                inputDevices = new ArrayList<>(com.nrl.nrlmod.audio.AudioCapture.listInputDevices());
                outputDevices = new ArrayList<>(com.nrl.nrlmod.audio.AudioPlayer.listOutputDevices());
                inputDevices.add(0, "系统默认");
                outputDevices.add(0, "系统默认");
                buildConfigTab();
            }
        }
    }

    // ===================== 服务器 Tab =====================

    private void buildServerTab() {
        int leftX = Math.max(20, (this.width - 620) / 2);
        int fieldW = 200, fieldH = 16, step = 24;
        int y = 44;

        hostField = field(leftX, y, fieldW, fieldH, NRLConfig.SERVER_HOST.get(), "服务器IP或域名");
        label("服务器地址", leftX, y);
        udpPortField = field(leftX, y += step, fieldW, fieldH, String.valueOf(NRLConfig.SERVER_UDP_PORT.get()), "60050");
        label("UDP端口", leftX, y);
        callSignField = field(leftX, y += step, fieldW, fieldH, NRLConfig.DEVICE_CALLSIGN.get(), "你的呼号");
        label("设备呼号", leftX, y);
        ssidField = field(leftX, y += step, fieldW, fieldH, String.valueOf(NRLConfig.DEVICE_SSID.get()), "1");
        label("设备SSID", leftX, y);
        dmridField = field(leftX, y += step, fieldW, fieldH, NRLConfig.DEVICE_DMRID.get(), "123456");
        label("DMR ID", leftX, y);
        passwordField = field(leftX, y += step, fieldW, fieldH, NRLConfig.DEVICE_PASSWORD.get(), "留空则不验证");
        label("设备密码", leftX, y);

        // 右侧操作按钮
        int rightX = leftX + 270;
        int by = 52;
        addRenderableWidget(Button.builder(Component.literal("连接"),
                        btn -> { saveConnectionConfig(); NRLRadioManager.getInstance().connect(); })
                .bounds(rightX, by, 95, 20).build());
        addRenderableWidget(Button.builder(Component.literal("断开"),
                        btn -> NRLRadioManager.getInstance().disconnect())
                .bounds(rightX + 105, by, 95, 20).build());
        addRenderableWidget(Button.builder(Component.literal("刷新服务器列表"),
                        btn -> NRLRadioManager.getInstance().fetchServerList())
                .bounds(rightX, by + 26, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("刷新频道"),
                        btn -> NRLRadioManager.getInstance().refreshGroupList())
                .bounds(rightX, by + 52, 200, 20).build());
    }

    private EditBox field(int x, int y, int w, int h, String value, String hint) {
        EditBox box = new EditBox(this.font, x, y, w, h, Component.literal(""));
        box.setMaxLength(100);
        box.setValue(value == null ? "" : value);
        box.setHint(Component.literal(hint));
        addRenderableWidget(box);
        return box;
    }

    private void label(String text, int x, int y) {
        FieldLabel fl = new FieldLabel();
        fl.text = text + ":";
        fl.x = x;
        fl.y = y - 9;
        fieldLabels.add(fl);
    }

    private void saveConnectionConfig() {
        if (hostField != null) NRLConfig.SERVER_HOST.set(hostField.getValue());
        if (udpPortField != null) try { NRLConfig.SERVER_UDP_PORT.set(Integer.parseInt(udpPortField.getValue())); } catch (NumberFormatException ignored) {}
        if (callSignField != null) NRLConfig.DEVICE_CALLSIGN.set(callSignField.getValue());
        if (ssidField != null) try { NRLConfig.DEVICE_SSID.set(Integer.parseInt(ssidField.getValue())); } catch (NumberFormatException ignored) {}
        if (dmridField != null) NRLConfig.DEVICE_DMRID.set(dmridField.getValue());
        if (passwordField != null) NRLConfig.DEVICE_PASSWORD.set(passwordField.getValue());
    }

    // ===================== 频道 Tab =====================

    private void buildChannelTab() {
        int leftX = Math.max(20, (this.width - 560) / 2);
        int y = 40;

        channelSearchField = field(leftX, y, 180, 16, "", "搜索频道名称或ID");
        channelSearchField.setMaxLength(40);
        addRenderableWidget(Button.builder(Component.literal("刷新频道"),
                        btn -> NRLRadioManager.getInstance().refreshGroupList())
                .bounds(leftX + 190, y, 80, 16).build());

        addRenderableWidget(Button.builder(
                        Component.literal(showRoomAdmin ? "▼ 管理" : "▶ 管理"),
                        btn -> { showRoomAdmin = !showRoomAdmin; switchTab(currentTab); })
                .bounds(leftX, y + 24, 60, 16).build());
    }

    // ===================== 消息 Tab =====================

    private void buildMessageTab() {
        int leftX = Math.max(20, (this.width - 600) / 2);
        int fieldW = Math.min(420, this.width - leftX - 90);
        messageField = new EditBox(this.font, leftX, this.height - 36, fieldW, 16, Component.literal(""));
        messageField.setMaxLength(200);
        messageField.setHint(Component.literal("输入消息, 回车或点发送"));
        addRenderableWidget(messageField);
        addRenderableWidget(Button.builder(Component.literal("发送"),
                        btn -> sendMessage())
                .bounds(leftX + fieldW + 10, this.height - 36, 80, 20).build());
    }

    private void sendMessage() {
        String t = messageField.getValue();
        if (!t.isEmpty()) {
            NRLRadioManager.getInstance().sendTextMessage(t);
            messageField.setValue("");
        }
    }

    // ===================== 配置 Tab =====================

    private void buildConfigTab() {
        int leftX = Math.max(20, (this.width - 440) / 2);
        int rightX = leftX + 220;
        int y = 40;

        // === 左列: 音频设备设置 ===
        gg_text(fieldLabels, "---- 音频设备 ----", leftX, y - 9);

        // 麦克风设备下拉列表按钮
        String curInput = NRLConfig.AUDIO_INPUT_DEVICE.get();
        String inputDisplay = curInput.isEmpty() ? "系统默认" : curInput;
        addRenderableWidget(Button.builder(
                        Component.literal("麦克风: " + inputDisplay),
                        btn -> { inputDeviceDropdownOpen = !inputDeviceDropdownOpen; outputDeviceDropdownOpen = false; })
                .bounds(leftX, y, 200, 16).build());

        // 扬声器设备下拉列表按钮
        y += 22;
        String curOutput = NRLConfig.AUDIO_OUTPUT_DEVICE.get();
        String outputDisplay = curOutput.isEmpty() ? "系统默认" : curOutput;
        addRenderableWidget(Button.builder(
                        Component.literal("扬声器: " + outputDisplay),
                        btn -> { outputDeviceDropdownOpen = !outputDeviceDropdownOpen; inputDeviceDropdownOpen = false; })
                .bounds(leftX, y, 200, 16).build());

        // 输入增益滑块 (按钮组: - [1.0] +)
        y += 26;
        gg_text(fieldLabels, "输入增益:", leftX, y - 9);
        addRenderableWidget(Button.builder(Component.literal("-"),
                        btn -> adjustGain(NRLConfig.AUDIO_INPUT_GAIN, -0.1))
                .bounds(leftX, y, 30, 16).build());
        addRenderableWidget(Button.builder(Component.literal("+"),
                        btn -> adjustGain(NRLConfig.AUDIO_INPUT_GAIN, 0.1))
                .bounds(leftX + 140, y, 30, 16).build());

        // 输出音量滑块 (按钮组: - [1.0] +)
        y += 26;
        gg_text(fieldLabels, "输出音量:", leftX, y - 9);
        addRenderableWidget(Button.builder(Component.literal("-"),
                        btn -> adjustGain(NRLConfig.AUDIO_OUTPUT_VOLUME, -0.1))
                .bounds(leftX, y, 30, 16).build());
        addRenderableWidget(Button.builder(Component.literal("+"),
                        btn -> adjustGain(NRLConfig.AUDIO_OUTPUT_VOLUME, 0.1))
                .bounds(leftX + 140, y, 30, 16).build());

        // === 右列: 开关选项 + 运行状态 ===
        y = 40;
        gg_text(fieldLabels, "---- 开关 ----", rightX, y - 9);
        configToggle(rightX, y, "HUD显示", NRLConfig.HUD_ENABLED);
        configToggle(rightX, y += 22, "自动连接", NRLConfig.AUDIO_AUTO_CONNECT);
        configToggle(rightX, y += 22, "SSID自动后缀", NRLConfig.DEVICE_SSID_AUTO_SUFFIX);
        configToggle(rightX, y += 22, "启动静音", NRLConfig.AUDIO_MUTED_ON_START);
    }

    private void adjustGain(NRLConfig.ConfigValue<Double> cfg, double delta) {
        double v = cfg.get() + delta;
        if (v < 0.1) v = 0.1;
        if (v > 5.0) v = 5.0;
        cfg.set(Math.round(v * 10) / 10.0);
    }

    private void gg_text(List<FieldLabel> labels, String text, int x, int y) {
        FieldLabel fl = new FieldLabel();
        fl.text = text;
        fl.x = x;
        fl.y = y;
        labels.add(fl);
    }

    private void configToggle(int x, int y, String label, NRLConfig.ConfigValue<Boolean> cfg) {
        addRenderableWidget(Button.builder(
                        Component.literal(label + ": " + (cfg.get() ? "开" : "关")),
                        btn -> {
                            cfg.set(!cfg.get());
                            btn.setMessage(Component.literal(label + ": " + (cfg.get() ? "开" : "关")));
                        })
                .bounds(x, y, 200, 20).build());
    }

    // ===================== 渲染 =====================

    @Override
    public void extractRenderState(GuiGraphicsExtractor gg, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(gg, mouseX, mouseY, partialTick);

        NRLRadioManager radio = NRLRadioManager.getInstance();

        for (FieldLabel fl : fieldLabels) {
            gg.text(this.font, fl.text, fl.x, fl.y, 0xFFFF00);
        }

        gg.text(this.font, "[NRL] " + radio.getStatusMessage(), 20, this.height - 22, 0xFFFFFF);
        gg.text(this.font, CREDIT_TEXT, this.width - this.font.width(CREDIT_TEXT) - 4, this.height - 12, 0x888888);

        switch (currentTab) {
            case 0 -> renderServer(gg, radio);
            case 1 -> renderChannel(gg, radio);
            case 2 -> renderMessage(gg, radio);
            case 3 -> renderConfig(gg, radio);
        }
    }

    private void renderServer(GuiGraphicsExtractor gg, NRLRadioManager radio) {
        int leftX = Math.max(20, (this.width - 620) / 2);

        // 服务器列表标题 - 放在左侧字段下方, 避开右侧按钮
        // 左侧字段最后在 y=44+24*5=164, 标题从 y=180 开始
        int listY = 180;
        gg.text(this.font, "当前连接: " + (radio.isConnected() ? "\u25CF " : "\u25CB ")
                + (radio.getCurrentServerName().isEmpty() ? NRLConfig.SERVER_HOST.get() : radio.getCurrentServerName())
                + " (呼号:" + NRLConfig.DEVICE_CALLSIGN.get() + "-" + radio.getEffectiveSsid() + ")",
                leftX, listY, radio.isConnected() ? 0x00FF00 : 0xFF6600);
        gg.text(this.font, "可用服务器 (点击切换, ★为当前):", leftX, listY + 18, 0xAAAAFF);
        if (radio.getServerList().isEmpty()) {
            gg.text(this.font, "  [暂无, 点右侧「刷新服务器列表」]", leftX, listY + 36, 0x888888);
        }
    }

    private void renderChannel(GuiGraphicsExtractor gg, NRLRadioManager radio) {
        int leftX = Math.max(20, (this.width - 560) / 2);
        int boxY = 64;
        gg.fill(leftX, boxY, leftX + 360, boxY + 18, 0x60000000);
        gg.text(this.font, "\u2605 当前频道: " + radio.getCurrentGroupName() + " (ID:" + radio.getCurrentGroupId() + ")",
                leftX + 4, boxY + 4, 0x00FF00);

        int listY = 88;
        gg.text(this.font, "频道列表 (点击切换, ★为当前):", leftX, listY, 0xAAAAFF);
        if (radio.getGroups().isEmpty()) {
            gg.text(this.font, "  [暂无频道, 请先连接后点「刷新频道」]", leftX, listY + 18, 0x888888);
        }
    }

    private void renderMessage(GuiGraphicsExtractor gg, NRLRadioManager radio) {
        int leftX = Math.max(20, (this.width - 600) / 2);
        int listY = 40, listEndY = this.height - 50, lineH = 14;
        var messages = radio.getMessages();
        gg.text(this.font, "消息记录 (共 " + messages.size() + " 条, 滚轮滚动, 回车发送):",
                leftX, listY - 10, 0xFFFFFF);
        if (messages.isEmpty()) {
            gg.text(this.font, "  [暂无消息, 在下方输入框输入内容]", leftX, listY + 10, 0x888888);
            return;
        }

        int maxW = Math.min(600, this.width - leftX - 20);
        int visibleLines = (listEndY - listY) / lineH;
        if (messageScroll < 0) messageScroll = 0;
        if (messageScroll > Math.max(0, messages.size() - visibleLines)) {
            messageScroll = Math.max(0, messages.size() - visibleLines);
        }

        int totalLines = messages.size();
        int startIdx = totalLines - messageScroll - 1;
        int y = listEndY - lineH;
        for (int i = startIdx; i >= 0 && y > listY; i--, y -= lineH) {
            var msg = messages.get(i);
            String line;
            int color;
            if (msg.isSystem()) {
                line = "[系统] " + msg.content;
                color = 0x88FF88;
            } else {
                String time = formatTime(msg.timestamp);
                line = "[" + time + "] " + msg.sender + ": " + msg.content;
                color = msg.isSelf() ? 0x00FFFF : 0xDDDDDD;
            }
            if (this.font.width(line) > maxW) {
                line = this.font.plainSubstrByWidth(line, maxW - 10) + "...";
            }
            gg.text(this.font, line, leftX, y, color);
        }
    }

    private String formatTime(long timestamp) {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.setTimeInMillis(timestamp);
        int h = cal.get(java.util.Calendar.HOUR_OF_DAY);
        int m = cal.get(java.util.Calendar.MINUTE);
        return String.format("%02d:%02d", h, m);
    }

    private void renderConfig(GuiGraphicsExtractor gg, NRLRadioManager radio) {
        int leftX = Math.max(20, (this.width - 440) / 2);
        int rightX = leftX + 220;

        // === 左列: 增益数值显示 ===
        int y = 40 + 48; // 增益行位置 = 设备按钮下方
        // 输入增益值
        String gainStr = String.format("%.1f", NRLConfig.AUDIO_INPUT_GAIN.get());
        gg.text(this.font, gainStr + "x", leftX + 60, y + 4, 0x00FF00);
        // 增益条 (绿色矩形)
        int barX = leftX + 40, barY = y + 8, barW = 80, barH = 4;
        gg.fill(barX, barY, barX + barW, barY + barH, 0xFF333333);
        int filledW = (int) (barW * (NRLConfig.AUDIO_INPUT_GAIN.get() / 5.0));
        gg.fill(barX, barY, barX + filledW, barY + barH, 0xFF00AA00);

        y += 26;
        // 输出音量值
        String volStr = String.format("%.1f", NRLConfig.AUDIO_OUTPUT_VOLUME.get());
        gg.text(this.font, volStr + "x", leftX + 60, y + 4, 0x00FF00);
        // 音量条
        barY = y + 8;
        gg.fill(barX, barY, barX + barW, barY + barH, 0xFF333333);
        filledW = (int) (barW * (NRLConfig.AUDIO_OUTPUT_VOLUME.get() / 5.0));
        gg.fill(barX, barY, barX + filledW, barY + barH, 0xFF0066FF);

        // === 右列: 运行状态 ===
        y = 40 + 100;
        gg.text(this.font, "---- 运行状态 ----", rightX, y, 0xAAAAFF);
        gg.text(this.font, "连接: " + radio.getState(), rightX, y + 18, 0xCCCCCC);
        gg.text(this.font, "服务器: " + (radio.getCurrentServerName().isEmpty() ? NRLConfig.SERVER_HOST.get() : radio.getCurrentServerName()),
                rightX, y + 36, 0xCCCCCC);
        gg.text(this.font, "呼号: " + NRLConfig.DEVICE_CALLSIGN.get() + "-" + radio.getEffectiveSsid(),
                rightX, y + 54, 0xCCCCCC);
        gg.text(this.font, "PTT: " + (radio.isPTTActive() ? "发射中" : "空闲"),
                rightX, y + 72, radio.isPTTActive() ? 0xFF0000 : 0x888888);
        gg.text(this.font, "收听: " + (radio.isMuted() ? "静音" : "开启"), rightX, y + 90, 0x888888);
        gg.text(this.font, "在线设备: " + radio.getOnlineDevices().size(), rightX, y + 108, 0x888888);
        gg.text(this.font, "收包: " + radio.getPacketsReceived(), rightX, y + 126, 0x888888);
        gg.text(this.font, "发包: " + radio.getPacketsSent(), rightX, y + 144, 0x888888);

        // === 下拉列表渲染 ===
        if (inputDeviceDropdownOpen) {
            renderDeviceDropdown(gg, leftX, 40 + 16, inputDevices,
                    NRLConfig.AUDIO_INPUT_DEVICE.get(), true);
        }
        if (outputDeviceDropdownOpen) {
            renderDeviceDropdown(gg, leftX, 40 + 22 + 16, outputDevices,
                    NRLConfig.AUDIO_OUTPUT_DEVICE.get(), false);
        }
    }

    /**
     * 渲染设备下拉列表 (覆盖在其他控件之上的半透明列表)。
     */
    private void renderDeviceDropdown(GuiGraphicsExtractor gg, int x, int y,
                                       List<String> devices, String current, boolean isInput) {
        int lineH = 14;
        int maxVisible = Math.min(devices.size(), 8);
        int ddWidth = 200;
        int ddHeight = maxVisible * lineH + 6;
        int ddY = y + 2;

        // 半透明背景
        gg.fill(x, ddY, x + ddWidth, ddY + ddHeight, 0xE0000000);
        // 边框
        gg.fill(x, ddY, x + ddWidth, ddY + 1, 0xFF666666);
        gg.fill(x, ddY + ddHeight - 1, x + ddWidth, ddY + ddHeight, 0xFF666666);
        gg.fill(x, ddY, x + 1, ddY + ddHeight, 0xFF666666);
        gg.fill(x + ddWidth - 1, ddY, x + ddWidth, ddY + ddHeight, 0xFF666666);

        for (int i = 0; i < maxVisible; i++) {
            String dev = devices.get(i);
            int itemY = ddY + 3 + i * lineH;
            int bg = (i % 2 == 0) ? 0x40000000 : 0x20000000;
            gg.fill(x + 2, itemY, x + ddWidth - 2, itemY + lineH - 1, bg);
            boolean isCurrent = (current.isEmpty() && dev.equals("系统默认"))
                    || dev.equals(current);
            int color = isCurrent ? 0x00FF00 : 0xCCCCCC;
            String mark = isCurrent ? "★ " : "   ";
            gg.text(this.font, mark + dev, x + 6, itemY + 2, color);
        }
    }

    // ===================== tick: 构建列表按钮 (带滚动) =====================

    private void rebuildDynamicLists(NRLRadioManager radio) {
        if (currentTab == 0) {
            int leftX = Math.max(20, (this.width - 620) / 2);
            int startY = 200; // 在标题和当前连接信息下方
            buildServerButtons(radio, leftX, startY);
        } else if (currentTab == 1) {
            int leftX = Math.max(20, (this.width - 560) / 2);
            int startY = 108;
            buildChannelButtons(radio, leftX, startY);
        }
    }

    private void buildServerButtons(NRLRadioManager radio, int x, int startY) {
        List<String> labels = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        StringBuilder sig = new StringBuilder();

        for (var s : radio.getServerList()) {
            sig.append("S").append(s.host).append(s.port);
            boolean isCurrent = radio.isCurrentServer(s.host, s.port);
            String mark = isCurrent ? "★ " : "   ";
            labels.add(mark + s.name + " (" + s.host + ":" + s.port + ") 在线 " + s.onlineCount + "/" + s.totalCount);
            final String h = s.host, p = s.port, n = s.name;
            actions.add(() -> radio.selectServer(h, p, n));
        }

        rebuildListButtons(labels, actions, sig.toString(), x, startY, 380, 14);
    }

    private void buildChannelButtons(NRLRadioManager radio, int x, int startY) {
        List<String> labels = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        StringBuilder sig = new StringBuilder();

        int current = radio.getCurrentGroupId();
        String filter = channelSearchField != null ? channelSearchField.getValue().toLowerCase().trim() : "";
        for (var g : radio.getGroups()) {
            if (!filter.isEmpty() && !g.name.toLowerCase().contains(filter)
                    && !String.valueOf(g.id).contains(filter)) {
                continue;
            }
            sig.append("G").append(g.id);
            String mark = g.id == current ? "★ " : "   ";
            labels.add(mark + "[" + g.id + "] " + g.name);
            final int id = g.id;
            actions.add(() -> radio.switchGroup(id));
        }

        rebuildListButtons(labels, actions, sig.toString(), x, startY, 360, 14);
    }

    private void rebuildListButtons(List<String> labels, List<Runnable> actions,
                                     String signature, int x, int startY, int btnW, int btnH) {
        if (signature.equals(listSignature) && listButtons.size() == labels.size()) return;

        listButtons.forEach(this::removeWidget);
        listButtons.clear();
        listSignature = signature;

        int maxY = this.height - 40;
        int step = btnH + 2;
        int totalH = maxY - startY;
        int maxVisible = Math.max(1, totalH / step);

        if (listScroll < 0) listScroll = 0;
        if (listScroll > Math.max(0, labels.size() - maxVisible)) {
            listScroll = Math.max(0, labels.size() - maxVisible);
        }

        for (int i = listScroll; i < labels.size() && (i - listScroll) < maxVisible; i++) {
            final int idx = i;
            int y = startY + (i - listScroll) * step;
            Button b = Button.builder(Component.literal(labels.get(i)), btn -> actions.get(idx).run())
                    .bounds(x, y, btnW, btnH).build();
            listButtons.add(b);
            addRenderableWidget(b);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (currentTab == 0 || currentTab == 1) {
            if (scrollY > 0) listScroll = Math.max(0, listScroll - 3);
            else listScroll += 3;
            listSignature = "";
        } else if (currentTab == 2) {
            if (scrollY > 0) messageScroll = Math.max(0, messageScroll - 3);
            else messageScroll += 3;
        }
        return true;
    }

    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean inside) {
        // 配置 Tab: 处理设备下拉列表点击
        if (currentTab == 3 && inside) {
            double mx = event.x();
            double my = event.y();

            if (inputDeviceDropdownOpen) {
                int leftX = Math.max(20, (this.width - 440) / 2);
                if (handleDeviceDropdownClick(mx, my, leftX, 40 + 16, inputDevices, true)) {
                    inputDeviceDropdownOpen = false;
                    return true;
                }
            }
            if (outputDeviceDropdownOpen) {
                int leftX = Math.max(20, (this.width - 440) / 2);
                if (handleDeviceDropdownClick(mx, my, leftX, 40 + 38, outputDevices, false)) {
                    outputDeviceDropdownOpen = false;
                    return true;
                }
            }
        }
        return super.mouseClicked(event, inside);
    }

    /**
     * 处理设备下拉列表的点击。
     * @return true 如果点击命中了下拉列表项
     */
    private boolean handleDeviceDropdownClick(double mx, double my, int x, int y,
                                               List<String> devices, boolean isInput) {
        int lineH = 14;
        int maxVisible = Math.min(devices.size(), 8);
        int ddWidth = 200;
        int ddY = y + 2;
        int ddHeight = maxVisible * lineH + 6;

        if (mx < x || mx > x + ddWidth || my < ddY || my > ddY + ddHeight) {
            return false;
        }

        int clickedIdx = (int) ((my - ddY - 3) / lineH);
        if (clickedIdx < 0 || clickedIdx >= maxVisible) return false;

        String selected = devices.get(clickedIdx);
        if (selected.equals("系统默认")) selected = "";

        if (isInput) {
            NRLConfig.AUDIO_INPUT_DEVICE.set(selected);
        } else {
            NRLConfig.AUDIO_OUTPUT_DEVICE.set(selected);
        }
        // 重建 Screen 刷新按钮显示
        Minecraft.getInstance().gui.setScreen(new NRLSettingsScreen(3));
        return true;
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        // 消息 Tab: 回车发送
        if (currentTab == 2 && messageField != null && messageField.isFocused()
                && event.key() == org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER) {
            sendMessage();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void tick() {
        super.tick();
        NRLRadioManager radio = NRLRadioManager.getInstance();
        rebuildDynamicLists(radio);
        if (++tickCount >= 40) {
            tickCount = 0;
            if (radio.isConnected()) {
                radio.refreshGroupList();
            }
        }
    }
}
