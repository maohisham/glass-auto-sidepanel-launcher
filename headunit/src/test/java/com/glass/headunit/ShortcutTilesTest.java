package com.glass.headunit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import org.junit.Test;

public class ShortcutTilesTest {

    @Test
    public void bothPresent() {
        assertEquals(Arrays.asList(ShortcutTiles.Id.MAP, ShortcutTiles.Id.ANDROID_AUTO), ShortcutTiles.front(true, true));
    }

    @Test
    public void onlyMap() { assertEquals(Arrays.asList(ShortcutTiles.Id.MAP), ShortcutTiles.front(true, false)); }

    @Test
    public void onlyAndroidAuto() { assertEquals(Arrays.asList(ShortcutTiles.Id.ANDROID_AUTO), ShortcutTiles.front(false, true)); }

    @Test
    public void neither() { assertTrue(ShortcutTiles.front(false, false).isEmpty()); }

    @Test
    public void settingsIsInTheHeaderNotAmongTheTiles() {
        // the tiles are the map app and Android Auto only; Settings is a button in the Apps header
        assertEquals(2, ShortcutTiles.Id.values().length);
    }
}
