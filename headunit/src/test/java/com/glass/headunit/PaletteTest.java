package com.glass.headunit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PaletteTest {

    @Test
    public void darkValuesMatchTheSpec() {
        assertEquals(0xFF131314, Palette.bg(true));
        assertEquals(0xFF1F2023, Palette.card(true));
        assertEquals(0xFF2C2D30, Palette.raised(true));
        assertEquals(0xFF3C4043, Palette.track(true));
        assertEquals(0xFF26272A, Palette.line(true));
        assertEquals(0xFFE8EAED, Palette.text(true));
        assertEquals(0xFF9AA0A6, Palette.dim(true));
    }

    @Test
    public void lightValuesMatchTheSpec() {
        assertEquals(0xFFF1F3F4, Palette.bg(false));
        assertEquals(0xFFFFFFFF, Palette.card(false));
        assertEquals(0xFFE8EAED, Palette.raised(false));
        assertEquals(0xFFD5D9DE, Palette.track(false));
        assertEquals(0xFFE3E6EA, Palette.line(false));
        assertEquals(0xFF202124, Palette.text(false));
        assertEquals(0xFF5F6368, Palette.dim(false));
    }

    @Test
    public void textIsReadableOnBackgroundAndCard() {
        for (boolean dark : new boolean[]{true, false}) {
            assertTrue(Palette.contrast(Palette.text(dark), Palette.bg(dark)) >= 4.5);
            assertTrue(Palette.contrast(Palette.text(dark), Palette.card(dark)) >= 4.5);
        }
    }

    @Test
    public void dimTextIsReadableOnCards() {
        for (boolean dark : new boolean[]{true, false}) assertTrue(Palette.contrast(Palette.dim(dark), Palette.card(dark)) >= 4.5);
    }

    @Test
    public void contrastOfBlackAndWhiteIs21() {
        assertEquals(21.0, Palette.contrast(0xFF000000, 0xFFFFFFFF), 0.01);
    }
}
