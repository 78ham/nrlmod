package com.nrl.nrlmod.client.gui;

/**
 * 从 26.3 开始，SDL 只在文本输入已开启时才生成字符事件。
 * 低帧率下，点击和首个按键可能在同一轮事件分发中到达。
 * 当界面有编辑框但尚未聚焦时由面板保持输入就绪，实际字符仍只交给焦点编辑框。
 */
abstract class TextInputScreen extends PreeditScreen {
    private boolean ready;

    @Override
    protected void syncFocus() {
        super.syncFocus();
        if (editing != null) {
            // EditBox 在拿到焦点时会接管 TextInputManager。
            ready = false;
            return;
        }
        boolean needed = false;
        for (RadioPanel.Control item : panel.controls()) {
            if (item.input != null) {
                needed = true;
                break;
            }
        }
        if (needed == ready) return;
        if (needed) minecraft.textInputManager().startTextInput(this);
        else minecraft.textInputManager().stopTextInput(this);
        ready = needed;
    }

    @Override
    public void removed() {
        // 只释放本面板持有的输入，不影响接管焦点的新界面。
        minecraft.textInputManager().stopTextInput(this);
        ready = false;
        super.removed();
    }
}
