package com.glass.headunit;

/** How the bottom bar's five tabs fit a panel of a given width. Pure. */
final class BottomBarFit {

    private BottomBarFit() { }

    /** One tab's width in dp. */
    static int tabWidthDp(int panelWidthDp) { return panelWidthDp / 5; }

    /** True when a tab is wide enough for its label under the icon; otherwise only the icon is drawn. */
    static boolean labelsFit(int panelWidthDp) { return tabWidthDp(panelWidthDp) >= 56; }
}
