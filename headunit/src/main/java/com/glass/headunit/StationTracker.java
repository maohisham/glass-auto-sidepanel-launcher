package com.glass.headunit;

/**
 * Remembers which radio station is playing. A radio app first reports the station's name as the title, then replaces
 * the title with the song's text as the station's RDS data arrives. So the title is taken as the station name when a
 * station starts: the first title, or the first new title right after a station change (the player buffers, a new
 * session starts, or the station's logo changes). Titles after that are song text, and the name stays. Pure.
 */
final class StationTracker {

    /** After a station change begins, a new title counts as the station for this long. */
    static final long WINDOW_MS = 4000;
    /** A title that came this shortly before the logo changed was the new station's name. */
    private static final long TITLE_BEFORE_LOGO_MS = 3000;
    private static final int BUFFERING = 6, CONNECTING = 8;   // PlaybackState values

    private String name = "", lastTitle = "", lastLogo = "", stale = "";
    private long lastTitleChangeAt, pendingUntil;   // pendingUntil 0: no station change is waiting for its title

    /** The station now, or "" until a title has been seen. */
    String name() { return name; }

    /** The player's state changed: buffering or connecting is how a station change usually starts. */
    void onState(int playbackState, long nowMs) {
        if (playbackState == BUFFERING || playbackState == CONNECTING) startChange(nowMs);
    }

    /** A different media session began: a new station is starting. */
    void newSession(long nowMs) { startChange(nowMs); }

    /** The logo the tracker last saw ("" until one has been seen). */
    String logo() { return lastLogo; }

    /**
     * The station and logo saved from before the app restarted. While the same logo shows, the name stays, whatever
     * song text the player puts in the title; a different logo means another station. Does nothing for an empty name.
     */
    void restore(String savedName, String savedLogo) {
        String n = savedName == null ? "" : savedName.trim();
        if (n.isEmpty()) return;
        name = n;
        pendingUntil = 0;
        lastTitle = n;
        stale = "";
        lastTitleChangeAt = Long.MIN_VALUE / 2;   // not a title that just arrived
        lastLogo = savedLogo == null ? "" : savedLogo;
    }

    /** The panel tuned this station itself (from a chip or a pin), so its name is known. */
    void expect(String stationName) {
        name = stationName == null ? "" : stationName.trim();
        pendingUntil = 0;
        lastTitle = name;
    }

    /** The title and logo the player shows now (called again with the same values it does nothing). */
    void onMetadata(String title, String logoId, long nowMs) {
        String t = title == null ? "" : title.trim();
        String logo = logoId == null ? "" : logoId;
        if (!lastLogo.isEmpty() && !logo.isEmpty() && !lastLogo.equals(logo)) {
            // a different station logo: a new station. Its title may already be on screen (it came first) or still to come
            if (!lastTitle.isEmpty() && nowMs - lastTitleChangeAt <= TITLE_BEFORE_LOGO_MS && !lastTitle.equals(stale)) {
                name = lastTitle;
                pendingUntil = 0;
            } else {
                startChange(nowMs);
            }
        }
        if (!logo.isEmpty()) lastLogo = logo;
        if (!t.isEmpty()) {
            if (pendingUntil != 0 && nowMs > pendingUntil) pendingUntil = 0;
            if (name.isEmpty()) {
                name = t;
                pendingUntil = 0;
            } else if (pendingUntil != 0 && !t.equals(stale) && !t.equals(lastTitle)) {
                name = t;
                pendingUntil = 0;
            }
            if (!t.equals(lastTitle)) lastTitleChangeAt = nowMs;
            lastTitle = t;
        } else if (pendingUntil != 0 && nowMs > pendingUntil) {
            pendingUntil = 0;
        }
    }

    private void startChange(long nowMs) {
        stale = lastTitle;
        pendingUntil = nowMs + WINDOW_MS;
    }
}
