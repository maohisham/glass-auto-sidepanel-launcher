package com.glass.headunit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public class RadioChipsTest {

    private static Pin pin(String pkg, String kind, String name) {
        Pin p = new Pin();
        p.pkg = pkg;
        p.kind = kind;
        p.name = name;
        return p;
    }

    @Test
    public void noPinsGivesNoChips() { assertTrue(RadioChips.pick(new ArrayList<Pin>(), "com.ilv.vradio", 4).isEmpty()); }

    @Test
    public void onlyStationsOfThatApp() {
        List<Pin> pins = new ArrayList<>();
        pins.add(pin("com.ilv.vradio", Pin.SONG, "A song"));
        pins.add(pin("com.other.radio", Pin.STATION, "Elsewhere FM"));
        pins.add(pin("com.ilv.vradio", Pin.STATION, "Hot FM"));
        List<Pin> got = RadioChips.pick(pins, "com.ilv.vradio", 4);
        assertEquals(1, got.size());
        assertEquals("Hot FM", got.get(0).name);
    }

    @Test
    public void keepsPinnedOrder() {
        List<Pin> pins = new ArrayList<>();
        pins.add(pin("com.ilv.vradio", Pin.STATION, "One"));
        pins.add(pin("com.ilv.vradio", Pin.STATION, "Two"));
        pins.add(pin("com.ilv.vradio", Pin.STATION, "Three"));
        List<Pin> got = RadioChips.pick(pins, "com.ilv.vradio", 4);
        assertEquals("One", got.get(0).name);
        assertEquals("Two", got.get(1).name);
        assertEquals("Three", got.get(2).name);
    }

    @Test
    public void capsAtMax() {
        List<Pin> pins = new ArrayList<>();
        for (int i = 0; i < 6; i++) pins.add(pin("com.ilv.vradio", Pin.STATION, "S" + i));
        List<Pin> got = RadioChips.pick(pins, "com.ilv.vradio", 4);
        assertEquals(4, got.size());
        assertEquals("S3", got.get(3).name);
    }

    @Test
    public void nullPinsGiveNoChips() { assertTrue(RadioChips.pick(null, "com.ilv.vradio", 4).isEmpty()); }
}
