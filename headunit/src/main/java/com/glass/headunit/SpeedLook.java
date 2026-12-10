package com.glass.headunit;

/** How the speed on the panel looks: red while over the speed alert's limit. Pure. */
final class SpeedLook {

    private SpeedLook() { }

    /** True when the speed alert is on and the car is faster than the limit. */
    static boolean isOver(float kmh, boolean alertOn, int limitKmh) { return alertOn && kmh > limitKmh; }

    /** The speed's colour while over the limit. */
    static int overColor(boolean dark) { return dark ? 0xFFFF6B6B : 0xFFD93025; }
}
