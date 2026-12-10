package com.glass.headunit;

/** The panel's colours in the Android Auto style: soft dark and light surfaces. Pure, so it can be tested. */
final class Palette {

    private Palette() { }

    /** The panel's background. */
    static int bg(boolean dark) { return dark ? 0xFF131314 : 0xFFF1F3F4; }

    /** A card on the background. */
    static int card(boolean dark) { return dark ? 0xFF1F2023 : 0xFFFFFFFF; }

    /** A button or chip sitting on a card. */
    static int raised(boolean dark) { return dark ? 0xFF2C2D30 : 0xFFE8EAED; }

    /** The empty part of a bar or a switch. */
    static int track(boolean dark) { return dark ? 0xFF3C4043 : 0xFFD5D9DE; }

    /** A thin divider. */
    static int line(boolean dark) { return dark ? 0xFF26272A : 0xFFE3E6EA; }

    /** Body text. */
    static int text(boolean dark) { return dark ? 0xFFE8EAED : 0xFF202124; }

    /** Secondary text. */
    static int dim(boolean dark) { return dark ? 0xFF9AA0A6 : 0xFF5F6368; }

    /** The WCAG contrast ratio between two opaque colours, from 1 (the same) to 21 (black on white). */
    static double contrast(int argbA, int argbB) {
        double a = luminance(argbA), b = luminance(argbB);
        return (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
    }

    private static double luminance(int argb) {
        return 0.2126 * channel((argb >> 16) & 0xFF) + 0.7152 * channel((argb >> 8) & 0xFF) + 0.0722 * channel(argb & 0xFF);
    }

    private static double channel(int c) {
        double v = c / 255.0;
        return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }
}
