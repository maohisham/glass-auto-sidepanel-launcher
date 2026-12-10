package com.glass.headunit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public class HistoryWithoutTest {

    private static History.Entry entry(String pkg, String title) {
        History.Entry e = new History.Entry();
        e.pkg = pkg;
        e.title = title;
        e.artist = "";
        return e;
    }

    @Test
    public void dropsOnlyThatAppsEntriesAndKeepsTheOrder() {
        List<History.Entry> l = new ArrayList<>();
        l.add(entry("com.ilv.vradio", "Some Song - Some Band"));
        l.add(entry("com.spotify.music", "A Song"));
        l.add(entry("com.ilv.vradio", "Another Song"));
        l.add(entry("com.google.android.apps.youtube.music", "Easy On Me"));
        List<History.Entry> got = History.without(l, "com.ilv.vradio");
        assertEquals(2, got.size());
        assertEquals("A Song", got.get(0).title);
        assertEquals("Easy On Me", got.get(1).title);
    }

    @Test
    public void anAppWithNoEntriesChangesNothing() {
        List<History.Entry> l = new ArrayList<>();
        l.add(entry("com.spotify.music", "A Song"));
        assertEquals(1, History.without(l, "com.ilv.vradio").size());
    }

    @Test
    public void anEmptyListStaysEmpty() { assertTrue(History.without(new ArrayList<History.Entry>(), "com.ilv.vradio").isEmpty()); }
}
