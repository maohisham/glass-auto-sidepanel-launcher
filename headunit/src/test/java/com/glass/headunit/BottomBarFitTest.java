package com.glass.headunit;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BottomBarFitTest {

    @Test
    public void labelsFitFrom280dp() {
        assertTrue(BottomBarFit.labelsFit(280));
        assertFalse(BottomBarFit.labelsFit(270));
    }

    @Test
    public void tabsAreNeverNarrowerThan48dpFrom240dp() {
        for (int w = 240; w <= 800; w += 20) assertTrue("width " + w, BottomBarFit.tabWidthDp(w) >= 48);
    }
}
