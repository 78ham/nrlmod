package com.nrl.nrlmod.client.gui;

import net.minecraft.client.gui.components.EditBox;

final class EditFocus {
    static void focus(EditBox box, boolean active) { if (box.isFocused() != active) box.setFocused(active); }
    static void tick(EditBox box) { /* 新版用时间戳绘制光标。 */ }
}
