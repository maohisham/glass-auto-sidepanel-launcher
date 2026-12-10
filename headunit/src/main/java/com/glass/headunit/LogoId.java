package com.glass.headunit;

/**
 * A short id for a station's logo, made from the colours of a few sampled pixels, so the same logo gives the same id
 * every time it arrives (a new bitmap object for each song update, or after the app restarts) and a different logo
 * gives a different one. Pure.
 */
final class LogoId {

    private LogoId() { }

    /** The id of a picture given as sampled pixels (the panel samples an 8 x 8 grid). "" when there are none. */
    static String of(int[] argbPixels) {
        if (argbPixels == null || argbPixels.length == 0) return "";
        int[] q = new int[argbPixels.length];
        for (int i = 0; i < q.length; i++) {
            int p = argbPixels[i];
            q[i] = (((p >> 16) & 0xFF) >> 5) << 6 | (((p >> 8) & 0xFF) >> 5) << 3 | ((p & 0xFF) >> 5);   // three bits a colour, so tiny differences do not matter
        }
        return "l" + Integer.toHexString(java.util.Arrays.hashCode(q));
    }
}
