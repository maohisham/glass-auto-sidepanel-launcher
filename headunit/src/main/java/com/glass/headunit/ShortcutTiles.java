package com.glass.headunit;

import java.util.ArrayList;
import java.util.List;

/** The shortcut tiles at the start of the Apps tab: the map app and Android Auto. (Settings is a button in the header.) Pure. */
final class ShortcutTiles {

    private ShortcutTiles() { }

    enum Id { MAP, ANDROID_AUTO }

    /** The tiles before the apps: the map app, then Android Auto, each only when it is installed. */
    static List<Id> front(boolean hasMap, boolean hasAndroidAuto) {
        List<Id> l = new ArrayList<>();
        if (hasMap) l.add(Id.MAP);
        if (hasAndroidAuto) l.add(Id.ANDROID_AUTO);
        return l;
    }
}
