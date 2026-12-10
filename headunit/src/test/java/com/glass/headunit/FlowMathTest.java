package com.glass.headunit;

import static org.junit.Assert.assertArrayEquals;

import org.junit.Test;

public class FlowMathTest {

    @Test
    public void everythingOnOneLineWhenItFits() {
        assertArrayEquals(new int[]{0, 0, 0}, FlowMath.rows(new int[]{100, 80, 60}, 300, 10));
    }

    @Test
    public void whatDoesNotFitMovesToTheNextLine() {
        // 100 + 10 + 80 = 190 fits in 200; adding 10 + 60 does not
        assertArrayEquals(new int[]{0, 0, 1}, FlowMath.rows(new int[]{100, 80, 60}, 200, 10));
    }

    @Test
    public void theGapCounts() {
        assertArrayEquals(new int[]{0, 1}, FlowMath.rows(new int[]{100, 100}, 205, 10));
        assertArrayEquals(new int[]{0, 0}, FlowMath.rows(new int[]{100, 100}, 210, 10));
    }

    @Test
    public void aTooWideItemSitsAloneOnItsLine() {
        assertArrayEquals(new int[]{0, 1, 2}, FlowMath.rows(new int[]{50, 400, 50}, 300, 10));
    }

    @Test
    public void nothingGivesNothing() {
        assertArrayEquals(new int[0], FlowMath.rows(new int[0], 300, 10));
    }
}
