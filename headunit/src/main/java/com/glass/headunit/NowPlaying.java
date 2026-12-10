package com.glass.headunit;

/** One immutable picture of what is playing, handed to the panel each time something visible changes. */
final class NowPlaying {

    final String pkg;          // null when nothing is playing
    final String playerLabel;
    final String title, artist;
    final boolean playing;
    final long positionMs, durationMs;
    final Lyrics lyrics;       // null when none was found (or none applies)
    final boolean lyricsLoading;
    final int line;            // index into lyrics.lines, -1 before the first line
    final boolean shuffleAvailable, shuffleOn;
    final boolean repeatAvailable;
    final int repeatMode;               // a PlaybackStateCompat.REPEAT_MODE_* value
    final android.graphics.Bitmap cover;   // small album cover, or null
    final String coverId;                   // changes when the cover does (for change detection)
    final boolean seekable;                 // the player offers seeking and reports a length: the progress bar can be dragged
    final String queueTitle;                // the name the player gives the list that is playing (a playlist), or ""
    final String station;                   // the radio station playing (kept apart from the title, which becomes the song text), or ""

    NowPlaying(String pkg, String playerLabel, String title, String artist, boolean playing,
               long positionMs, long durationMs, Lyrics lyrics, boolean lyricsLoading, int line,
               boolean shuffleAvailable, boolean shuffleOn, boolean repeatAvailable, int repeatMode,
               android.graphics.Bitmap cover, String coverId, boolean seekable, String queueTitle) {
        this(pkg, playerLabel, title, artist, playing, positionMs, durationMs, lyrics, lyricsLoading, line, shuffleAvailable, shuffleOn,
                repeatAvailable, repeatMode, cover, coverId, seekable, queueTitle, "");
    }

    NowPlaying(String pkg, String playerLabel, String title, String artist, boolean playing,
               long positionMs, long durationMs, Lyrics lyrics, boolean lyricsLoading, int line,
               boolean shuffleAvailable, boolean shuffleOn, boolean repeatAvailable, int repeatMode,
               android.graphics.Bitmap cover, String coverId, boolean seekable, String queueTitle, String station) {
        this.pkg = pkg;
        this.playerLabel = playerLabel;
        this.title = title;
        this.artist = artist;
        this.playing = playing;
        this.positionMs = positionMs;
        this.durationMs = durationMs;
        this.lyrics = lyrics;
        this.lyricsLoading = lyricsLoading;
        this.line = line;
        this.shuffleAvailable = shuffleAvailable;
        this.shuffleOn = shuffleOn;
        this.repeatAvailable = repeatAvailable;
        this.repeatMode = repeatMode;
        this.cover = cover;
        this.coverId = coverId == null ? "" : coverId;
        this.seekable = seekable;
        this.queueTitle = queueTitle == null ? "" : queueTitle;
        this.station = station == null ? "" : station;
    }

    static NowPlaying idle() { return new NowPlaying(null, "", "", "", false, 0, 0, null, false, -1, false, false, false, 0, null, "", false, ""); }

    /** What the panel would draw differently: used to avoid redrawing when nothing visible changed. */
    String key() {
        return pkg + "|" + title + "|" + artist + "|" + playing + "|" + lyricsLoading + "|" + (lyrics != null) + "|" + line + "|" + shuffleAvailable + "|" + shuffleOn + "|" + repeatAvailable + "|" + repeatMode + "|" + coverId + "|" + seekable + "|" + queueTitle + "|" + station;
    }
}
