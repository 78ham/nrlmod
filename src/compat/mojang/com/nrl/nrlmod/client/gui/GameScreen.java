package com.nrl.nrlmod.client.gui;

import com.nrl.nrlmod.client.GameText;
import com.nrl.nrlmod.client.NRLClient;
import com.nrl.nrlmod.client.NRLRadioManager;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/** 原生编辑框保留光标、选择、剪贴板和输入法行为。缩放后按新布局重建。 */
abstract class GameScreen extends Screen {
    protected final RadioPanel panel = new RadioPanel(NRLRadioManager.getInstance(), this::onClose);
    private final Map<RadioPanel.Input, EditBox> editors = new HashMap<>();
    private final Map<RadioPanel.Input, RadioPanel.Control> bounds = new HashMap<>();
    protected EditBox editing;

    GameScreen() { super(GameText.of("NRL Radio")); }

    protected void draw(RadioCanvas canvas, int mx, int my, Consumer<EditBox> render) {
        panel.draw(canvas, width, height, mx, my, minecraft.player != null);
        for (RadioPanel.Control item : panel.controls()) {
            RadioPanel.Input input = item.input;
            if (input == null) continue;
            RadioPanel.Control old = bounds.get(input);
            if (old == null || old.x != item.x || old.y != item.y || old.width != item.width || old.height != item.height) {
                EditBox box = NativeEdit.create(font, item);
                box.setMaxLength(input.maxLength);
                box.setBordered(false);
                box.setTextColor(RadioStyle.TEXT);
                box.setValue(input.value);
                box.setResponder(value -> input.value = value);
                editors.put(input, box);
                bounds.put(input, item);
            }
            EditBox box = editors.get(input);
            if (!box.getValue().equals(input.value)) box.setValue(input.value);
        }
        syncFocus();
        for (RadioPanel.Control item : panel.controls()) {
            if (item.input != null) render.accept(editors.get(item.input));
        }
    }

    public boolean editing() { return panel.editing(); }

    protected void syncFocus() {
        RadioPanel.Control focused = panel.focused();
        EditBox next = focused == null ? null : editors.get(focused.input);
        // 同一帧内可能连续收到发送和下一条的首字符。先同步已清空的草稿。
        if (next != null && !next.getValue().equals(focused.input.value)) next.setValue(focused.input.value);
        if (editing == next) return;
        if (editing != null) EditFocus.focus(editing, false);
        editing = next;
        setFocused(next);
        if (next != null) EditFocus.focus(next, true);
    }

    @Override
    public void tick() {
        panel.tick();
        if (editing != null) EditFocus.tick(editing);
    }

    @Override
    public void removed() {
        NRLClient.panelPTT(false);
        if (editing != null) EditFocus.focus(editing, false);
        super.removed();
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
