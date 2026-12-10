package com.glass.headunit;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.View;

/** The rounded cards the panel's content sits on, in the current theme. */
final class Cards {

    private Cards() { }

    /** A card's corner radius in dp. */
    static final float RADIUS_DP = 22f;

    /** A card on the panel's background. */
    static Drawable card(Context c, boolean dark) { return rounded(c, Palette.card(dark)); }

    /** A button or chip sitting on a card. */
    static Drawable raised(Context c, boolean dark) { return rounded(c, Palette.raised(dark)); }

    /** Makes a view a card: the card shape, and a soft shadow in the light theme. */
    static void apply(View v, boolean dark) {
        v.setBackground(card(v.getContext(), dark));
        v.setElevation(dark ? 0f : Glass.dp(v.getContext(), 2));
    }

    private static Drawable rounded(Context c, int color) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(Glass.dp(c, RADIUS_DP));
        return g;
    }
}
