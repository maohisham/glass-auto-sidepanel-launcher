package com.glass.headunit;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The shortcut tiles in the Apps tab: the map and Android Auto first, Settings last. Pure. */
final class ShortcutTiles {

    private ShortcutTiles() { }

    enum Id { MAP, ANDROID_AUTO, SETTINGS }

    /** The tiles before the apps: the map app, then Android Auto, each only when it is installed. */
    static List<Id> front(boolean hasMap, boolean hasAndroidAuto) {
        List<Id> l = new ArrayList<>();
        if (hasMap) l.add(Id.MAP);
        if (hasAndroidAuto) l.add(Id.ANDROID_AUTO);
        return l;
    }

    /** The tiles after the apps: Settings. */
    static List<Id> back() { return Collections.singletonList(Id.SETTINGS); }
}
