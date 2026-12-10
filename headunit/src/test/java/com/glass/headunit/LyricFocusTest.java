package com.glass.headunit;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class LyricFocusTest {

    @Test
    public void centresTheLineAtAThird() {
        // line middle 620, a third of 300 is 99: scroll 521
        assertEquals(521, LyricFocus.scrollFor(600, 40, 300, 2000));
    }

    @Test
    public void firstLineClampsToZero() { assertEquals(0, LyricFocus.scrollFor(0, 40, 300, 2000)); }

    @Test
    public void lastLineClampsToTheEnd() { assertEquals(1700, LyricFocus.scrollFor(1960, 40, 300, 2000)); }

    @Test
    public void shortContentNeverScrolls() { assertEquals(0, LyricFocus.scrollFor(100, 40, 300, 250)); }
}
