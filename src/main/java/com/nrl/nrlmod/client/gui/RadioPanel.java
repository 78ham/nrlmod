package com.nrl.nrlmod.client.gui;

import com.nrl.nrlmod.audio.AudioCapture;
import com.nrl.nrlmod.audio.AudioPlayer;
import com.nrl.nrlmod.client.NRLRadioManager;
import com.nrl.nrlmod.client.NRLRadioManager.ConnectionState;
import com.nrl.nrlmod.client.NRLRadioManager.GroupInfo;
import com.nrl.nrlmod.client.NRLRadioManager.ServerInfo;
import com.nrl.nrlmod.client.NRLRadioManager.TextMessage;
import com.nrl.nrlmod.config.ConnectionProfile;
import com.nrl.nrlmod.config.NRLConfig;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

import static com.nrl.nrlmod.client.gui.RadioStyle.*;

/**
 * 一个屏幕保留四页草稿。每帧按同一组矩形绘制并命中测试，不在 tick 中重建原生控件。
 * Minecraft 版本适配层只负责绘图、原生文本输入和事件转换。
 */
public final class RadioPanel {
    public enum Key { TAB, UP, DOWN, ENTER, SPACE, ESCAPE, PREVIOUS, NEXT, OTHER }

    public static final class Input {
        public final String name;
        public final int maxLength;
        public String value;

        private Input(String name, int maxLength, String value) {
            this.name = name;
            this.maxLength = maxLength;
            this.value = value;
        }

        public boolean secret() { return "password".equals(name); }

        public String mask(String text) {
            StringBuilder result = new StringBuilder();
            for (int i = 0; i < text.length(); i++) result.append('*');
            return result.toString();
        }
    }

    public static final class Control {
        public final String id, label;
        public final int x, y, width, height;
        public final Input input;
        private final Runnable action;

        Control(String id, String label, int x, int y, int width, int height, Input input, Runnable action) {
            this.id = id;
            this.label = label;
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.input = input;
            this.action = action;
        }

        public boolean contains(double mx, double my) {
            return mx >= x && mx < x + width && my >= y && my < y + height;
        }
    }

    private static final String[] TABS = {"server", "channel", "messages", "settings"};
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)
            .withZone(ZoneId.systemDefault());
    private final NRLRadioManager radio;
    private final Runnable close;
    private final Input host, port, call, ssid, dmr, password;
    private final Input search = new Input("search", 64, "");
    private final Input draft = new Input("draft", 200, "");
    private final List<Control> controls = new ArrayList<>();
    private String focus = "";
    private String notice = "";
    private long noticeUntil;
    private int tab, ticks, scroll, maxScroll, pageSize, messageScroll;
    private boolean directoryOnly;
    private int picker;
    private CompletableFuture<List<String>> devices;
    private List<GroupInfo> filtered = Collections.emptyList(), lastGroups;
    private String filter = "";
    private final List<Line> lines = new ArrayList<>();
    private List<TextMessage> sourceMessages = Collections.emptyList();
    private int wrapWidth;
    private String systemLabel = "";

    // 布局只在 draw 中使用，不跨帧持有游戏的绘图状态。
    private RadioCanvas c;
    private int mouseX, mouseY, left, top, width, height, bodyX, bodyY, bodyW, bodyH, rowH;
    private int scrollX, scrollY, scrollW, scrollH;
    private String detail;
    private String lastDetail = "";
    private List<String> detailLines = Collections.emptyList();
    private int detailWidth;
    private long detailSince;
    private final List<Control> rows = new ArrayList<>();
    private int focusRow = -1;

    public RadioPanel(NRLRadioManager radio, Runnable close) {
        this.radio = radio;
        this.close = close;
        ConnectionProfile p = ConnectionProfile.current();
        host = new Input("host", 253, p.host);
        port = new Input("port", 10, p.port);
        call = new Input("callsign", 32, p.callSign);
        ssid = new Input("ssid", 10, p.ssid);
        dmr = new Input("dmr", 16, p.dmrId);
        password = new Input("password", 100, p.password);
    }

    public List<Control> controls() { return controls; }

    public Control focused() {
        for (Control item : controls) if (item.id.equals(focus)) return item;
        return null;
    }

    public boolean editing() {
        Control selected = focused();
        return selected != null && selected.input != null;
    }

    public void tick() {
        if (tab == 1 && radio.isConnected() && ++ticks >= 100) {
            ticks = 0;
            radio.refreshGroupList();
        }
    }

    public void draw(RadioCanvas canvas, int screenWidth, int screenHeight, int mx, int my, boolean inWorld) {
        c = canvas;
        mouseX = mx;
        mouseY = my;
        controls.clear();
        rows.clear();
        detail = "";
        scrollH = 0;
        c.box(0, 0, screenWidth, screenHeight, 0x7507121D);
        if (screenWidth < 256 || screenHeight < 178) {
            c.centered(tr("small"), 0, Math.max(0, screenHeight / 2 - 4), screenWidth, TEXT);
            c = null;
            return;
        }
        width = Math.min(screenWidth - 10, Math.min(484, Math.max(348, screenWidth * 83 / 100)));
        height = Math.min(screenHeight - 10, Math.min(288, Math.max(230, screenHeight * 83 / 100)));
        left = (screenWidth - width) / 2;
        top = (screenHeight - height) / 2;
        // 游戏右上角的教程提示高 32 像素，不能遮住 PTT 指示。窗口缩放时保持页脚锚点。
        if (inWorld && top < 32) {
            int inset = Math.min(32 - top, height - 168);
            top += inset;
            height -= inset;
        }
        boolean compact = height < 215;
        int header = compact ? 19 : 24;
        int tabs = compact ? 17 : 21;
        int footer = compact ? 17 : 20;
        int pad = compact ? 5 : 8;
        rowH = compact ? 16 : 19;
        bodyX = left + pad;
        bodyY = top + header + tabs + pad;
        bodyW = width - 2 * pad;
        bodyH = height - header - tabs - footer - 2 * pad;

        c.box(left, top, width, height, SURFACE);
        header(header, tabs);
        if (picker != 0) deviceList();
        else if (tab == 0) server();
        else if (tab == 1) channels();
        else if (tab == 2) messages();
        else settings();
        if (focusRow >= 0 && !rows.isEmpty()) {
            focus = rows.get(Math.min(focusRow, rows.size() - 1)).id;
            focusRow = -1;
        }
        footer(footer);
        c.frame(left, top, width, height, OUTLINE);
        if (focused() == null) focus = "";
        c = null;
    }

    private String tr(String key) { return c.translate(key); }

    private void header(int h, int tabH) {
        int y = top + (h - 8) / 2;
        int x = bodyX + 2;
        c.box(left, top, width, h, HEADER);
        c.box(x, y - 1, 3, 10, ACCENT);
        String logo = width < 300 ? "NRL" : "NRL RADIO";
        c.text(logo, x + 8, y, TEXT);
        x += c.measure(logo) + 17;
        c.box(x, y - 1, 1, 10, OUTLINE);
        String status = tr(connection(radio));
        int color = radio.isOnline() ? GREEN : radio.getState() == ConnectionState.DISCONNECTED ? SUBTLE : GOLD;
        c.box(x + 8, y + 2, 5, 5, color);
        c.text(status, x + 17, y, color);
        x += c.measure(status) + 25;
        String mode = tr(mode(radio));
        chip(c, mode, bodyX + bodyW, top + (h - 14) / 2, modeColor(radio));
        int end = bodyX + bodyW - c.measure(mode) - 17;
        if (radio.isConnected()) {
            String identity = radio.getIdentity();
            c.label(identity, x, y, end - x, TEXT);
            x += c.measure(identity) + 8;
            if (end - x >= 36) {
                c.box(x, y - 1, 1, 10, OUTLINE);
                c.label(channel(c, radio.getGroup()), x + 8, y, end - x - 8, TEXT);
            }
        } else {
            c.label(tr("credit"), x, y, end - x, SUBTLE);
        }

        c.box(left, top + h - 1, width, 1, LINE);
        c.box(left, top + h + tabH - 1, width, 1, LINE);
        for (int i = 0; i < TABS.length; i++) {
            final int index = i;
            int a = left + width * i / 4, b = left + width * (i + 1) / 4;
            String label = tr("tab." + TABS[i]);
            Control ctrl = control("tab." + i, label, a, top + h, b - a, tabH, () -> changeTab(index));
            if (hot(ctrl)) c.box(a, top + h, b - a, tabH - 1, BUTTON);
            if (i > 0) c.box(a, top + h + 5, 1, tabH - 10, OUTLINE);
            c.centered(label, a + 2, top + h + (tabH - 8) / 2, b - a - 4, i == tab ? TEXT : SUBTLE);
            if (i == tab) c.box(a + 2, top + h + tabH - 2, b - a - 4, 2, ACCENT);
            ring(ctrl);
        }
    }

    private void footer(int h) {
        int y = top + height - h;
        c.box(left, y, width, h, HEADER);
        c.box(left, y, width, 1, LINE);
        String end = tr(picker == 0 && !directoryOnly ? "close" : "back");
        int w = c.measure(end) + 12;
        int right = bodyX + bodyW - w;
        Control ctrl = control("close", end, right, y + 1, w, h - 2, this::escape);
        if (hot(ctrl)) c.box(right, y + 1, w, h - 2, BUTTON);
        c.centered(end, right, y + (h - 8) / 2, w, TEXT);
        ring(ctrl);
        c.box(right - 4, y + 5, 1, h - 10, OUTLINE);

        String key = radio.getStatusKey();
        if (System.currentTimeMillis() < noticeUntil) key = notice;
        else if (tab == 0 && radio.serverListFailed()) key = "error.directory";
        else if (tab == 0 && radio.isFetchingServers()) key = "server.loading";
        String text = tr(key);
        int textY = y + (h - 8) / 2;
        int room = right - bodyX - 10;
        if (!detail.equals(lastDetail) || detailWidth != room) {
            lastDetail = detail;
            detailWidth = room;
            detailSince = System.currentTimeMillis();
            detailLines = detail.isEmpty() ? Collections.emptyList() : c.wrap(detail, room);
        }
        if (!detailLines.isEmpty() && System.currentTimeMillis() >= noticeUntil) {
            int page = (int) (Math.max(0, System.currentTimeMillis() - detailSince) / 2300 % detailLines.size());
            text = detailLines.get(page);
        } else if (key.equals("status.connected") && radio.isConnected()) {
            text = tab == 3 ? stats() : tr(connection(radio)) + "   " + radio.getCurrentServerName();
            if (tab != 3 && maxScroll > 0 && !rows.isEmpty()) {
                String range = (scroll + 1) + "-" + (scroll + rows.size()) + " / " + (pageSize + maxScroll);
                int rangeWidth = c.measure(range);
                if (rangeWidth < room / 2) {
                    c.text(range, bodyX + 2 + room - rangeWidth, textY, SUBTLE);
                    room -= rangeWidth + 8;
                }
            }
            if (tab != 3) text += "   " + channel(c, radio.getGroup());
        }
        c.label(text, bodyX + 2, textY, room, key.startsWith("error.") ? RED : SUBTLE);
    }

    private String stats() {
        return tr("stats.devices") + " " + radio.getOnlineCount() + "    RX " + radio.getPacketsReceived()
                + "    TX " + radio.getPacketsSent();
    }

    private void changeTab(int index) {
        if (tab == index && picker == 0 && !directoryOnly) {
            if (index == 2) focus = "field.draft";
            return;
        }
        invalidateControls();
        tab = index;
        picker = scroll = ticks = 0;
        focusRow = -1;
        directoryOnly = false;
        // 消息页首次绘制时就启用原生文本输入，避免 SDL 在首次点击后漏掉首字符。
        focus = tab == 2 ? "field.draft" : "";
        noticeUntil = 0;
        if (tab == 1 && radio.isConnected()) radio.refreshGroupList();
    }

    private void invalidateControls() {
        controls.clear();
        rows.clear();
        scrollH = 0;
        focusRow = -1;
    }

    private void escape() {
        invalidateControls();
        if (picker != 0 || directoryOnly) {
            picker = scroll = 0;
            directoryOnly = false;
            focus = "";
        } else close.run();
    }

    private void notifyUser(String key) {
        notice = key;
        noticeUntil = System.currentTimeMillis() + 3500;
    }

    // 服务器表单。宽窗左右分栏，窄窗上下排列，低高度时单独打开目录。
    private void server() {
        boolean split = bodyW >= 370;
        int step = Math.min(split ? 35 : bodyH < 145 ? 27 : 29, (bodyH - 21) / 3);
        boolean shortForm = !split && bodyH < 3 * step + rowH + 4 + 19 + 16;
        if (directoryOnly && shortForm) {
            serverList(bodyX, bodyY, bodyW, bodyH);
            return;
        }
        directoryOnly = false;
        int formW = split ? (bodyW - 12) / 2 : bodyW;
        int narrow = Math.max(58, formW / 3);
        int half = (formW - 6) / 2;
        int y = bodyY;
        field(host, bodyX, y, formW - narrow - 6, 16, true);
        field(port, bodyX + formW - narrow, y, narrow, 16, true);
        y += step;
        field(call, bodyX, y, formW - narrow - 6, 16, true);
        field(ssid, bodyX + formW - narrow, y, narrow, 16, true);
        y += step;
        field(dmr, bodyX, y, half, 16, true);
        field(password, bodyX + half + 6, y, formW - half - 6, 16, true);
        y += step;
        boolean connected = radio.getState() != ConnectionState.DISCONNECTED;
        int count = shortForm ? 4 : 3;
        int cell = (formW + 4) / count;
        button("connect", tr(connected ? "server.reconnect" : "server.connect"), bodyX, y, cell - 4,
                rowH, true, true, () -> save(true, null));
        button("save", tr("server.save"), bodyX + cell, y, cell - 4, rowH, false, true, () -> save(false, null));
        button("disconnect", tr("server.disconnect"), bodyX + 2 * cell, y, cell - 4, rowH, false,
                connected, () -> { radio.disconnect(); noticeUntil = 0; });
        if (shortForm) {
            button("directory", tr("server.list"), bodyX + 3 * cell, y, formW - 3 * cell, rowH, false, true,
                    () -> { invalidateControls(); directoryOnly = true; scroll = 0; });
        } else if (split) {
            c.box(bodyX + formW + 5, bodyY, 1, bodyH, LINE);
            serverList(bodyX + formW + 12, bodyY, bodyW - formW - 12, bodyH);
        } else {
            int start = y + rowH + 4;
            serverList(bodyX, start, bodyW, bodyY + bodyH - start);
        }
    }

    private void serverList(int x, int y, int w, int h) {
        List<ServerInfo> list = radio.getServerList();
        int titleH = 16;
        c.label(tr("server.available") + "  " + list.size(), x, y + 4, w - 69, SUBTLE);
        button("refresh.servers", tr("refresh"), x + w - 61, y, 61, titleH, false,
                !radio.isFetchingServers(), () -> {
                    if (!radio.fetchServerList()) notifyUser("cooldown");
                    else noticeUntil = 0;
                });
        y += titleH + 3;
        int itemH = w < 245 && h >= 75 ? 30 : 16;
        int usable = list(x, y, w, h - titleH - 3, itemH, list.size());
        if (list.isEmpty()) {
            empty(tr(radio.isFetchingServers() ? "server.loading" : "server.empty"));
            return;
        }
        for (int i = scroll; i < Math.min(list.size(), scroll + pageSize); i++) {
            ServerInfo s = list.get(i);
            boolean active = radio.isCurrentServer(s.host, s.port);
            String address = s.host + ":" + s.port;
            String count = s.onlineCount + "/" + s.totalCount;
            String info = s.name + "  " + address + "   " + count;
            Control item = row("server." + address, info, x, y, usable, itemH, active, () -> save(true, s));
            int marker = mark(item, active ? tr("current") : count, active ? ACCENT : SUBTLE);
            if (itemH > 20) {
                c.label(s.name, x + 6, y + 4, usable - marker - 12, TEXT);
                c.label(address, x + 6, y + 17, usable - 12, SUBTLE);
            } else {
                c.label(s.name + "  " + address, x + 6, y + 4, usable - marker - 12, TEXT);
            }
            y += itemH;
        }
    }

    private void save(boolean connect, ServerInfo selected) {
        if (selected != null) {
            host.value = selected.host;
            port.value = selected.port;
        }
        ConnectionProfile profile = new ConnectionProfile(host.value, port.value, call.value, ssid.value,
                dmr.value, password.value);
        String error = profile.error();
        if (error != null) {
            directoryOnly = false;
            focus = "field." + error.substring(6);
            notifyUser(error);
            return;
        }
        call.value = profile.callSign;
        host.value = profile.host;
        boolean saved = NRLConfig.saveConnection(profile);
        noticeUntil = 0;
        if (connect) radio.connect(profile, selected == null ? "" : selected.name);
        if (!saved) notifyUser("error.save");
        else if (!connect) notifyUser("server.saved");
    }

    private void channels() {
        int w = bodyW - 65;
        field(search, bodyX, bodyY, w, rowH, false);
        button("refresh.channels", tr("refresh"), bodyX + w + 5, bodyY, 60, rowH, false,
                radio.isConnected(), () -> { if (!radio.refreshGroupList()) notifyUser("cooldown"); });
        String query = search.value.trim().toLowerCase(Locale.ROOT);
        List<GroupInfo> groups = radio.getGroups();
        if (!query.equals(filter) || groups != lastGroups) {
            if (!query.equals(filter)) scroll = 0;
            filter = query;
            lastGroups = groups;
            filtered = new ArrayList<>();
            for (GroupInfo g : groups) {
                if (query.isEmpty() || g.name.toLowerCase(Locale.ROOT).contains(query)
                        || Integer.toString(g.id).contains(query)) filtered.add(g);
            }
        }
        int y = bodyY + rowH + 6;
        int usable = list(bodyX, y, bodyW, bodyH - rowH - 6, rowH + 1, filtered.size());
        if (filtered.isEmpty()) {
            empty(tr(!radio.isConnected() ? "channel.offline" : groups.isEmpty() ? "channel.empty" : "channel.none"));
            return;
        }
        for (int i = scroll; i < Math.min(filtered.size(), scroll + pageSize); i++) {
            GroupInfo g = filtered.get(i);
            boolean active = radio.getGroup().id == g.id;
            boolean pending = radio.getPendingGroup() == g.id;
            Control item = row("channel." + g.id, channel(c, g), bodyX, y, usable, rowH + 1, active,
                    () -> {
                        if (!radio.isOnline()) notifyUser("status.waiting");
                        else if (radio.getPendingGroup() < 0 && radio.getGroup().id != g.id) {
                            noticeUntil = 0;
                            radio.switchGroup(g.id);
                        }
                    });
            int marker = pending ? mark(item, tr("status.switching"), GOLD) : active ? mark(item, tr("current"), ACCENT) : 0;
            String id = Integer.toString(g.id);
            if (id.length() < 3) id = "000".substring(id.length()) + id;
            int col = Math.max(35, c.measure(id) + 15);
            int baseline = y + (rowH - 8) / 2;
            c.text(id, bodyX + 9, baseline, active ? ACCENT : SUBTLE);
            c.label(g.name, bodyX + col, baseline, usable - col - marker - 7, TEXT);
            y += rowH + 1;
        }
    }

    private static final class Line {
        final TextMessage message;
        final String text;

        Line(TextMessage message, String text) {
            this.message = message;
            this.text = text;
        }
    }

    /** 只在消息快照、语言或宽度变化时重新换行。滚动回看时锚定原消息。 */
    private void messages() {
        int inputY = bodyY + bodyH - rowH;
        int firstY = bodyY + 17;
        int lineH = 12;
        int area = inputY - 4 - firstY;
        int available = bodyW - 14;
        List<TextMessage> current = radio.getMessages();
        String system = tr("messages.system");
        if (sourceMessages != current || available != wrapWidth || !system.equals(systemLabel)) {
            int anchorIndex = lines.size() - 1 - messageScroll;
            Line anchor = messageScroll > 0 && anchorIndex >= 0 ? lines.get(anchorIndex) : null;
            int offset = 0;
            if (anchor != null) {
                while (anchorIndex > offset && lines.get(anchorIndex - offset - 1).message == anchor.message) offset++;
            }
            sourceMessages = current;
            wrapWidth = available;
            systemLabel = system;
            lines.clear();
            int target = -1;
            for (TextMessage msg : current) {
                String time = CLOCK.format(Instant.ofEpochMilli(msg.timestamp));
                String prefix = msg.isSystem() ? system : msg.sender;
                List<String> wrapped = c.wrap(time + "  " + prefix + "  " + msg.content, available);
                if (anchor != null && anchor.message == msg) target = lines.size() + Math.min(offset, wrapped.size() - 1);
                for (String part : wrapped) lines.add(new Line(msg, part));
            }
            if (anchor != null) messageScroll = target < 0 ? lines.size() : lines.size() - target - 1;
        }
        pageSize = Math.max(1, area / lineH);
        maxScroll = Math.max(0, lines.size() - pageSize);
        messageScroll = Math.max(0, Math.min(maxScroll, messageScroll));
        String history = tr("messages.history") + "  " + current.size();
        c.label(history, bodyX, bodyY + 3, bodyW - 90, SUBTLE);
        if (messageScroll > 0) {
            button("latest", tr("messages.latest"), bodyX + bodyW - 79, bodyY, 79, 15,
                    false, true, () -> messageScroll = 0);
        } else if ("field.draft".equals(focus) && draft.value.isEmpty()) {
            // 提示放在输入框外，给光标和输入法候选文字留出空间。
            String hint = tr("field.draft");
            int hintWidth = c.measure(hint);
            if (c.measure(history) + 8 + hintWidth <= bodyW) {
                c.text(hint, bodyX + bodyW - hintWidth, bodyY + 3, SUBTLE);
            }
        }
        viewport(bodyX, firstY, bodyW, area, maxScroll - messageScroll);
        if (lines.isEmpty()) empty(tr("messages.empty"));
        int end = lines.size() - messageScroll;
        int start = Math.max(0, end - pageSize);
        for (int i = start; i < end; i++) {
            Line line = lines.get(i);
            int color = line.message.isSelf() ? ACCENT : line.message.isSystem() ? GREEN : TEXT;
            c.label(line.text, bodyX + 4, firstY + 2 + (i - start) * lineH, available, color);
        }
        field(draft, bodyX, inputY, bodyW - 61, rowH, false);
        button("send", tr("messages.send"), bodyX + bodyW - 56, inputY, 56, rowH, true,
                !draft.value.trim().isEmpty() && radio.isOnline() && radio.getPendingGroup() < 0, this::send);
    }

    private void send() {
        if (draft.value.trim().isEmpty()) return;
        if (radio.sendTextMessage(draft.value)) {
            draft.value = "";
            focus = "field.draft";
            messageScroll = 0;
            noticeUntil = 0;
        } else notifyUser("error.send");
    }

    private void settings() {
        int gap = bodyW >= 340 ? 14 : 8;
        int leftW = (bodyW - gap) / 2;
        int rightX = bodyX + leftW + gap;
        int rightW = bodyW - leftW - gap;
        int step = Math.min(27, (bodyH - 13) / 5);
        int h = Math.min(rowH, step - 2);
        c.label(tr("settings.audio"), bodyX, bodyY + 1, leftW, ACCENT);
        c.label(tr("settings.options"), rightX, bodyY + 1, rightW, ACCENT);
        int y = bodyY + 13;
        deviceButton(1, "input", NRLConfig.AUDIO_INPUT_DEVICE.get(), bodyX, y, leftW, h);
        deviceButton(2, "output", NRLConfig.AUDIO_OUTPUT_DEVICE.get(), bodyX, y + step, leftW, h);
        level("gain", NRLConfig.AUDIO_INPUT_GAIN, bodyX, y + step * 2, leftW, h);
        level("volume", NRLConfig.AUDIO_OUTPUT_VOLUME, bodyX, y + step * 3, leftW, h);
        button("mute", tr(radio.isMuted() ? "settings.unmute" : "settings.mute"), bodyX, y + step * 4,
                leftW, h, false, radio.isConnected(), radio::toggleMute);

        toggle("hud", NRLConfig.HUD_ENABLED, rightX, y, rightW, h);
        int corner = Math.floorMod(NRLConfig.HUD_CORNER.get(), 4);
        button("corner", tr("settings.corner") + "  " + tr("corner." + corner), rightX, y + step,
                rightW, h, false, true, () -> NRLConfig.HUD_CORNER.set((corner + 1) % 4));
        toggle("connect", NRLConfig.AUDIO_AUTO_CONNECT, rightX, y + step * 2, rightW, h);
        toggle("suffix", NRLConfig.DEVICE_SSID_AUTO_SUFFIX, rightX, y + step * 3, rightW, h);
        toggle("muted", NRLConfig.AUDIO_MUTED_ON_START, rightX, y + step * 4, rightW, h);
        int stats = y + step * 4 + h + 4;
        if (stats + 11 <= bodyY + bodyH) {
            c.label(radio.isConnected() ? radio.getCurrentServerName() + "   " + channel(c, radio.getGroup()) : stats(),
                    bodyX, stats, bodyW, SUBTLE);
        }
    }

    private void deviceButton(int type, String key, String value, int x, int y, int w, int h) {
        String label = tr("settings." + key) + "  " + (value.isEmpty() ? tr("device.default") : value);
        button("device." + key, label, x, y, w, h, false, true, () -> {
            invalidateControls();
            picker = type;
            focus = "";
            scroll = 0;
            devices = CompletableFuture.supplyAsync(() -> {
                List<String> entries = new ArrayList<>();
                entries.add("");
                entries.addAll(type == 1 ? AudioCapture.listInputDevices() : AudioPlayer.listOutputDevices());
                return entries;
            });
        });
    }

    private void deviceList() {
        boolean input = picker == 1;
        c.label(tr(input ? "settings.input" : "settings.output"), bodyX, bodyY + 3, bodyW, ACCENT);
        if (devices.isCompletedExceptionally() || !devices.isDone()) {
            c.label(tr(devices.isDone() ? "error.devices" : "device.loading"), bodyX, bodyY + 23, bodyW, TEXT);
            return;
        }
        List<String> values = devices.join();
        int y = bodyY + 18;
        int usable = list(bodyX, y, bodyW, bodyH - 18, rowH, values.size());
        NRLConfig.ConfigValue<String> selected = input ? NRLConfig.AUDIO_INPUT_DEVICE : NRLConfig.AUDIO_OUTPUT_DEVICE;
        for (int i = scroll; i < Math.min(scroll + pageSize, values.size()); i++) {
            String name = values.get(i);
            String title = name.isEmpty() ? tr("device.default") : name;
            boolean current = name.equals(selected.get());
            Control item = row("device." + i, title, bodyX, y, usable, rowH, current, () -> {
                if (!selected.get().equals(name)) {
                    selected.set(name);
                    if (input) radio.stopPTT();
                    else radio.reloadOutput();
                }
                escape();
            });
            int marker = current ? mark(item, tr("current"), ACCENT) : 0;
            int room = usable - marker - 12;
            c.label(c.fitDevice(title, room), bodyX + 6, y + (rowH - 8) / 2, room, TEXT);
            y += rowH;
        }
    }

    private void toggle(String key, NRLConfig.ConfigValue<Boolean> setting, int x, int y, int w, int h) {
        String name = tr("settings." + key);
        String value = tr(setting.get() ? "on" : "off");
        Control ctrl = control("toggle." + key, name + "  " + value, x, y, w, h, () -> setting.set(!setting.get()));
        c.box(x, y, w, h, hot(ctrl) ? HOVER : FIELD);
        int textY = y + (h - 8) / 2;
        int valueW = c.measure(value);
        c.label(name, x + 5, textY, w - valueW - 14, TEXT);
        c.text(value, x + w - 5 - valueW, textY, setting.get() ? ACCENT : SUBTLE);
        ring(ctrl);
    }

    private void level(String key, NRLConfig.ConfigValue<Double> setting, int x, int y, int w, int h) {
        int n = (int) Math.round(setting.get() * 10);
        int b = Math.min(22, h + 2);
        button(key + ".minus", "-", x, y, b, h, false, n > 1, () -> setting.set((n - 1) / 10.0));
        button(key + ".plus", "+", x + w - b, y, b, h, false, n < 50, () -> setting.set((n + 1) / 10.0));
        int start = x + b + 4, bar = w - 2 * (b + 4);
        String number = n / 10 + "." + n % 10 + "x";
        int right = start + bar - c.measure(number);
        c.label(tr("settings." + key), start, y + 1, right - start - 2, TEXT);
        c.text(number, right, y + 1, ACCENT);
        c.box(start, y + h - 3, bar, 2, LINE);
        c.box(start, y + h - 3, Math.max(1, bar * n / 50), 2, ACCENT);
    }

    private void field(Input input, int x, int y, int w, int h, boolean withLabel) {
        String label = tr("field." + input.name);
        if (withLabel) {
            c.label(label, x, y, w, SUBTLE);
            y += 10;
        }
        Control ctrl = new Control("field." + input.name, label, x, y, w, h, input, null);
        controls.add(ctrl);
        c.box(x, y, w, h, FIELD);
        c.frame(x, y, w, h, ctrl.id.equals(focus) ? ACCENT : hot(ctrl) ? TEXT : OUTLINE);
        if (input.value.isEmpty() && !withLabel && !ctrl.id.equals(focus)) {
            c.label(label, x + 5, y + (h - 8) / 2, w - 10, SUBTLE);
        }
    }

    private Control control(String id, String label, int x, int y, int w, int h, Runnable action) {
        Control ctrl = new Control(id, label, x, y, w, h, null, action);
        controls.add(ctrl);
        return ctrl;
    }

    private boolean hot(Control ctrl) {
        return ctrl.contains(mouseX, mouseY) || ctrl.id.equals(focus);
    }

    private void ring(Control ctrl) {
        if (ctrl.id.equals(focus)) c.frame(ctrl.x, ctrl.y, ctrl.width, ctrl.height, TEXT);
    }

    private void button(String id, String label, int x, int y, int w, int h, boolean primary, boolean enabled, Runnable action) {
        Control ctrl = enabled ? control(id, label, x, y, w, h, action) : null;
        boolean hover = enabled && hot(ctrl);
        c.box(x, y, w, h, !enabled ? FIELD : primary ? (hover ? GREEN : ACCENT) : hover ? HOVER : BUTTON);
        String visible = id.startsWith("device.") ? c.fitDevice(label, w - 6) : label;
        c.centered(visible, x + 2, y + (h - 8) / 2, w - 4, !enabled ? DISABLED : primary ? INK : TEXT);
        if (hover && c.measure(label) > w - 4) detail = label;
        if (enabled) ring(ctrl);
    }

    private Control row(String id, String label, int x, int y, int w, int h, boolean selected, Runnable action) {
        Control item = control(id, label, x, y, w, h, action);
        rows.add(item);
        c.box(x, y, w, h, selected ? SELECTED : hot(item) ? BUTTON : HEADER);
        c.box(x, y + h - 1, w, 1, LINE);
        if (selected) c.box(x, y, 3, h - 1, ACCENT);
        if (hot(item)) detail = label;
        ring(item);
        return item;
    }

    private int mark(Control row, String label, int color) {
        int w = c.measure(label) + 10;
        int left = row.x + row.width - w;
        c.box(left, row.y + 4, 1, row.height - 8, color);
        c.text(label, left + 5, row.y + (row.height - 8) / 2, color);
        return w;
    }

    private int list(int x, int y, int w, int h, int step, int size) {
        pageSize = Math.max(1, h / step);
        maxScroll = Math.max(0, size - pageSize);
        scroll = Math.min(maxScroll, Math.max(0, scroll));
        viewport(x, y, w, h, scroll);
        return maxScroll > 0 ? w - 6 : w;
    }

    private void viewport(int x, int y, int w, int h, int offset) {
        scrollX = x;
        scrollY = y;
        scrollW = w;
        scrollH = h;
        if (maxScroll <= 0) return;
        int thumb = Math.max(6, h * pageSize / (pageSize + maxScroll));
        c.box(x + w - 3, y, 3, h, LINE);
        c.box(x + w - 3, y + (h - thumb) * offset / maxScroll, 3, thumb, ACCENT);
    }

    private void empty(String label) {
        c.centered(label, scrollX, scrollY + (scrollH - 8) / 2, scrollW, SUBTLE);
    }

    public boolean click(double x, double y) {
        if (maxScroll > 0 && scrollH > 0 && x >= scrollX + scrollW - 5 && x < scrollX + scrollW
                && y >= scrollY && y < scrollY + scrollH) {
            int thumb = Math.max(6, scrollH * pageSize / (pageSize + maxScroll));
            int pos = (int) Math.round((y - scrollY - thumb / 2.0) * maxScroll / Math.max(1, scrollH - thumb));
            pos = Math.min(maxScroll, Math.max(0, pos));
            if (tab == 2) messageScroll = maxScroll - pos;
            else scroll = pos;
            return true;
        }
        for (Control item : controls) {
            if (!item.contains(x, y)) continue;
            focus = item.id;
            if (item.action != null) item.action.run();
            return true;
        }
        focus = "";
        return false;
    }

    /** 正滚轮向上。列表与消息历史共享可视范围，消息偏移相对底部。 */
    public boolean wheel(double x, double y, double delta) {
        if (delta == 0 || x < scrollX || x >= scrollX + scrollW || y < scrollY || y >= scrollY + scrollH) return false;
        moveScroll(delta > 0 ? -Math.min(3, pageSize) : Math.min(3, pageSize));
        return true;
    }

    private void moveScroll(int delta) {
        if (tab == 2) messageScroll = Math.max(0, Math.min(maxScroll, messageScroll - delta));
        else scroll = Math.max(0, Math.min(maxScroll, scroll + delta));
    }

    public boolean key(Key key, boolean shift) {
        if (key == Key.ESCAPE) {
            escape();
            return true;
        }
        if (controls.isEmpty()) return false;
        if (key == Key.NEXT || key == Key.PREVIOUS) {
            if (scrollH > 0) moveScroll(key == Key.NEXT ? pageSize : -pageSize);
            return true;
        }
        Control ctrl = focused();
        if (key == Key.TAB || key == Key.DOWN || key == Key.UP) {
            int step = key == Key.UP || (key == Key.TAB && shift) ? -1 : 1;
            int index = ctrl == null ? (step > 0 ? -1 : 0) : controls.indexOf(ctrl);
            if (key != Key.TAB && !rows.isEmpty()) {
                int row = rows.indexOf(ctrl);
                if (row < 0) {
                    focus = rows.get(step > 0 ? 0 : rows.size() - 1).id;
                } else if (row + step < 0 || row + step >= rows.size()) {
                    moveScroll(step);
                    focusRow = row;
                } else {
                    focus = rows.get(row + step).id;
                }
            } else focus = controls.get(Math.floorMod(index + step, controls.size())).id;
            return true;
        }
        if (ctrl == null) return false;
        if (key == Key.ENTER && ctrl.input == draft) {
            send();
            return true;
        }
        if ((key == Key.ENTER || key == Key.SPACE) && ctrl.action != null) {
            ctrl.action.run();
            return true;
        }
        return false;
    }
}
