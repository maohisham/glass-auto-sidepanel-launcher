package com.glass.headunit;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class AppChipTest {

    @Test
    public void showsLabelAndArrow() { assertEquals("YouTube Music ›", AppChip.label("YouTube Music", true)); }

    @Test
    public void hiddenWhenNotInstalled() { assertEquals("", AppChip.label("YouTube Music", false)); }

    @Test
    public void hiddenWhenNoLabel() {
        assertEquals("", AppChip.label("", true));
        assertEquals("", AppChip.label(null, true));
    }
}
