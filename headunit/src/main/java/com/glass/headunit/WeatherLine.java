package com.glass.headunit;

import java.util.function.ToDoubleFunction;

/** The weather line of the top strip: temperature and place together, or the place on its own line when both do not fit. Pure. */
final class WeatherLine {

    private WeatherLine() { }

    /** room is the width available in px (0 or less: not laid out yet, keep one line); measure gives a string's width in px. */
    static String build(String temp, String city, int room, ToDoubleFunction<String> measure) {
        if (city == null || city.isEmpty()) return temp;
        String one = temp + "  " + city;
        if (room <= 0 || measure.applyAsDouble(one) <= room) return one;
        return temp + "\n" + city;
    }

    /** The two lines of the card's weather half: the temperature (a degree sign, no unit letter) and the place (or a rain note). Never null. */
    static String[] parts(String tempText, String city) {
        String t = tempText == null ? "" : tempText.trim();
        if (t.endsWith("°C")) t = t.substring(0, t.length() - 1);
        return new String[]{t, city == null ? "" : city};
    }
}
