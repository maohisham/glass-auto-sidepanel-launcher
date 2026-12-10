package com.glass.headunit;

/** Which tab a screen belongs to, and which screen a tab opens. Pure. */
final class TabPolicy {

    private TabPolicy() { }

    /** The tab to light up while a screen is showing. The player picker belongs to Music, Settings to Apps. */
    static Tab tabFor(Screen s) {
        switch (s) {
            case DRIVE: return Tab.DRIVE;
            case PRAYER: return Tab.PRAYER;
            case WEATHER: return Tab.WEATHER;
            case APPS: case SETTINGS: return Tab.APPS;
            default: return Tab.MUSIC;
        }
    }

    /** The screen a tab opens. */
    static Screen screenFor(Tab t) {
        switch (t) {
            case DRIVE: return Screen.DRIVE;
            case PRAYER: return Screen.PRAYER;
            case WEATHER: return Screen.WEATHER;
            case APPS: return Screen.APPS;
            default: return Screen.MAIN;
        }
    }
}
