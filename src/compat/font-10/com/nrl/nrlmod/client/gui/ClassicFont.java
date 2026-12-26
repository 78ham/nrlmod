package com.nrl.nrlmod.client.gui;

import net.minecraft.client.render.TextRenderer;
import org.lwjgl.opengl.GL11;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** 1.0 没有 Unicode 字库。优先用系统字体绘制缺失的字符，字库缺失时回退到码点。 */
public final class ClassicFont {
    private static final Font FALLBACK = findFont();
    private static final Map<Integer, int[]> GLYPHS = new LinkedHashMap<Integer, int[]>(256, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<Integer, int[]> entry) { return size() > 1024; }
    };

    private static Font findFont() {
        Font font = new Font(Font.DIALOG, Font.PLAIN, 16);
        if (font.canDisplay('中')) return font;
        for (String family : GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()) {
            Font candidate = new Font(family, Font.PLAIN, 16);
            if (candidate.canDisplay('中')) return candidate;
        }
        return font;
    }

    public static boolean supportsChinese() { return FALLBACK.canDisplay('中'); }

    static int width(TextRenderer font, String text) { return layout(font, text, 0, 0, 0, false); }

    static void draw(TextRenderer font, String text, int x, int y, int color) {
        layout(font, text, x, y, color, true);
    }

    private static int layout(TextRenderer font, String text, int x, int y, int color, boolean paint) {
        int left = x;
        int i = 0;
        while (i < text.length()) {
            int start = i;
            while (i < text.length() && text.charAt(i) < 128) i++;
            if (i > start) {
                String run = text.substring(start, i);
                if (paint) font.draw(run, x, y, color);
                x += font.getWidth(run);
            } else {
                int cp = text.codePointAt(i);
                i += Character.charCount(cp);
                if (FALLBACK.canDisplay(cp)) {
                    if (paint) glyph(cp, x, y, color);
                    x += 9;
                } else {
                    String label = "U+" + Integer.toHexString(cp).toUpperCase(Locale.ROOT);
                    if (paint) font.draw(label, x, y, color);
                    x += font.getWidth(label);
                }
            }
        }
        return x - left;
    }

    private static int[] rasterize(int cp) {
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_BYTE_BINARY);
        Graphics2D g = image.createGraphics();
        try {
            g.setFont(FALLBACK);
            g.setColor(Color.WHITE);
            int baseline = (16 + g.getFontMetrics().getAscent() - g.getFontMetrics().getDescent()) / 2;
            g.drawString(new String(Character.toChars(cp)), 0, baseline);
        } finally {
            g.dispose();
        }
        return image.getRaster().getPixels(0, 0, 16, 16, (int[]) null);
    }

    private static void glyph(int code, int x, int y, int color) {
        int[] bits = GLYPHS.computeIfAbsent(code, ClassicFont::rasterize);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glColor4ub((byte) (color >> 16), (byte) (color >> 8), (byte) color, (byte) (color >>> 24));
        GL11.glBegin(GL11.GL_QUADS);
        for (int row = 0; row < 16; row++) {
            float top = y + row / 2f;
            for (int col = 0; col < 16; col++) {
                if (bits[16 * row + col] == 0) continue;
                float left = x + col / 2f;
                GL11.glVertex2f(left, top + 0.5f);
                GL11.glVertex2f(left + 0.5f, top + 0.5f);
                GL11.glVertex2f(left + 0.5f, top);
                GL11.glVertex2f(left, top);
            }
        }
        GL11.glEnd();
        GL11.glPopAttrib();
    }
}
