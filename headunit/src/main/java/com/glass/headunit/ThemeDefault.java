package com.glass.headunit;

/** Moving everyone to the Auto theme once. Pure. */
final class ThemeDefault {

    private ThemeDefault() { }

    /** The Auto theme: light from sunrise to Maghrib, dark after, by the prayer times. */
    static final int AUTO = 3;

    /** True the first time this version runs: everyone, new or old, moves to Auto, and can then choose again. */
    static boolean needsMove(boolean alreadyMoved) { return !alreadyMoved; }
}
