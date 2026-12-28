package com.nrl.nrlmod.client.gui;

import com.nrl.nrlmod.client.NRLRadioManager;
import com.nrl.nrlmod.client.gui.RadioPanel.Control;
import com.nrl.nrlmod.client.gui.RadioPanel.Key;
import com.nrl.nrlmod.client.gui.CheckingCanvas.Rect;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

/** 使用两种文字宽度模型检查布局契约，不需要显示器、游戏实例或音频设备。 */
class PanelTest {
    private final AtomicBoolean closed = new AtomicBoolean();
    private final RadioPanel panel = new RadioPanel(NRLRadioManager.getInstance(), () -> closed.set(true));

    private void draw(CheckingCanvas c, int width, int height) {
        c.resize(width, height);
        panel.draw(c, width, height, -1, -1, true);
        List<Rect> hits = new ArrayList<>();
        for (Control ctrl : panel.controls()) {
            Rect r = new Rect(ctrl.x, ctrl.y, ctrl.width, ctrl.height, ctrl.id);
            c.validate(r);
            for (Rect prev : hits) assertFalse(r.intersects(prev), () -> width + "x" + height + ": " + r + " and " + prev);
            hits.add(r);
        }
    }

    private Control control(String id) {
        return panel.controls().stream().filter(ctrl -> ctrl.id.equals(id)).findFirst().orElseThrow(() -> new AssertionError(id));
    }

    private void click(String id) {
        Control ctrl = control(id);
        assertTrue(panel.click(ctrl.x + 1, ctrl.y + 1));
    }

    @Test
    void allTabsStayVisibleAndControlsNeverOverlap() {
        CheckingCanvas cn = new CheckingCanvas("zh_cn");
        CheckingCanvas en = new CheckingCanvas("en_us");
        assertEquals(cn.lang.keySet(), en.lang.keySet());
        for (CheckingCanvas c : List.of(cn, en)) {
            for (int w : new int[]{256, 260, 288, 320, 354, 400, 460, 465, 466, 480, 582, 854, 1920}) {
                for (int h : new int[]{178, 190, 200, 224, 225, 235, 236, 240, 270, 304, 480, 1080}) {
                    draw(c, w, h);
                    for (int i = 0; i < 4; i++) {
                        click("tab." + i);
                        draw(c, w, h);
                        assertNotNull(control("close"));
                        if (i == 0) {
                            assertEquals(6, panel.controls().stream().filter(ctrl -> ctrl.input != null).count());
                            assertTrue(panel.controls().stream().anyMatch(ctrl ->
                                    ctrl.id.equals("refresh.servers") || ctrl.id.equals("directory")));
                        }
                    }
                }
            }
        }
        assertEquals(NRLRadioManager.ConnectionState.DISCONNECTED, NRLRadioManager.getInstance().getState());
    }

    @Test
    void draftAndFilterSurviveTabsResizesAndFailedSends() {
        CheckingCanvas c = new CheckingCanvas("zh_cn");
        draw(c, 320, 240);
        control("field.host").input.value = "not-saved.test";
        control("field.password").input.value = "my-secret";
        click("tab.1");
        draw(c, 320, 240);
        control("field.search").input.value = "中文 101";
        click("tab.2");
        draw(c, 480, 270);
        assertTrue(panel.editing(), "进入消息页即可输入，无需再点击编辑框");
        assertSame(control("field.draft"), panel.focused());
        panel.focused().input.value = "草稿";
        assertTrue(panel.key(Key.ENTER, false));
        draw(c, 640, 360);
        assertEquals("草稿", control("field.draft").input.value);
        assertSame(control("field.draft"), panel.focused());
        panel.click(0, 0);
        assertFalse(panel.editing());
        click("tab.2");
        assertSame(control("field.draft"), panel.focused());
        click("tab.1");
        draw(c, 480, 270);
        assertFalse(panel.editing(), "离开消息页后可使用面板 PTT");
        assertEquals("中文 101", control("field.search").input.value);
        click("tab.2");
        draw(c, 320, 240);
        assertEquals("草稿", panel.focused().input.value);
        click("tab.0");
        draw(c, 320, 240);
        assertEquals("not-saved.test", control("field.host").input.value);
        assertEquals("*********", control("field.password").input.mask("my-secret"));
        assertFalse(c.drawn.toString().contains("my-secret"));
        click("close");
        assertTrue(closed.get());
    }

    @Test
    void directoryIsReachableInShortWindowAndEscapeReturnsOnce() {
        CheckingCanvas c = new CheckingCanvas("en_us");
        draw(c, 288, 178);
        click("directory");
        draw(c, 288, 178);
        control("refresh.servers");
        panel.key(Key.ESCAPE, false);
        draw(c, 288, 178);
        control("connect");
        assertFalse(closed.get());
        assertTrue(panel.key(Key.TAB, false));
        assertEquals("tab.0", panel.focused().id);
        panel.key(Key.TAB, true);
        assertEquals("close", panel.focused().id);
        panel.key(Key.ESCAPE, false);
        assertTrue(closed.get());
    }

    @Test
    void gameplayLeavesRoomForToastsAndDeviceNumbers() {
        CheckingCanvas canvas = new CheckingCanvas("zh_cn");
        for (int h = 205; h < 380; h++) {
            draw(canvas, 480, h);
            assertTrue(canvas.textAreas.stream().allMatch(area -> area.y() >= 32));
        }
        String dev = "Mic  Virtual test interface / Input-output pair / 14";
        assertTrue(canvas.fitDevice(dev, 103).endsWith("14"));
        assertTrue(canvas.measure(canvas.fitDevice(dev, 103)) <= 103);
        click("tab.3");
        assertTrue(panel.controls().isEmpty(), "切页后不应复用上一帧的点击区域");
    }

    @Test
    void wrapPreservesCodePointsAndEveryLineFits() {
        CheckingCanvas c = new CheckingCanvas("en_us");
        String original = "中文12345".repeat(32) + "𠀀 end";
        for (int w = 10; w <= 210; w++) {
            var lines = c.wrap(original, w);
            assertEquals(original, String.join("", lines));
            for (String line : lines) assertTrue(c.measure(line) <= w);
            assertTrue(c.measure(c.fit(original, w)) <= w);
            assertFalse(lines.stream().anyMatch(s -> Character.isHighSurrogate(s.charAt(s.length() - 1))));
        }
    }
}
