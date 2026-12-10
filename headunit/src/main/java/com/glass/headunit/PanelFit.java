package com.glass.headunit;

/**
 * Sizes for a short panel. A wide car screen (for example 1920 x 720) leaves the panel well under 600 dp tall once the
 * bottom bar is there, so the player card uses smaller buttons, a smaller cover and the app chip in the song row, so the
 * buttons are never cut off. Pure.
 */
final class PanelFit {

    private PanelFit() { }

    /** True when the panel (above the bottom bar) is shorter than 600 dp. False until the height is known. */
    static boolean isShort(int panelHeightDp) { return panelHeightDp > 0 && panelHeightDp < 600; }

    /** The play button's size. */
    static int playDp(boolean shortPanel) { return shortPanel ? 48 : 60; }

    /** The other buttons' size (previous, next, shuffle, repeat). */
    static int buttonDp(boolean shortPanel) { return shortPanel ? 36 : 40; }

    /** What the player card needs without any lyrics: padding, song row, progress and buttons (and the chip's own row when not short). */
    static int cardMinDp(boolean shortPanel) {
        return shortPanel ? 16 + 40 + 24 + playDp(true) + 8 : 24 + 31 + 48 + 28 + playDp(false) + 14;
    }
}
