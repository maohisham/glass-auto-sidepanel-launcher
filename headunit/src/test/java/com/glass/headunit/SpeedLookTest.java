package com.glass.headunit;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SpeedLookTest {

    @Test
    public void overOnlyWhenAlertIsOn() { assertTrue(SpeedLook.isOver(120f, true, 110)); }

    @Test
    public void notOverAtTheLimit() { assertFalse(SpeedLook.isOver(110f, true, 110)); }

    @Test
    public void overJustAbove() { assertTrue(SpeedLook.isOver(110.1f, true, 110)); }

    @Test
    public void offWhenAlertDisabled() { assertFalse(SpeedLook.isOver(160f, false, 110)); }

    @Test
    public void theWarningColourIsReadableInBothThemes() {
        for (boolean dark : new boolean[]{true, false}) assertTrue(Palette.contrast(SpeedLook.overColor(dark), Palette.bg(dark)) >= 3.0);
    }
}
