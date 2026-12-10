package com.glass.headunit;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class TabPolicyTest {

    @Test
    public void everyScreenBelongsToATab() {
        assertEquals(Tab.MUSIC, TabPolicy.tabFor(Screen.MAIN));
        assertEquals(Tab.MUSIC, TabPolicy.tabFor(Screen.PICKER));
        assertEquals(Tab.DRIVE, TabPolicy.tabFor(Screen.DRIVE));
        assertEquals(Tab.PRAYER, TabPolicy.tabFor(Screen.PRAYER));
        assertEquals(Tab.WEATHER, TabPolicy.tabFor(Screen.WEATHER));
        assertEquals(Tab.APPS, TabPolicy.tabFor(Screen.APPS));
        assertEquals(Tab.APPS, TabPolicy.tabFor(Screen.SETTINGS));
    }

    @Test
    public void aTabOpensItsOwnScreen() {
        assertEquals(Screen.MAIN, TabPolicy.screenFor(Tab.MUSIC));
        assertEquals(Screen.DRIVE, TabPolicy.screenFor(Tab.DRIVE));
        assertEquals(Screen.PRAYER, TabPolicy.screenFor(Tab.PRAYER));
        assertEquals(Screen.WEATHER, TabPolicy.screenFor(Tab.WEATHER));
        assertEquals(Screen.APPS, TabPolicy.screenFor(Tab.APPS));
    }

    @Test
    public void tabAndScreenRoundTrip() {
        for (Tab t : Tab.values()) assertEquals(t, TabPolicy.tabFor(TabPolicy.screenFor(t)));
    }
}
