package com.glass.headunit;

/** Where the lyrics scroll to: the current line sits about a third of the way down the view, so the next lines are visible. Pure. */
final class LyricFocus {

    private LyricFocus() { }

    /** How far down the view the middle of the current line should be. */
    static final float FRACTION = 0.33f;

    /** The scroll offset that puts the middle of the line at a third of the view's height, kept inside the content. */
    static int scrollFor(int lineTopPx, int lineHeightPx, int viewHeightPx, int contentHeightPx) {
        int want = lineTopPx + lineHeightPx / 2 - Math.round(viewHeightPx * FRACTION);
        int max = Math.max(0, contentHeightPx - viewHeightPx);
        return Math.max(0, Math.min(want, max));
    }
}
