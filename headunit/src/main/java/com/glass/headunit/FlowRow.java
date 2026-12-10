package com.glass.headunit;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

/**
 * A row that keeps its items side by side while they fit and moves the rest to the next line (see FlowMath). Each
 * line's items are centred on each other vertically; the lines can be centred across the width or start at the left.
 */
final class FlowRow extends ViewGroup {

    private final int gapPx, lineGapPx;
    private final boolean centred;
    private int[] rowOf = new int[0];
    private int[] rowHeights = new int[0], rowWidths = new int[0];

    FlowRow(Context c, int gapPx, int lineGapPx, boolean centred) {
        super(c);
        this.gapPx = gapPx;
        this.lineGapPx = lineGapPx;
        this.centred = centred;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int mode = MeasureSpec.getMode(widthSpec);
        int maxW = mode == MeasureSpec.UNSPECIFIED ? Integer.MAX_VALUE / 4 : MeasureSpec.getSize(widthSpec) - getPaddingLeft() - getPaddingRight();
        int n = getChildCount(), shown = 0;
        int[] widths = new int[n];
        int[] index = new int[n];
        for (int i = 0; i < n; i++) {
            View v = getChildAt(i);
            if (v.getVisibility() == GONE) continue;
            v.measure(MeasureSpec.makeMeasureSpec(Math.max(0, maxW), MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            widths[shown] = v.getMeasuredWidth();
            index[shown] = i;
            shown++;
        }
        int[] packed = java.util.Arrays.copyOf(widths, shown);
        int[] rows = FlowMath.rows(packed, maxW, gapPx);
        rowOf = new int[n];
        java.util.Arrays.fill(rowOf, -1);
        int lines = shown == 0 ? 0 : rows[shown - 1] + 1;
        rowHeights = new int[lines];
        rowWidths = new int[lines];
        for (int k = 0; k < shown; k++) {
            int r = rows[k];
            View v = getChildAt(index[k]);
            rowOf[index[k]] = r;
            rowHeights[r] = Math.max(rowHeights[r], v.getMeasuredHeight());
            rowWidths[r] += (rowWidths[r] > 0 ? gapPx : 0) + v.getMeasuredWidth();
        }
        int h = 0, w = 0;
        for (int r = 0; r < lines; r++) { h += rowHeights[r] + (r > 0 ? lineGapPx : 0); w = Math.max(w, rowWidths[r]); }
        int width = mode == MeasureSpec.EXACTLY ? MeasureSpec.getSize(widthSpec) : w + getPaddingLeft() + getPaddingRight();
        setMeasuredDimension(resolveSize(width, widthSpec), resolveSize(h + getPaddingTop() + getPaddingBottom(), heightSpec));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int inner = r - l - getPaddingLeft() - getPaddingRight();
        int[] x = new int[rowHeights.length];
        int[] top = new int[rowHeights.length];
        int y = getPaddingTop();
        for (int row = 0; row < rowHeights.length; row++) {
            top[row] = y;
            y += rowHeights[row] + lineGapPx;
            x[row] = getPaddingLeft() + (centred ? Math.max(0, (inner - rowWidths[row]) / 2) : 0);
        }
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            int row = i < rowOf.length ? rowOf[i] : -1;
            if (v.getVisibility() == GONE || row < 0) continue;
            int cy = top[row] + (rowHeights[row] - v.getMeasuredHeight()) / 2;
            v.layout(x[row], cy, x[row] + v.getMeasuredWidth(), cy + v.getMeasuredHeight());
            x[row] += v.getMeasuredWidth() + gapPx;
        }
    }
}
