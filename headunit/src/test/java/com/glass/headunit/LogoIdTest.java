package com.glass.headunit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;

import java.util.Arrays;
import org.junit.Test;

public class LogoIdTest {

    private static int[] fill(int argb) {
        int[] p = new int[64];
        Arrays.fill(p, argb);
        return p;
    }

    @Test
    public void theSameLogoGivesTheSameId() { assertEquals(LogoId.of(fill(0xFF6464C8)), LogoId.of(fill(0xFF6464C8))); }

    @Test
    public void aTinyDifferenceInTheColoursIsStillTheSameLogo() {
        assertEquals(LogoId.of(fill(0xFF646464)), LogoId.of(fill(0xFF696565)));
    }

    @Test
    public void differentLogosGiveDifferentIds() { assertNotEquals(LogoId.of(fill(0xFFC83232)), LogoId.of(fill(0xFF3232C8))); }

    @Test
    public void aLogoWithAShapeDiffersFromAFlatOne() {
        int[] shape = fill(0xFFFFFFFF);
        for (int i = 0; i < 32; i++) shape[i] = 0xFF202020;
        assertNotEquals(LogoId.of(fill(0xFFFFFFFF)), LogoId.of(shape));
    }

    @Test
    public void nothingGivesAnEmptyId() {
        assertEquals("", LogoId.of(null));
        assertEquals("", LogoId.of(new int[0]));
        assertFalse(LogoId.of(fill(0xFF000000)).isEmpty());
    }
}
