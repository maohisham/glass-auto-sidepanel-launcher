package com.glass.headunit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ThemeDefaultTest {

    @Test
    public void autoIsTheThirdChoice() { assertEquals(3, ThemeDefault.AUTO); }

    @Test
    public void everyoneMovesToAutoTheFirstTime() { assertTrue(ThemeDefault.needsMove(false)); }

    @Test
    public void thePersonCanChooseAgainAfterwards() { assertFalse(ThemeDefault.needsMove(true)); }
}
