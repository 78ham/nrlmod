package com.nrl.nrlmod.client.gui;

import com.google.gson.Gson;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public final class CheckingCanvas implements RadioCanvas {
    int width, height;
    final Map<String, String> lang;
    public final List<String> drawn = new ArrayList<>();
    final List<Rect> textAreas = new ArrayList<>();
    private final List<Rect> fills = new ArrayList<>();

    @SuppressWarnings("unchecked")
    public CheckingCanvas(String language) {
        var stream = getClass().getResourceAsStream("/assets/nrlmod/lang/" + language + ".json");
        assertNotNull(stream);
        lang = new Gson().fromJson(new InputStreamReader(stream, StandardCharsets.UTF_8), Map.class);
    }

    @Override
    public int measure(String text) {
        return text.codePoints().map(cp -> cp > 127 ? 9 : "il. :".indexOf(cp) >= 0 ? 3 : 6).sum();
    }

    @Override
    public void text(String text, int x, int y, int color) {
        assertEquals(255, color >>> 24, text);
        Rect bounds = new Rect(x, y, measure(text), 9, text);
        validate(bounds);
        for (Rect prev : textAreas) assertFalse(bounds.intersects(prev), () -> "Overlap " + prev + " and " + bounds);
        drawn.add(text);
        textAreas.add(bounds);
    }

    @Override
    public void fill(int x, int y, int r, int b, int color) {
        assertNotEquals(0, color >>> 24);
        Rect area = new Rect(x, y, r - x, b - y, "fill");
        validate(area);
        fills.add(area);
    }

    public void assertClear(int x, int y, int w, int h) {
        Rect reserved = new Rect(x, y, w, h, "reserved");
        for (Rect area : fills) assertFalse(area.intersects(reserved), () -> area + " covers " + reserved);
        for (Rect area : textAreas) assertFalse(area.intersects(reserved), () -> area + " covers " + reserved);
    }

    @Override
    public String translate(String key) {
        String value = lang.get("nrlmod." + key);
        assertNotNull(value, key);
        return value;
    }

    void validate(Rect r) {
        assertTrue(r.x >= 0 && r.y >= 0 && r.w > 0 && r.h > 0 && r.x + r.w <= width && r.y + r.h <= height,
                () -> width + "x" + height + " " + r);
    }

    public void resize(int w, int h) {
        width = w;
        height = h;
        drawn.clear();
        textAreas.clear();
        fills.clear();
    }

    record Rect(int x, int y, int w, int h, String label) {
        boolean intersects(Rect r) {
            return x < r.x + r.w && r.x < x + w && y < r.y + r.h && r.y < y + h;
        }
    }
}
