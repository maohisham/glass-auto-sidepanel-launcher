package com.glass.headunit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PanelFitTest {

    @Test
    public void aWideCarScreenPanelIsShort() { assertTrue(PanelFit.isShort(472)); }

    @Test
    public void aTallPanelIsNot() { assertFalse(PanelFit.isShort(720)); }

    @Test
    public void notBeforeTheHeightIsKnown() { assertFalse(PanelFit.isShort(0)); }

    @Test
    public void aShortPanelHasSmallerButtons() {
        assertEquals(48, PanelFit.playDp(true));
        assertEquals(60, PanelFit.playDp(false));
        assertEquals(36, PanelFit.buttonDp(true));
        assertEquals(40, PanelFit.buttonDp(false));
    }

    @Test
    public void theCompactPlayerFitsTheRoomLeftOnAShortPanel() {
        // what the card needs without lyrics must fit in what a 472 dp panel leaves after the header
        assertTrue(PanelFit.cardMinDp(true) <= 190);
        assertTrue(PanelFit.cardMinDp(false) >= PanelFit.cardMinDp(true));
    }
}
