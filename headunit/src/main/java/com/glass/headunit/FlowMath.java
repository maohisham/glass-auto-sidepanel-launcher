package com.glass.headunit;

/** Which line each item of a wrapping row goes on: as many as fit side by side, then the next line. Pure. */
final class FlowMath {

    private FlowMath() { }

    /** The line (0, 1, ...) for each item, given the items' widths, the width available and the gap between items. */
    static int[] rows(int[] widths, int maxWidth, int gap) {
        int[] row = new int[widths.length];
        int line = 0, x = 0;
        for (int i = 0; i < widths.length; i++) {
            if (x > 0 && x + gap + widths[i] > maxWidth) { line++; x = 0; }
            x += (x > 0 ? gap : 0) + widths[i];
            row[i] = line;
        }
        return row;
    }
}
