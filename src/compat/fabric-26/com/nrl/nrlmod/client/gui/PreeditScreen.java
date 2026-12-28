package com.nrl.nrlmod.client.gui;

import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.PreeditEvent;

/** 输入法尚未上屏时，让候选选择优先，避免回车提前发出草稿。 */
abstract class PreeditScreen extends InputScreen {
    private boolean composing;

    @Override
    public boolean preeditUpdated(PreeditEvent event) {
        composing = editing != null && event != null && !event.fullText().isEmpty();
        return editing != null && editing.preeditUpdated(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (composing && editing != null) return true;
        return super.keyPressed(event);
    }

    @Override
    protected void syncFocus() {
        var previous = editing;
        super.syncFocus();
        if (previous != null && previous != editing) {
            previous.preeditUpdated(null);
            composing = false;
        }
    }
}
