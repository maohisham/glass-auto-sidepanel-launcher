package com.glass.headunit;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class GestureGateTest {

    @Test
    public void aPlainTapIsAllowed() {
        GestureGate g = new GestureGate();
        g.onDown();
        assertTrue(g.tapAllowed());
    }

    @Test
    public void aSwipeThatSkippedTheTrackIsNotATap() {
        GestureGate g = new GestureGate();
        g.onDown();
        g.consume();   // the swipe skipped the track
        assertFalse(g.tapAllowed());
    }

    @Test
    public void aHoldThatPinnedTheSongIsNotATapHoweverLongTheFingerStaysDown() {
        GestureGate g = new GestureGate();
        g.onDown();
        g.consume();   // the hold pinned the song, the finger lifts much later
        assertFalse(g.tapAllowed());
        assertFalse(g.tapAllowed());
    }

    @Test
    public void theNextTouchStartsFresh() {
        GestureGate g = new GestureGate();
        g.onDown();
        g.consume();
        g.onDown();
        assertTrue(g.tapAllowed());
    }
}
