package com.nrl.nrlmod.client.gui;

import com.nrl.nrlmod.client.NRLClient;
import com.nrl.nrlmod.client.NRLRadioManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.resource.language.I18n;

import java.util.HashMap;
import java.util.Map;

/** 最早的 1.14 系列使用 Yarn 和 TextFieldWidget。 */
abstract class GameScreen extends EarlyScreen {
    protected final RadioPanel panel = new RadioPanel(NRLRadioManager.getInstance(), this::onClose);
    private final Map<RadioPanel.Input, TextFieldWidget> fields = new HashMap<>();
    protected TextFieldWidget editing;

    private static final RadioCanvas CANVAS = new RadioCanvas() {
        public int measure(String text) { return MinecraftClient.getInstance().textRenderer.getStringWidth(text); }
        public void text(String value, int x, int y, int color) {
            MinecraftClient.getInstance().textRenderer.draw(value, x, y, color);
        }
        public void fill(int x, int y, int r, int b, int color) { DrawableHelper.fill(x, y, r, b, color); }
        public String translate(String key) { return I18n.translate("nrlmod." + key); }
    };

    public static void hud() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden || mc.currentScreen != null) return;
        NRLHUDOverlay.render(CANVAS, mc.window.getScaledWidth(), mc.window.getScaledHeight(), NRLRadioManager.getInstance());
    }

    @Override
    protected void init() {
        fields.clear();
        editing = null;
    }

    @Override
    public void render(int mx, int my, float delta) {
        panel.draw(CANVAS, width, height, mx, my, MinecraftClient.getInstance().player != null);
        for (RadioPanel.Control item : panel.controls()) {
            RadioPanel.Input input = item.input;
            if (input == null) continue;
            TextFieldWidget box = fields.computeIfAbsent(input, entry -> {
                TextFieldWidget field = new TextFieldWidget(font, item.x + 4, item.y + (item.height - 8) / 2,
                        item.width - 8, 10, item.label);
                field.setHasBorder(false);
                field.setMaxLength(entry.maxLength);
                if (entry.secret()) field.setRenderTextProvider((text, offset) -> entry.mask(text));
                field.setChangedListener(value -> entry.value = value);
                return field;
            });
            if (!box.getText().equals(input.value)) box.setText(input.value);
            box.render(mx, my, delta);
        }
        syncFocus();
    }

    public boolean editing() { return panel.editing(); }

    protected void syncFocus() {
        RadioPanel.Control focused = panel.focused();
        TextFieldWidget next = focused == null ? null : fields.get(focused.input);
        // 同一帧内可能连续收到发送和下一条的首字符。先同步已清空的草稿。
        if (next != null && !next.getText().equals(focused.input.value)) next.setText(focused.input.value);
        if (editing == next) return;
        // method_1876 是早期 Yarn 中的 setFocus(boolean)。
        if (editing != null) editing.method_1876(false);
        editing = next;
        setFocused(next);
        if (next != null) next.method_1876(true);
    }

    @Override public void tick() {
        panel.tick();
        if (editing != null) editing.tick();
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void removed() {
        NRLClient.panelPTT(false);
        super.removed();
    }
}
