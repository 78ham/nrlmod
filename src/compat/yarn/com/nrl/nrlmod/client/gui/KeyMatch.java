package com.nrl.nrlmod.client.gui;

import com.nrl.nrlmod.client.Bindings;

final class KeyMatch {
    static boolean test(int key, int scanCode) { return Bindings.PTT.matchesKey(key, scanCode); }
}
