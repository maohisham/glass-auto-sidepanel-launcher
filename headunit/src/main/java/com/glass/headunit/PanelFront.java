package com.glass.headunit;

import java.util.concurrent.CopyOnWriteArrayList;

/** Whether the panel is the app in front right now (between its onStart and onStop), and who wants to know when that changes. */
final class PanelFront {

    private PanelFront() { }

    private static volatile boolean visible;
    private static final CopyOnWriteArrayList<Runnable> listeners = new CopyOnWriteArrayList<>();

    static boolean visible() { return visible; }

    static void set(boolean v) {
        if (v == visible) return;
        visible = v;
        for (Runnable r : listeners) r.run();
    }

    static void addListener(Runnable r) { listeners.add(r); }

    static void removeListener(Runnable r) { listeners.remove(r); }
}
