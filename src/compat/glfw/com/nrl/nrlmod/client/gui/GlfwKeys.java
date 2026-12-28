package com.nrl.nrlmod.client.gui;

import org.lwjgl.glfw.GLFW;

final class GlfwKeys {
    static RadioPanel.Key translate(int key) {
        switch (key) {
            case GLFW.GLFW_KEY_ESCAPE: return RadioPanel.Key.ESCAPE;
            case GLFW.GLFW_KEY_TAB: return RadioPanel.Key.TAB;
            case GLFW.GLFW_KEY_UP: return RadioPanel.Key.UP;
            case GLFW.GLFW_KEY_DOWN: return RadioPanel.Key.DOWN;
            case GLFW.GLFW_KEY_ENTER:
            case GLFW.GLFW_KEY_KP_ENTER: return RadioPanel.Key.ENTER;
            case GLFW.GLFW_KEY_SPACE: return RadioPanel.Key.SPACE;
            case GLFW.GLFW_KEY_PAGE_UP: return RadioPanel.Key.PREVIOUS;
            case GLFW.GLFW_KEY_PAGE_DOWN: return RadioPanel.Key.NEXT;
            default: return RadioPanel.Key.OTHER;
        }
    }
}
