package com.glass.headunit;

/** Which theme a person gets before they have chosen one. Pure. */
final class ThemeDefault {

    private ThemeDefault() { }

    /** Auto (3) for a new install; Unit (0) for someone who already finished setup and so has always had it. */
    static int initial(boolean wizardDone) { return wizardDone ? 0 : 3; }
}
