package com.glass.headunit;

import android.content.Context;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;
import java.util.function.Consumer;

/**
 * The map switcher: a short list of the installed map apps over the panel, one large row each. Tapping one closes the
 * list and hands its package on (the panel opens it in the map's half of the split). It never stays on screen: a tap
 * outside the list, Back, or 10 seconds without a tap close it.
 */
final class MapSwitcher extends FrameLayout {

    static final long AUTO_CLOSE_MS = 10_000L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable onClose;
    private final Runnable autoClose;

    /** apps are {package, label}, best first; current is the package in use now (marked), or null. */
    MapSwitcher(Context ctx, boolean dark, List<String[]> apps, String current, Consumer<String> onPick, Runnable onClose) {
        super(ctx);
        this.onClose = onClose;
        this.autoClose = () -> { Spike.log("map switcher: closed by itself"); onClose.run(); };
        setBackgroundColor(0x99000000);
        setClickable(true);   // swallow touches so the panel below is not pressed through it
        setOnClickListener(v -> onClose.run());   // a tap outside the list closes it

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Cards.raised(ctx, dark));
        int pad = Glass.dp(ctx, 12);
        card.setPadding(pad, pad, pad, pad);
        card.setClickable(true);   // a tap on the card's own padding does not close it

        TextView title = new TextView(ctx);
        title.setText("Open in the map's half");
        title.setTextSize(16);
        title.setTextColor(PanelStyle.dim(dark));
        title.setPadding(Glass.dp(ctx, 8), 0, Glass.dp(ctx, 8), Glass.dp(ctx, 6));
        card.addView(title);

        LinearLayout rows = new LinearLayout(ctx);
        rows.setOrientation(LinearLayout.VERTICAL);
        for (String[] app : apps) rows.addView(row(ctx, dark, app, app[0].equals(current), onPick));
        ScrollView scroll = new ScrollView(ctx);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(rows);
        card.addView(scroll);

        int margin = Glass.dp(ctx, 16);
        LayoutParams cl = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        cl.setMargins(margin, margin, margin, margin);
        addView(card, cl);
    }

    private View row(Context ctx, boolean dark, String[] app, boolean inUse, Consumer<String> onPick) {
        LinearLayout r = new LinearLayout(ctx);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(Glass.dp(ctx, 72));   // a large target: this is tapped while the car may be moving
        int p = Glass.dp(ctx, 10);
        r.setPadding(p, 0, p, 0);
        r.setBackground(Glass.pressOverlay(ctx, dark, 12));
        r.setClickable(true);
        r.setContentDescription((inUse ? "In use: " : "Open ") + app[1]);
        r.setOnClickListener(v -> {
            Spike.log("map switcher: picked " + app[0]);
            onClose.run();
            onPick.accept(app[0]);
        });

        ImageView icon = new ImageView(ctx);
        icon.setImageDrawable(AppIcons.get(ctx, app[0]));
        r.addView(icon, new LinearLayout.LayoutParams(Glass.dp(ctx, 48), Glass.dp(ctx, 48)));

        TextView name = new TextView(ctx);
        name.setText(app[1]);
        name.setTextSize(20);
        name.setTypeface(Typeface.DEFAULT, inUse ? Typeface.BOLD : Typeface.NORMAL);
        name.setTextColor(PanelStyle.fg(dark));
        name.setSingleLine();
        name.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        nl.leftMargin = Glass.dp(ctx, 14);
        r.addView(name, nl);

        if (inUse) {
            TextView mark = new TextView(ctx);
            mark.setText("In use");
            mark.setTextSize(14);
            mark.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            mark.setTextColor(PanelStyle.accent(dark));
            r.addView(mark);
        }
        return r;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        handler.postDelayed(autoClose, AUTO_CLOSE_MS);
    }

    @Override
    protected void onDetachedFromWindow() {
        handler.removeCallbacks(autoClose);
        super.onDetachedFromWindow();
    }
}
