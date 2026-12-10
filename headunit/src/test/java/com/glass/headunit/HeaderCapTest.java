package com.glass.headunit;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class HeaderCapTest {

    @Test
    public void aTallPanelKeepsTheUsualSixtyPercent() { assertEquals(1200, HeaderCap.maxPx(2000, 400)); }

    @Test
    public void aShorterPanelLeavesTheCardItsMinimum() { assertEquals(480, HeaderCap.maxPx(900, 420)); }

    @Test
    public void aVeryShortPanelStillKeepsAQuarterForTheHeader() { assertEquals(100, HeaderCap.maxPx(400, 500)); }

    @Test
    public void notBeforeTheHeightIsKnown() { assertEquals(0, HeaderCap.maxPx(0, 400)); }
}
