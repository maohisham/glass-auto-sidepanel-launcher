package com.glass.headunit;

/** How tall the panel's top part (speed, cards, notices) may grow, so the player card below always keeps room for its buttons. Pure. */
final class HeaderCap {

    private HeaderCap() { }

    /** At most 60% of the height, and never so much that the player card gets less than cardMinPx; never under a quarter. 0 until the height is known. */
    static int maxPx(int heightPx, int cardMinPx) {
        if (heightPx <= 0) return 0;
        int cap = Math.min(Math.round(heightPx * 0.6f), heightPx - cardMinPx);
        return Math.max(cap, Math.round(heightPx * 0.25f));
    }
}
