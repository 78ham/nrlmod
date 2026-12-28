package com.nrl.nrlmod.client.gui;

import com.nrl.nrlmod.client.GameText;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;

final class NativeEdit {
    static EditBox create(Font font, RadioPanel.Control item) {
        EditBox box = new EditBox(font, item.x + 4, item.y + (item.height - 8) / 2,
                item.width - 8, 10, GameText.of(item.label));
        if (item.input.secret()) box.addFormatter((text, offset) -> GameText.of(item.input.mask(text)).getVisualOrderText());
        return box;
    }
}
