package com.glass.headunit;

/**
 * Whether the lift of a finger counts as a tap. A swipe that skipped the track, or a hold that pinned the song, already
 * used the touch, so lifting the finger must not also open anything. Each new touch starts fresh. Pure.
 */
final class GestureGate {

    private boolean consumed;

    /** A finger went down: this touch is new. */
    void onDown() { consumed = false; }

    /** The touch did something (skipped a track, pinned a song): it is not a tap. */
    void consume() { consumed = true; }

    /** True when the lift may be treated as a tap. */
    boolean tapAllowed() { return !consumed; }
}
