package com.nrl.nrlmod.client.gui;

import java.util.ArrayList;
import java.util.List;

/** 游戏各版本共享的绘图接口。坐标为缩放后的 GUI 像素，颜色为 ARGB。 */
public interface RadioCanvas {
    int measure(String text);
    void text(String text, int x, int y, int color);
    void fill(int left, int top, int right, int bottom, int color);
    String translate(String key);

    default void box(int x, int y, int w, int h, int color) {
        if (w > 0 && h > 0) fill(x, y, x + w, y + h, color);
    }

    default void frame(int x, int y, int w, int h, int color) {
        box(x, y, w, 1, color);
        box(x, y + h - 1, w, 1, color);
        box(x, y, 1, h, color);
        box(x + w - 1, y, 1, h, color);
    }

    default void label(String value, int x, int y, int width, int color) {
        String visible = fit(value, width);
        if (!visible.isEmpty()) text(visible, x, y, color);
    }

    default void centered(String value, int x, int y, int width, int color) {
        String visible = fit(value, width);
        if (!visible.isEmpty()) text(visible, x + (width - measure(visible)) / 2, y, color);
    }

    /** 对长文本按实际字宽二分查找，保留完整 Unicode 码点。 */
    default String fit(String text, int width) {
        if (width <= 0) return "";
        if (measure(text) <= width) return text;
        int room = width - measure("...");
        if (room < 0) return "";
        return text.substring(0, prefix(text, room)) + "...";
    }

    /** 同型号的音频设备往往仅在末尾编号不同。 */
    default String fitDevice(String text, int width) {
        if (measure(text) <= width) return text;
        int tail = text.length();
        for (int i = 0; i < 9 && tail > 0; i++) {
            int previous = text.offsetByCodePoints(tail, -1);
            if (measure(text.substring(previous)) > width / 3) break;
            tail = previous;
        }
        String suffix = text.substring(tail);
        return fit(text, width - measure(suffix)) + suffix;
    }

    default int prefix(String text, int width) {
        int low = 0, high = text.codePointCount(0, text.length());
        while (low < high) {
            int mid = (low + high + 1) >>> 1;
            if (measure(text.substring(0, text.offsetByCodePoints(0, mid))) <= width) low = mid;
            else high = mid - 1;
        }
        return text.offsetByCodePoints(0, low);
    }

    default List<String> wrap(String text, int width) {
        List<String> lines = new ArrayList<>();
        for (String paragraph : text.split("\\r?\\n", -1)) {
            int start = 0;
            while (start < paragraph.length()) {
                int count = paragraph.codePointCount(start, paragraph.length());
                int end = paragraph.offsetByCodePoints(start, Math.min(count, Math.max(1, width)));
                String part = paragraph.substring(start, end);
                int length = prefix(part, width);
                if (length == 0) length = Character.charCount(paragraph.codePointAt(start));
                lines.add(paragraph.substring(start, start + length));
                start += length;
            }
            if (paragraph.isEmpty()) lines.add("");
        }
        return lines;
    }
}
