package com.glass.headunit;

import java.util.ArrayList;
import java.util.List;

/** Which pinned stations show as chips under the radio picture. Pure. */
final class RadioChips {

    private RadioChips() { }

    /** The pinned stations of that radio app, in the order they were pinned, at most max. Never null. */
    static List<Pin> pick(List<Pin> pins, String radioPkg, int max) {
        List<Pin> out = new ArrayList<>();
        if (pins == null) return out;
        for (Pin p : pins) {
            if (out.size() >= max) break;
            if (Pin.STATION.equals(p.kind) && radioPkg != null && radioPkg.equals(p.pkg)) out.add(p);
        }
        return out;
    }
}
