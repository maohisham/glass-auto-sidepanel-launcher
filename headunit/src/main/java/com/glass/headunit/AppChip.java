package com.glass.headunit;

/** The small chip on the player card that opens the player's own app. Pure. */
final class AppChip {

    private AppChip() { }

    /** The chip's words, or an empty string when the chip should not show (no name, or the app is gone). */
    static String label(String playerLabel, boolean installed) {
        if (!installed || playerLabel == null || playerLabel.isEmpty()) return "";
        return playerLabel + " ›";
    }
}
