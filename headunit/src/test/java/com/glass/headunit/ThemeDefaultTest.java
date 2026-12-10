package com.glass.headunit;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ThemeDefaultTest {

    @Test
    public void newInstallsGetAuto() { assertEquals(3, ThemeDefault.initial(false)); }

    @Test
    public void existingInstallsKeepUnit() { assertEquals(0, ThemeDefault.initial(true)); }
}
