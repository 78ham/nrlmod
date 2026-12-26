package com.nrl.nrlmod.client.gui;

import com.nrl.nrlmod.client.gui.RadioPanel.Control;
import com.nrl.nrlmod.client.gui.RadioPanel.Input;

/** 旧版编辑器共用的单行输入与水平滚动。位置使用 UTF-16 下标，逐码点移动。 */
final class ClassicEditor {
    private Input current;
    private int cursor, anchor, start;

    void focus(Control item) {
        Input next = item == null ? null : item.input;
        if (current != next) {
            current = next;
            cursor = anchor = next == null ? 0 : next.value.length();
            start = 0;
        } else if (next != null) {
            cursor = Math.min(cursor, next.value.length());
            anchor = Math.min(anchor, next.value.length());
        }
    }

    private String visible(Input input) {
        return input.secret() ? input.mask(input.value) : input.value;
    }

    void click(Control item, RadioCanvas canvas, int x) {
        focus(item);
        if (current == null) return;
        String text = visible(current);
        int offset = Math.min(start, text.length());
        cursor = anchor = offset + canvas.prefix(text.substring(offset), Math.max(0, x - item.x - 3));
    }

    void draw(RadioCanvas canvas, Control item) {
        String text = visible(item.input);
        boolean focused = current == item.input;
        int x = item.x + 4;
        int y = item.y + (item.height - 8) / 2;
        int space = item.width - 10;
        if (focused) {
            start = Math.min(start, cursor);
            while (start < cursor && canvas.measure(text.substring(start, cursor)) > space) {
                start = text.offsetByCodePoints(start, 1);
            }
            while (start > 0) {
                int previous = text.offsetByCodePoints(start, -1);
                if (canvas.measure(text.substring(previous, cursor)) > space) break;
                start = previous;
            }
        }
        int from = focused ? start : 0;
        int to = from + canvas.prefix(text.substring(from), space);
        if (focused && anchor != cursor) {
            int first = Math.max(from, Math.min(anchor, cursor));
            int last = Math.min(to, Math.max(anchor, cursor));
            if (last > first) canvas.box(x + canvas.measure(text.substring(from, first)), y - 1,
                    canvas.measure(text.substring(first, last)), 10, RadioStyle.HOVER);
        }
        if (to > from) canvas.text(text.substring(from, to), x, y, RadioStyle.TEXT);
        if (focused && System.currentTimeMillis() / 500 % 2 == 0) {
            canvas.box(x + canvas.measure(text.substring(start, cursor)), y - 1, 1, 10, RadioStyle.ACCENT);
        }
    }

    void selectAll() {
        if (current == null) return;
        anchor = 0;
        cursor = current.value.length();
    }

    String selection() {
        if (current == null || current.secret()) return "";
        return current.value.substring(Math.min(anchor, cursor), Math.max(anchor, cursor));
    }

    void insert(String text) {
        if (current == null || text == null) return;
        String clean = text.replaceAll("[\\p{Cntrl}§]", "");
        int a = Math.min(anchor, cursor), b = Math.max(anchor, cursor);
        int room = Math.max(0, current.maxLength - current.value.length() + b - a);
        int cut = Math.min(clean.length(), room);
        if (cut > 0 && Character.isHighSurrogate(clean.charAt(cut - 1))) cut--;
        current.value = current.value.substring(0, a) + clean.substring(0, cut) + current.value.substring(b);
        cursor = anchor = a + cut;
        start = 0;
    }

    void move(int by, boolean shift) {
        if (current == null) return;
        if (by < -1) cursor = 0;
        else if (by > 1) cursor = current.value.length();
        else if ((by < 0 && cursor > 0) || (by > 0 && cursor < current.value.length())) {
            cursor = current.value.offsetByCodePoints(cursor, by);
        }
        if (!shift) anchor = cursor;
    }

    void delete(int by) {
        if (current == null) return;
        if (anchor == cursor) move(by, true);
        insert("");
    }
}
