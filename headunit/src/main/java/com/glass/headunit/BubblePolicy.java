package com.glass.headunit;

/** When the floating bubbles show. Pure. */
final class BubblePolicy {

    private BubblePolicy() { }

    /**
     * The media and apps bubbles show over other apps, not over the panel itself: there the app chip and the bottom bar
     * do their job, and a bubble would only cover the panel's content.
     */
    static boolean showMediaAndApps(boolean panelInFront) { return !panelInFront; }
}
