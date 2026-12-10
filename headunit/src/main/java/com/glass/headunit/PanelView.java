package com.glass.headunit;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * The right-hand panel, built from plain views over a soft glass backdrop: the prayer strip on top (tap it for the full
 * table), then the song, its progress bar, one line of round media buttons, a small row of round shortcut buttons,
 * then the lyrics. When nothing is playing the prayer table fills the space. The views are rebuilt only when the width
 * class, text size or theme changes; ordinary updates only change text, and the lyrics list scrolls only when the lit
 * line changes.
 */
final class PanelView extends LinearLayout {

    interface Controls { void play(); void pause(); void next(); void previous(); void toggleShuffle(); void toggleRepeat(); void seekTo(long ms); void pinNowPlaying(); }


    private PanelMode mode = PanelMode.REGULAR;
    private int textSize = 1;
    private int lyricsSize = -1;   // -1 follows textSize
    private boolean dark = true;
    private Controls controls;
    private Runnable onPlayer, onSettings, onPrayer, onDrive, onWeather, onApps;
    private boolean scoreEnabled = true;
    private EcoScore.Stats score;
    private TextView scoreChip, speedChip;
    private float speedKmh;
    private boolean speedFix;

    private Prayer.Data prayer;
    private Weather.Data weather;
    private boolean offline, locationMissing;
    private NowPlaying now = NowPlaying.idle();
    private long nowReceivedAt;

    private LinearLayout clockBlock, rightCol, weatherBox, prayerBox;
    private View stripDivider;
    private TextView clockText, ampmText, dateText;
    private boolean clockOn = true;
    private boolean swipeEnabled = true, swipeTracking, held;
    private float downX, downY;
    private long downAt, heldMs, releasedAt;
    private int clockMode = ClockText.FOLLOW;
    private String clockShown = "", dateShown = "";
    private LinearLayout headerBlock, topRow, stripBox, banners, nowBox, songRow, mediaRow, progRow, barBox, lyricList, idleBox;
    private CoverView coverView, radioCover;
    private LinearLayout radioBox, radioArea;
    private String skyShown = "";
    private TextView radioTitle, radioInfo, radioPlayer;
    private MaxHeightScrollView headerScroll;
    private TextView weatherText, prayerText, title, artist, bigText, header, elapsedText, durationText, idleNote;
    private IconView shuffleBtn, repeatBtn, prevBtn, mainBtn, nextBtn;
    private BarView mediaBar;
    private PrayerTableView idleTable;
    private TextView idleWeather;
    private ScrollView scroll;
    private Lyrics shownLyrics;
    private final List<TextView> lineViews = new ArrayList<>();
    private int litLine = -2;
    private int tickCount;

    PanelView(Context ctx) {
        super(ctx);
        build();
    }

    // ---- configuration from the activity ----

    void setControls(Controls c) { controls = c; }
    void setOnPlayer(Runnable r) { onPlayer = r; build(); }

    /** The Apps button in the top row: shown only while there is something to run (the home launcher option is on). */
    void setOnApps(Runnable r) {
        if ((r == null) == (onApps == null)) { onApps = r; return; }
        onApps = r;
        build();
    }
    void setOnSettings(Runnable r) { onSettings = r; build(); }
    void setOnPrayer(Runnable r) { onPrayer = r; }
    void setOnDrive(Runnable r) { onDrive = r; }
    void setOnWeather(Runnable r) { onWeather = r; }

    /** Shows or hides the driving score chip (the setting). */
    void setScoreEnabled(boolean on) {
        if (on == scoreEnabled) return;
        scoreEnabled = on;
        build();
    }

    /** The current speed for the chip; pass hasFix false when there is no reading. */
    void showSpeed(float kmh, boolean hasFix) {
        speedKmh = kmh;
        speedFix = hasFix;
        bindSpeed();
    }

    /** The latest score, or null when there is no trip yet. */
    void showScore(EcoScore.Stats s) {
        score = s;
        bindScore();
    }

    /** Rebuilds only when something that changes the views changed. */
    void setStyle(PanelMode m, int textSize, int lyricsSize, boolean dark) {
        // a new width only matters when it moves the speed and Score chip to or from their own row
        int[] fit = scoreEnabled ? TopRowFit.fit(getResources().getConfiguration().screenWidthDp, builtIcons, m == PanelMode.COMPACT ? 12 : 20) : new int[]{44, 12, 0};
        if (m == mode && textSize == this.textSize && lyricsSize == this.lyricsSize && dark == this.dark && java.util.Arrays.equals(fit, builtFit)) return;
        this.mode = m;
        this.textSize = textSize;
        this.lyricsSize = lyricsSize;
        this.dark = dark;
        build();
    }

    PanelMode mode() { return mode; }
    int textSize() { return textSize; }
    boolean isDark() { return dark; }
    Prayer.Data prayer() { return prayer; }
    Weather.Data weather() { return weather; }

    // ---- data in ----

    void showData(Prayer.Data p, Weather.Data w, boolean offline, boolean locationMissing) {
        prayer = p;
        weather = w;
        this.offline = offline;
        this.locationMissing = locationMissing;
        bindTop();
        bindBanners();
        bindLyricsArea();
    }

    void showNowPlaying(NowPlaying n) {
        now = n == null ? NowPlaying.idle() : n;
        showPlayerIcon();
        nowReceivedAt = SystemClock.elapsedRealtime();
        bindNow();
        bindLyricsArea();
    }

    /** Once a second: the countdown and the song's bar move; banners are re-checked every 5 s (permissions can change while it runs). */
    void tick() {
        if (prayer != null) Prayer.recompute(prayer);
        bindTop();
        bindProgress();
        if (now.pkg == null) bindLyricsArea();
        if (++tickCount % 5 == 0) bindBanners();
    }

    // ---- building ----

    private float sp(float base) { return PanelStyle.sp(base, textSize, mode); }

    private float lyricSp(float base) { return PanelStyle.lyricSp(base, lyricsSize, textSize, mode); }

    private int dp(float v) { return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics())); }

    /** Text for the lyrics list: sized by the lyrics' own setting. */
    private TextView lyricText(float baseSp, boolean bold, int color) {
        TextView t = new TextView(getContext());
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, lyricSp(baseSp));
        t.setTypeface(Typeface.DEFAULT, bold ? Typeface.BOLD : Typeface.NORMAL);
        t.setTextColor(color);
        return t;
    }

    private TextView text(float baseSp, boolean bold, int color) {
        TextView t = new TextView(getContext());
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp(baseSp));
        t.setTypeface(Typeface.DEFAULT, bold ? Typeface.BOLD : Typeface.NORMAL);
        t.setTextColor(color);
        return t;
    }

    /** The player button shows the app playing now (or the last one used), with the drawn note when there is none. */
    private void showPlayerIcon() {
        if (playerBtn == null) return;
        String pkg = TopIcons.player(now.pkg, Settings.of(getContext()).lastPlayer());
        if (java.util.Objects.equals(pkg, playerIconPkg)) return;
        playerIconPkg = pkg;
        playerBtn.setAppIcon(pkg == null ? null : AppIcons.get(getContext(), pkg));
    }

    /** Icon size in dp, a little smaller on a narrow panel but never below a comfortable tap target. */
    private int iconDp(int base) { return Math.max(34, Math.round(base * (mode == PanelMode.COMPACT ? 0.92f : 1f))); }

    private IconView icon(Icon i, String description, int sizeDp, IconView.Style style, Runnable r) {
        return new IconView(getContext(), i, description, dark, iconDp(sizeDp), style, r);
    }

    /** A tappable area inside a glass card that lights up while pressed. */
    private LinearLayout tapArea(String description, View content, Runnable onClick) {
        LinearLayout box = new LinearLayout(getContext());
        box.setOrientation(VERTICAL);
        box.setPadding(dp(10), dp(8), dp(10), dp(8));
        box.setBackground(Glass.pressOverlay(getContext(), dark, 12));
        box.setClickable(true);
        box.setContentDescription(description);
        box.setOnClickListener(v -> onClick.run());
        box.addView(content);
        return box;
    }

    private LayoutParams gapped(int leftDp) {
        LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        lp.leftMargin = dp(leftDp);
        return lp;
    }

    private LinearLayout tripLine;
    private TextView arriveText, masjidChip, breakRow;
    private String tripArrive, tripBreak;
    private boolean tripMasjid, tripNavigating;
    private java.util.function.Consumer<String> onSearch;
    private Runnable onBreakDismissed;

    /** The trip helper's map searches ("masjid", "R&R") and the break row being closed by a tap. */
    void setOnSearch(java.util.function.Consumer<String> search, Runnable breakDismissed) { onSearch = search; onBreakDismissed = breakDismissed; }

    /** What the trip helper shows: "arrive …" and Find masjid under the prayer line, and the break row; nulls hide them. */
    void setTrip(String arrive, boolean masjid, String breakLine, boolean navigating) {
        tripNavigating = navigating;   // the break row then only closes on a tap: a search would be ignored
        if (java.util.Objects.equals(arrive, tripArrive) && masjid == tripMasjid && java.util.Objects.equals(breakLine, tripBreak)) return;
        tripArrive = arrive;
        tripMasjid = masjid;
        tripBreak = breakLine;
        bindTrip();
    }

    private void bindTrip() {
        if (tripLine == null) return;
        Changed.set(arriveText, tripArrive == null ? "" : tripArrive);
        arriveText.setVisibility(tripArrive == null ? GONE : VISIBLE);
        masjidChip.setVisibility(tripMasjid ? VISIBLE : GONE);
        tripLine.setVisibility(tripArrive != null || tripMasjid ? VISIBLE : GONE);
        if (tripBreak != null) Changed.set(breakRow, tripBreak);
        breakRow.setVisibility(tripBreak == null ? GONE : VISIBLE);
        if (stripBox != null) updateStrip();
    }

    private int builtIcons;
    private boolean scoreOwnRow;
    private int[] builtFit;
    private IconView playerBtn;
    private String playerIconPkg;

    private void build() {
        removeAllViews();
        lineViews.clear();
        shownLyrics = null;
        litLine = -2;
        setOrientation(VERTICAL);
        int pad = dp(mode == PanelMode.COMPACT ? 12 : 20);
        setPadding(pad, pad, pad, pad);
        skyShown = "";
        setBackground(new android.graphics.drawable.ColorDrawable(Palette.bg(dark)));
        int fg = PanelStyle.fg(dark), dim = PanelStyle.dim(dark), accent = PanelStyle.accent(dark);

        // everything above the lyrics scrolls if the panel is short, so the controls are never clipped
        headerBlock = new LinearLayout(getContext());
        headerBlock.setOrientation(VERTICAL);
        headerScroll = new MaxHeightScrollView(getContext());
        headerScroll.setVerticalScrollBarEnabled(false);
        headerScroll.addView(headerBlock);
        headerScroll.setMaxHeightPx(PanelStyle.headerMaxPx(getHeight()));
        addView(headerScroll, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        // top row: the three round shortcuts (the driving score chip joins them on the right)
        topRow = new LinearLayout(getContext());
        topRow.setOrientation(HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        topRow.setPadding(0, 0, 0, dp(10));
        final String[] aa = androidAutoApp();
        String mapPkg = mapsInstalled() ? MapAppRepo.selected(getContext()) : null;
        int icons = (onPlayer != null ? 1 : 0) + (onSettings != null ? 1 : 0) + (onApps != null ? 1 : 0) + (mapPkg != null ? 1 : 0) + (aa != null ? 1 : 0);
        builtIcons = icons;
        // full-size buttons when there is room; smaller ones keep the speed and Score on this row; only a narrow split
        // gives them a row of their own
        int[] fit = scoreEnabled ? TopRowFit.fit(getResources().getConfiguration().screenWidthDp, icons, mode == PanelMode.COMPACT ? 12 : 20) : new int[]{44, 12, 0};
        int size = fit[0], gap = fit[1];
        scoreOwnRow = fit[2] == 1;
        builtFit = fit;
        java.util.List<View> buttons = new java.util.ArrayList<>();
        playerBtn = null;
        playerIconPkg = null;   // a new button: show the icon again
        if (onPlayer != null) {
            playerBtn = new IconView(getContext(), Icon.PLAYER, "Choose a player", dark, size, IconView.Style.NORMAL, () -> onPlayer.run());
            buttons.add(playerBtn);
            showPlayerIcon();
        }
        if (onSettings != null) buttons.add(new IconView(getContext(), Icon.SETTINGS, "Settings", dark, size, IconView.Style.NORMAL, () -> onSettings.run()));
        if (onApps != null) buttons.add(new IconView(getContext(), Icon.APPS, "Apps", dark, size, IconView.Style.NORMAL, () -> onApps.run()));
        if (mapPkg != null) {
            IconView m = new IconView(getContext(), Icon.MAPS, "Open the map app", dark, size, IconView.Style.NORMAL, this::openMaps);
            m.setAppIcon(AppIcons.get(getContext(), mapPkg));
            buttons.add(m);
        }
        if (aa != null) {
            IconView a = new IconView(getContext(), Icon.CAR, "Android Auto", dark, size, IconView.Style.NORMAL, () -> openAndroidAuto(aa[0]));
            a.setAppIcon(AppIcons.get(getContext(), aa[0]));
            buttons.add(a);
        }
        for (View b : buttons) topRow.addView(b, gapped(topRow.getChildCount() == 0 ? 0 : gap));
        topRow.addView(new View(getContext()), new LayoutParams(0, 1, 1f));
        LinearLayout scoreRow = topRow;
        if (scoreOwnRow) {
            topRow.setPadding(0, 0, 0, dp(6));
            scoreRow = new LinearLayout(getContext());
            scoreRow.setOrientation(HORIZONTAL);
            scoreRow.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
            scoreRow.setPadding(0, 0, 0, dp(10));
        }
        scoreChip = null;
        speedChip = null;
        if (scoreEnabled) {
            speedChip = text(16, true, fg);
            speedChip.setGravity(Gravity.CENTER);
            speedChip.setPadding(dp(4), dp(10), dp(4), dp(10));   // plain text: it is not a button
            speedChip.setContentDescription("Current speed");
            LayoutParams sp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            sp.rightMargin = dp(6);
            scoreRow.addView(speedChip, sp);
            scoreChip = text(16, true, dim);
            scoreChip.setGravity(Gravity.CENTER);
            scoreChip.setPadding(dp(16), dp(10), dp(16), dp(10));
            scoreChip.setBackground(Glass.button(getContext(), dark, false, false, 22));
            scoreChip.setClickable(true);
            scoreChip.setContentDescription("Open the driving score");
            scoreChip.setOnClickListener(v -> { if (onDrive != null) onDrive.run(); });
            scoreRow.addView(scoreChip);
        }
        topRow.setVisibility(topRow.getChildCount() <= 1 ? GONE : VISIBLE);
        headerBlock.addView(topRow);
        if (scoreRow != topRow && scoreRow.getChildCount() > 0) headerBlock.addView(scoreRow);

        // prayer strip: tap for the full table
        stripBox = new LinearLayout(getContext());
        stripBox.setOrientation(clockOn || mode != PanelMode.COMPACT ? HORIZONTAL : VERTICAL);
        stripBox.setPadding(dp(4), dp(4), dp(4), dp(4));
        stripBox.setBackground(Glass.button(getContext(), dark, false, false, 14));
        weatherText = text(16, false, fg);
        weatherText.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));   // as wide as its half, so the fit can be measured
        // its width is set by the layout, not the text: when it changes, decide again whether the place needs its own line
        weatherText.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> { if (r - l != or - ol) v.post(this::bindWeather); });
        prayerText = text(16, true, accent);
        // two tappable halves: the weather opens the forecast, the prayer opens the table
        weatherBox = tapArea("Open the weather", weatherText, () -> { if (onWeather != null) onWeather.run(); });
        // the mosque icon sits at the left of the prayer text
        LinearLayout prayerLine = new LinearLayout(getContext());
        prayerLine.setOrientation(HORIZONTAL);
        prayerLine.setGravity(mode == PanelMode.COMPACT ? Gravity.CENTER_VERTICAL | Gravity.START : Gravity.CENTER_VERTICAL | Gravity.END);
        TextView mosque = text(20, false, fg);      // the emoji keeps its own colours
        mosque.setText("🕌");
        mosque.setContentDescription("Prayer");
        prayerLine.addView(mosque);
        LayoutParams pl = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        pl.leftMargin = dp(8);
        prayerLine.addView(prayerText, pl);
        prayerBox = tapArea("Open the prayer times", prayerLine, () -> { if (onPrayer != null) onPrayer.run(); });
        // the trip helper, under the prayer line while driving: when you arrive, and a button to find a masjid
        tripLine = new LinearLayout(getContext());
        tripLine.setOrientation(HORIZONTAL);
        tripLine.setGravity(Gravity.CENTER_VERTICAL | (mode == PanelMode.COMPACT || clockOn ? Gravity.START : Gravity.END));
        arriveText = text(15, false, dim);
        tripLine.addView(arriveText);
        masjidChip = text(15, true, accent);
        masjidChip.setText("🕌 Find masjid");
        masjidChip.setPadding(dp(12), dp(6), dp(12), dp(6));
        masjidChip.setBackground(Glass.button(getContext(), dark, false, false, 16));
        masjidChip.setClickable(true);
        masjidChip.setContentDescription("Find a masjid nearby in the map app");
        masjidChip.setOnClickListener(v -> { if (onSearch != null) onSearch.accept("masjid"); });
        LayoutParams mc = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        mc.leftMargin = dp(10);
        tripLine.addView(masjidChip, mc);
        LayoutParams tl = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        tl.topMargin = dp(6);
        prayerBox.addView(tripLine, tl);
        clockText = null;
        ampmText = null;
        dateText = null;
        clockShown = "";
        dateShown = "";
        if (clockOn) {
            // clock and date at the left, weather over prayer at the right; the weather and prayer halves stay tappable
            prayerLine.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            clockBlock = new LinearLayout(getContext());
            clockBlock.setOrientation(VERTICAL);
            clockBlock.setPadding(dp(10), dp(4), dp(6), dp(4));
            clockText = text(46, true, fg);
            clockText.setSingleLine();
            clockText.setIncludeFontPadding(false);
            ampmText = text(17, true, fg);
            ampmText.setSingleLine();
            LinearLayout clockRow = new LinearLayout(getContext());     // digits and AM/PM side by side on one baseline
            clockRow.setOrientation(HORIZONTAL);
            clockRow.setContentDescription("Time");
            clockRow.addView(clockText);
            LayoutParams ap = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            ap.leftMargin = dp(4);
            clockRow.addView(ampmText, ap);
            dateText = text(13, false, dim);
            dateText.setSingleLine();
            clockBlock.addView(clockRow);
            clockBlock.addView(dateText);
            stripDivider = new View(getContext());
            stripDivider.setBackgroundColor((PanelStyle.dim(dark) & 0x00FFFFFF) | 0x44000000);
            rightCol = new LinearLayout(getContext());
            rightCol.setOrientation(VERTICAL);
            rightCol.addView(weatherBox, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
            rightCol.addView(prayerBox, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
            stripBox.addView(clockBlock, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
            LayoutParams dl = new LayoutParams(dp(1), LayoutParams.MATCH_PARENT);
            dl.topMargin = dp(6);
            dl.bottomMargin = dp(6);
            stripBox.addView(stripDivider, dl);
            stripBox.addView(rightCol, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
        } else if (mode == PanelMode.COMPACT) {
            stripBox.addView(prayerBox, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
            stripBox.addView(weatherBox, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        } else {
            // weather and prayer share the width, so a long place name cannot squeeze the prayer time; the place drops to its own line
            stripBox.addView(weatherBox, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
            stripBox.addView(prayerBox, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
        }
        headerBlock.addView(stripBox);
        // a long drive: a break suggestion, tap to search for an R&R. On a wide strip it sits under the weather, as a
        // chip like Find masjid, so the panel doesn't grow; otherwise it is a slim row of its own under the strip
        boolean inStrip = !clockOn && mode != PanelMode.COMPACT;
        breakRow = text(inStrip ? 15 : 16, true, accent);
        if (inStrip) breakRow.setPadding(dp(12), dp(6), dp(12), dp(6));
        else breakRow.setPadding(dp(14), dp(10), dp(14), dp(10));
        breakRow.setBackground(Glass.button(getContext(), dark, false, false, inStrip ? 16 : 14));
        breakRow.setClickable(true);
        breakRow.setContentDescription("Find an R&R nearby in the map app");
        breakRow.setOnClickListener(v -> {
            breakRow.setVisibility(GONE);   // at once, so a second tap can't search again
            if (onSearch != null && !tripNavigating) onSearch.accept("R&R");
            if (onBreakDismissed != null) onBreakDismissed.run();
        });
        if (inStrip) {
            LayoutParams br = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            br.topMargin = dp(6);
            weatherBox.addView(breakRow, br);
        } else {
            LayoutParams br = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            br.topMargin = dp(8);
            headerBlock.addView(breakRow, br);
        }
        bindTrip();

        banners = new LinearLayout(getContext());
        bannersShown = null;   // a new, empty notice area: fill it on the next bind
        banners.setOrientation(VERTICAL);
        headerBlock.addView(banners);

        nowBox = new LinearLayout(getContext());
        nowBox.setOrientation(VERTICAL);
        nowBox.setPadding(0, dp(8), 0, 0);
        title = text(17, true, fg);
        title.setMaxLines(1);
        title.setEllipsize(TextUtils.TruncateAt.END);
        artist = text(13, false, dim);
        artist.setMaxLines(1);
        artist.setEllipsize(TextUtils.TruncateAt.END);
        songRow = new LinearLayout(getContext());
        songRow.setOrientation(HORIZONTAL);
        songRow.setGravity(Gravity.CENTER_VERTICAL);
        coverView = new CoverView(getContext(), dark, Math.round(48 * (mode == PanelMode.COMPACT ? 0.92f : 1f)));
        songRow.addView(coverView);
        LinearLayout words = new LinearLayout(getContext());
        words.setOrientation(VERTICAL);
        words.addView(title);
        words.addView(artist);
        LayoutParams wl = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        wl.leftMargin = dp(10);
        songRow.addView(words, wl);
        nowBox.addView(songRow);

        // second row: shuffle, elapsed, bar with a knob, length, repeat
        progRow = new LinearLayout(getContext());
        progRow.setOrientation(HORIZONTAL);
        progRow.setGravity(Gravity.CENTER_VERTICAL);
        progRow.setPadding(0, dp(6), 0, 0);
        shuffleBtn = icon(Icon.SHUFFLE, "Shuffle", 36, IconView.Style.NORMAL, () -> { if (controls != null) controls.toggleShuffle(); });
        repeatBtn = icon(Icon.REPEAT, "Repeat off", 36, IconView.Style.NORMAL, () -> { if (controls != null) controls.toggleRepeat(); });
        elapsedText = text(12, false, dim);
        durationText = text(12, false, dim);
        mediaBar = new BarView(getContext(), dark, true);
        barBox = new LinearLayout(getContext());
        barBox.setOrientation(HORIZONTAL);
        barBox.setGravity(Gravity.CENTER_VERTICAL);
        barBox.addView(elapsedText);
        LayoutParams barLp = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        barLp.leftMargin = dp(8);
        barLp.rightMargin = dp(8);
        barBox.addView(mediaBar, barLp);
        barBox.addView(durationText);
        progRow.addView(shuffleBtn);
        LayoutParams bb = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        bb.leftMargin = dp(8);
        bb.rightMargin = dp(8);
        progRow.addView(barBox, bb);
        progRow.addView(repeatBtn);
        nowBox.addView(progRow);

        // previous, play or pause, next: at the right end of the song row when there is room, else on a line of their own
        // (placeControls puts them where they belong; for radio they sit under the station card)
        mediaRow = new LinearLayout(getContext());
        mediaRow.setOrientation(HORIZONTAL);
        mediaRow.setGravity(Gravity.CENTER);
        prevBtn = icon(Icon.PREV, "Previous", 44, IconView.Style.NORMAL, () -> { if (controls != null) controls.previous(); });
        mainBtn = icon(Icon.PLAY, "Play", 52, IconView.Style.MAIN, () -> { if (controls != null) { if (now.playing) controls.pause(); else controls.play(); } });
        nextBtn = icon(Icon.NEXT, "Next", 44, IconView.Style.NORMAL, () -> { if (controls != null) controls.next(); });
        mediaRow.addView(prevBtn);
        mediaRow.addView(mainBtn, gapped(6));
        mediaRow.addView(nextBtn, gapped(6));

        headerBlock.addView(nowBox);

        scroll = new ScrollView(getContext());
        scroll.setVerticalScrollBarEnabled(false);
        lyricList = new LinearLayout(getContext());
        lyricList.setOrientation(VERTICAL);
        scroll.addView(lyricList);
        addView(scroll, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));

        bigText = text(26, true, fg);
        bigText.setGravity(Gravity.CENTER);
        addView(bigText, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));

        // radio has no lyrics: the station's picture, name and song info use that space instead
        boolean compact = mode == PanelMode.COMPACT;
        radioBox = new LinearLayout(getContext());
        radioBox.setOrientation(compact ? VERTICAL : HORIZONTAL);
        radioBox.setGravity(Gravity.CENTER);
        radioBox.setPadding(0, dp(8), 0, dp(8));
        radioCover = new CoverView(getContext(), dark, compact ? (scoreOwnRow ? 96 : 120) : 148);   // smaller when the Score chip takes a row
        radioBox.addView(radioCover);
        LinearLayout radioWords = new LinearLayout(getContext());
        radioWords.setOrientation(VERTICAL);
        radioTitle = text(24, true, fg);
        radioTitle.setMaxLines(3);
        radioTitle.setEllipsize(TextUtils.TruncateAt.END);
        radioInfo = text(16, false, dim);
        radioInfo.setMaxLines(4);
        radioInfo.setEllipsize(TextUtils.TruncateAt.END);
        radioInfo.setPadding(0, dp(6), 0, 0);
        radioPlayer = text(13, false, accent);
        radioPlayer.setPadding(0, dp(10), 0, 0);
        if (compact) {
            radioTitle.setGravity(Gravity.CENTER);
            radioInfo.setGravity(Gravity.CENTER);
            radioPlayer.setGravity(Gravity.CENTER);
        }
        radioWords.addView(radioTitle);
        radioWords.addView(radioInfo);
        radioWords.addView(radioPlayer);
        LayoutParams rw = compact ? new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT) : new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        if (compact) rw.topMargin = dp(12); else rw.leftMargin = dp(18);
        radioBox.addView(radioWords, rw);
        // the card and, under it, the player controls (they move here while radio plays)
        radioArea = new LinearLayout(getContext());
        radioArea.setOrientation(VERTICAL);
        radioArea.setGravity(Gravity.CENTER);
        radioArea.addView(radioBox, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        addView(radioArea, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));

        // nothing playing: the prayer table fills the space
        idleBox = new LinearLayout(getContext());
        idleBox.setOrientation(VERTICAL);
        idleTable = new PrayerTableView(getContext(), dark, textSize, mode);
        idleNote = text(15, false, dim);
        idleWeather = text(15, false, dim);
        idleWeather.setPadding(dp(10), dp(14), dp(10), dp(10));
        idleWeather.setBackground(Glass.pressOverlay(getContext(), dark, 12));
        idleWeather.setClickable(true);
        idleWeather.setContentDescription("Open the weather");
        idleWeather.setOnClickListener(v -> { if (onWeather != null) onWeather.run(); });
        idleBox.addView(idleNote);
        idleBox.addView(idleTable);
        idleBox.addView(idleWeather);
        ScrollView idleScroll = new ScrollView(getContext());
        idleScroll.setVerticalScrollBarEnabled(false);
        idleScroll.addView(idleBox);
        idleScroll.setTag("idle");
        addView(idleScroll, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));

        bindTop();
        bindBanners();
        bindNow();
        bindLyricsArea();
        bindScore();
        bindSpeed();
    }

    private void bindSpeed() {
        if (speedChip == null) return;
        android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder(SpeedFormat.text(speedKmh, speedFix));
        int numberEnd = sb.length();
        sb.append(" km/h");
        sb.setSpan(new android.text.style.RelativeSizeSpan(0.68f), numberEnd, sb.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(new android.text.style.ForegroundColorSpan(PanelStyle.dim(dark)), numberEnd, sb.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        speedChip.setText(sb);
    }

    private void bindScore() {
        if (scoreChip == null) return;
        if (score == null || score.grade.isEmpty()) {
            scoreChip.setText("Score  --");
            scoreChip.setTextColor(PanelStyle.dim(dark));
        } else {
            scoreChip.setText("Score  " + score.score);
            scoreChip.setTextColor(PanelStyle.scoreColor(score.score));
        }
    }

    private View idleScroll() { return (View) idleBox.getParent(); }

    // ---- binding ----

    private void bindTop() {
        bindClock();
        bindWeather();
        if (prayer == null) Changed.set(prayerText, "");
        else if (prayer.justStarted) Changed.set(prayerText, "● " + prayer.currentName + " time now");
        else {
            // the countdown drops to its own line when the strip is too narrow for one line, and has no hour part under an hour
            String line = StripText.build(prayer.nextName, Prayer.to12(prayer.nextTime), Prayer.untilNext(prayer));
            if (!Changed.text(prayerText.getText(), line)) { updateStrip(); return; }   // the countdown moves once a minute
            android.text.SpannableString sp = new android.text.SpannableString(line);
            int cut = line.indexOf(' ') + 1;
            sp.setSpan(new android.text.style.ForegroundColorSpan(PanelStyle.fg(dark)), cut, line.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            prayerText.setText(sp);
        }
        updateStrip();
    }

    private String rainLine;

    /**
     * Where the lyrics area (or the idle prayer table) starts, below the song and its buttons, in the panel's own
     * coordinates; 0 before layout or for a radio station, whose buttons sit inside that area.
     */
    int lyricsTop() {
        if (radioArea != null && radioArea.getVisibility() == VISIBLE) return 0;
        for (View v : new View[]{scroll, bigText, idleBox == null ? null : idleScroll()}) if (v != null && v.getVisibility() == VISIBLE && v.getHeight() > 0) return v.getTop();
        return 0;
    }

    /** A rain heads-up shown in place of the place name, or null for the usual line. */
    void setRainLine(String line) {
        if (java.util.Objects.equals(line, rainLine)) return;
        rainLine = line;
        bindWeather();
    }

    /** Temperature and place on one line when they fit, else the place on the line below. */
    private void bindWeather() {
        if (weatherText == null) return;
        if (weather == null) { weatherText.setText(""); return; }
        String temp = weather.emoji + " " + Math.round(weather.tempC) + "°C";
        int room = weatherText.getWidth() - weatherText.getPaddingLeft() - weatherText.getPaddingRight();
        String text = WeatherLine.build(temp, rainLine != null ? rainLine : weather.city, room, s -> weatherText.getPaint().measureText(s));
        if (!text.contentEquals(weatherText.getText())) weatherText.setText(text);
    }

    /** The clock and date: redrawn only when the minute (or the date) changes. */
    private void bindClock() {
        if (clockText == null) return;
        long now = System.currentTimeMillis();
        boolean h24 = ClockText.use24(clockMode, android.text.format.DateFormat.is24HourFormat(getContext()));
        java.util.TimeZone tz = java.util.TimeZone.getDefault();
        String[] t = ClockText.time(now, h24, tz);
        String key = t[0] + "|" + t[1];
        if (!key.equals(clockShown)) {
            clockShown = key;
            clockText.setText(t[0]);
            ampmText.setText(t[1]);
            ampmText.setVisibility(t[1].isEmpty() ? GONE : VISIBLE);
        }
        String date = ClockText.date(now, java.util.Locale.getDefault(), tz);
        if (!date.equals(dateShown)) { dateShown = date; dateText.setText(date); }
    }

    /** The top card: with the clock on it is always there (alone while nothing plays); without it, as before. */
    private void updateStrip() {
        boolean idle = now.pkg == null;
        boolean haveRight = prayer != null || weather != null;
        // nothing playing: the prayer table below has the times, so the strip hides, unless the trip helper has
        // something to show (it lives in the strip)
        boolean trip = tripArrive != null || tripMasjid || tripBreak != null;
        boolean showRight = (!idle || trip) && haveRight;
        if (clockOn) {
            stripBox.setVisibility(VISIBLE);
            rightCol.setVisibility(showRight ? VISIBLE : GONE);
            stripDivider.setVisibility(showRight ? VISIBLE : GONE);
            weatherBox.setVisibility(weather == null ? GONE : VISIBLE);
            prayerBox.setVisibility(prayer == null ? GONE : VISIBLE);
        } else {
            stripBox.setVisibility(showRight ? VISIBLE : GONE);
        }
    }

    /** Shows or hides the clock and picks 12 or 24-hour style; rebuilds the panel only when something changed. */
    void setClock(boolean on, int mode) {
        if (on == clockOn && mode == clockMode) return;
        clockOn = on;
        clockMode = mode;
        build();
    }

    /** Forget the cached map-app lookup (call when the panel comes back to the front: an app may have been installed). */
    void refreshApps() { mapsCached = null; bannersShown = null; }

    private Boolean mapsCached;
    private String bannersShown;

    private void bindBanners() {
        boolean access = MediaFollower.hasMediaAccess(getContext());
        String key = access + "|" + mapsInstalled() + "|" + locationMissing + "|" + (prayer == null) + "|" + offline + "|" + dark;
        if (!Changed.key(bannersShown, key)) return;
        bannersShown = key;
        banners.removeAllViews();
        if (!access) {
            Button b = Glass.textButton(getContext(), "Allow media access (to show lyrics)", dark,
                    () -> Intents.safeStart(getContext(), new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"), "notification access"));
            LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(8);
            banners.addView(b, lp);
        }
        if (!mapsInstalled()) {
            TextView t = text(14, false, PanelStyle.accent(dark));
            t.setText("No map app found. Install one, or choose it in Settings.");
            banners.addView(t);
        }
        if (locationMissing) {
            TextView t = text(13, false, PanelStyle.dim(dark));
            t.setText("Location unavailable" + (prayer == null ? "" : " — showing the last known place"));
            banners.addView(t);
        }
        if (offline) {
            TextView t = text(13, false, PanelStyle.dim(dark));
            t.setText("Offline — showing saved data");
            banners.addView(t);
        }
    }

    /** The installed Android Auto bridge app (AutoKit, Xlink, ZLink) as {package, label}, or null. */
    private String[] androidAutoApp() {
        android.content.pm.PackageManager pm = getContext().getPackageManager();
        Intent launcher = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        java.util.List<String[]> apps = new java.util.ArrayList<>();
        for (android.content.pm.ResolveInfo r : pm.queryIntentActivities(launcher, 0))
            apps.add(new String[]{r.activityInfo.packageName, String.valueOf(r.loadLabel(pm))});
        return AndroidAutoApp.pick(apps);
    }

    /** Opens Android Auto full screen: the window helper leaves the split first; without it the unit may give it the panel's half. */
    private void openAndroidAuto(String pkg) {
        SplitHelperService helper = SplitHelperService.get();
        if (helper != null) { helper.openFullScreen(pkg); return; }
        Intent i = getContext().getPackageManager().getLaunchIntentForPackage(pkg);
        if (i == null) { Spike.log("android auto: cannot open " + pkg); return; }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Spike.log("android auto: no window helper, so " + pkg + " may open in the panel's half");
        Intents.safeStart(getContext(), i, "Android Auto");
    }

    /** One tap to the map app: beside the panel when the screen is split, full-screen when the split did not start. */
    void openMaps() { openMaps(true); }

    /** explain is true for a tap on the button; the automatic start passes false. The ratio is applied by the window helper when it is on. */
    void openMaps(boolean explain) {
        String pkg = MapAppRepo.selected(getContext());
        Intent i = pkg == null ? null : getContext().getPackageManager().getLaunchIntentForPackage(pkg);
        if (i == null) return;
        i.addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT);
        Spike.log("launch: the panel opens the map app " + pkg);
        Intents.safeStart(getContext(), i, MapAppRepo.label(getContext(), pkg));
        // The system splits the screen 50:50: the window helper moves the divider to the user's ratio
        SplitHelperService helper = SplitHelperService.get();
        if (helper != null) helper.applyRatioWhenSplit();
        else Spike.log("ratio not applied: the window helper is off");
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (headerScroll != null) headerScroll.setMaxHeightPx(PanelStyle.headerMaxPx(h));
    }

    boolean mapsInstalled() {
        if (mapsCached == null) mapsCached = MapAppRepo.selected(getContext()) != null;
        return mapsCached;
    }

    private android.graphics.Bitmap accentCover;   // the cover the accent was last taken from

    /** The accent drawn right now (the cover's colour made readable, or the default green). */
    int accent() { return PanelStyle.accent(dark); }

    /** Takes the accent from the cover when the cover changes, and recolours what is already drawn. */
    private void updateAccent(android.graphics.Bitmap cover) {
        if (cover == accentCover) return;
        accentCover = cover;
        int dominant = 0;
        if (cover != null && !cover.isRecycled()) {
            android.graphics.Bitmap small = android.graphics.Bitmap.createScaledBitmap(cover, 32, 32, true);
            int[] px = new int[32 * 32];
            small.getPixels(px, 0, 32, 0, 0, 32, 32);
            dominant = Accent.dominant(px);
        }
        PanelStyle.setCoverAccent(dominant);
        int a = accent();
        for (TextView t : new TextView[]{prayerText, masjidChip, breakRow, radioPlayer}) if (t != null) t.setTextColor(a);
        for (IconView v : new IconView[]{mainBtn, shuffleBtn, repeatBtn, prevBtn, nextBtn}) if (v != null) v.refresh();
        if (mediaBar != null) mediaBar.invalidate();
    }

    private void bindNow() {
        boolean idle = now.pkg == null;
        updateAccent(idle ? null : now.cover);
        coverView.setCover(now.cover);
        coverView.setVisibility(idle ? GONE : VISIBLE);
        mainBtn.setIcon(now.playing ? Icon.PAUSE : Icon.PLAY);
        mainBtn.setContentDescription(now.playing ? "Pause" : "Play");
        boolean radio = !idle && ControlsPolicy.isRadio(now.pkg);
        boolean showShuffle = !idle && !radio && now.shuffleAvailable;
        boolean showRepeat = !idle && !radio && now.repeatAvailable;
        boolean showProgress = !idle && ControlsPolicy.showProgress(now.pkg, now.durationMs);
        shuffleBtn.setVisibility(showShuffle ? VISIBLE : GONE);
        repeatBtn.setVisibility(showRepeat ? VISIBLE : GONE);
        repeatBtn.setIcon(now.repeatMode == android.support.v4.media.session.PlaybackStateCompat.REPEAT_MODE_ONE ? Icon.REPEAT_ONE : Icon.REPEAT);
        repeatBtn.setStyle(RepeatMode.isOn(now.repeatMode) ? IconView.Style.ON : IconView.Style.NORMAL);
        repeatBtn.setContentDescription(RepeatMode.label(now.repeatMode));
        shuffleBtn.setStyle(now.shuffleOn ? IconView.Style.ON : IconView.Style.NORMAL);
        shuffleBtn.setContentDescription(now.shuffleOn ? "Shuffle on" : "Shuffle off");
        mediaRow.setVisibility(idle ? GONE : VISIBLE);
        // the bar keeps its room (INVISIBLE) when only shuffle or repeat is offered, so those stay at the two ends
        progRow.setVisibility(showShuffle || showRepeat || showProgress ? VISIBLE : GONE);
        mediaBar.setSeekable(now.seekable && showProgress, this::onSeek);
        barBox.setVisibility(showProgress ? VISIBLE : INVISIBLE);
        if (idle) {
            title.setText("Nothing playing");
            artist.setText("");
        } else {
            title.setText(now.title.isEmpty() ? now.playerLabel : now.title);
            artist.setText(now.artist);
        }
        artist.setVisibility(artist.getText().length() == 0 ? GONE : VISIBLE);
        placeControls(radio);
        songRow.setVisibility(radio ? GONE : VISIBLE);
        if (radio) {
            radioCover.setCover(now.cover);
            radioTitle.setText(now.title.isEmpty() ? now.playerLabel : now.title);
            radioInfo.setText(now.artist);
            radioInfo.setVisibility(now.artist.isEmpty() ? GONE : VISIBLE);
            radioPlayer.setText(now.playerLabel + " · live");
        }
        bindProgress();
    }

    /** Where the previous, play and next buttons live: under the station card for radio, at the right of the song row when it is wide enough, else on their own line. */
    private void placeControls(boolean radio) {
        boolean beside = MediaLayout.buttonsBesideSong(getResources().getConfiguration().screenWidthDp);
        ViewGroup want = radio ? radioArea : beside ? songRow : nowBox;
        if (mediaRow.getParent() == want) return;
        if (mediaRow.getParent() != null) ((ViewGroup) mediaRow.getParent()).removeView(mediaRow);
        LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        if (radio) { lp.width = LayoutParams.MATCH_PARENT; lp.topMargin = dp(16); radioArea.addView(mediaRow, lp); }
        else if (beside) { lp.leftMargin = dp(6); songRow.addView(mediaRow, lp); }
        else { lp.width = LayoutParams.MATCH_PARENT; lp.topMargin = dp(6); nowBox.addView(mediaRow, 1, lp); }
    }

    /** The song's bar moves between updates: the position we were told plus the time since, while it plays. */
    private void bindProgress() {
        if (progRow.getVisibility() != VISIBLE || barBox.getVisibility() != VISIBLE) return;
        if (mediaBar.isDragging()) return;                      // the finger owns the bar while it is down
        long nowMs = SystemClock.elapsedRealtime();
        long pos = MediaProgress.extrapolate(now.positionMs, nowReceivedAt, nowMs, now.playing, now.durationMs);
        if (held) {
            // just released: keep the dragged spot until the player reports it (or a couple of seconds pass)
            if (SeekRule.holdDragged(releasedAt, nowMs) && !SeekRule.caughtUp(heldMs, pos)) pos = heldMs;
            else held = false;
        }
        mediaBar.setFraction(MediaProgress.fraction(pos, now.durationMs));
        Changed.set(elapsedText, MediaProgress.format(pos));
        Changed.set(durationText, MediaProgress.format(now.durationMs));
    }

    /** A drag on the song's bar: the bar and the elapsed time follow the finger, and the player seeks on release. */
    private void onSeek(float fraction, boolean done) {
        long ms = SeekRule.positionMs(fraction, now.durationMs);
        elapsedText.setText(MediaProgress.format(ms));
        if (!done) return;
        held = true;
        heldMs = ms;
        releasedAt = SystemClock.elapsedRealtime();
        if (controls != null) controls.seekTo(ms);
    }

    /**
     * Swipe to change track. Every touch is watched, and buttons, scrolling and the bar work as before. A touch that
     * starts on plain text (the song, the radio card) is not taken by any child, and Android only sends the rest of a
     * touch to a view that took its start: so onTouchEvent below takes it, or the end of the swipe would never arrive.
     */
    @Override
    public boolean dispatchTouchEvent(MotionEvent e) {
        watchHold(e);
        if (swipeEnabled && controls != null && now.pkg != null) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    swipeTracking = inSwipeArea(e.getX(), e.getY());
                    downX = e.getX(); downY = e.getY(); downAt = e.getEventTime();
                    break;
                case MotionEvent.ACTION_POINTER_DOWN:
                    swipeTracking = false;                      // a second finger is a pinch or a mistake, not a swipe
                    break;
                case MotionEvent.ACTION_UP:
                    if (swipeTracking) {
                        int r = SwipeRule.classify(e.getX() - downX, e.getY() - downY, e.getEventTime() - downAt, getResources().getDisplayMetrics().density);
                        if (Math.abs(e.getX() - downX) > 60) Spike.log("swipe: dx " + Math.round(e.getX() - downX) + " dy " + Math.round(e.getY() - downY) + " in " + (e.getEventTime() - downAt) + " ms -> " + (r == SwipeRule.NEXT ? "next" : r == SwipeRule.PREVIOUS ? "previous" : "nothing"));
                        if (r == SwipeRule.NEXT) controls.next();
                        else if (r == SwipeRule.PREVIOUS) controls.previous();
                    }
                    swipeTracking = false;
                    break;
                case MotionEvent.ACTION_CANCEL:
                    swipeTracking = false;
                    break;
                default:
                    break;
            }
        }
        return super.dispatchTouchEvent(e);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) { return swipeTracking || super.onTouchEvent(e); }

    /**
     * Holding the song (or the radio card) still for a second pins it. Any movement, a second finger or lifting the
     * finger cancels the hold, so a swipe or a scroll never pins anything (see HoldRule).
     */
    private void watchHold(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                removeCallbacks(holdFired);
                if (controls != null && now.pkg != null && inHoldArea(e.getX(), e.getY())) {
                    holdX = e.getX(); holdY = e.getY();
                    postDelayed(holdFired, HoldRule.MS);
                }
                break;
            case MotionEvent.ACTION_MOVE:
                if (HoldRule.moved(e.getX() - holdX, e.getY() - holdY, getResources().getDisplayMetrics().density)) removeCallbacks(holdFired);
                break;
            default:   // up, cancel, a second finger
                if (e.getActionMasked() != MotionEvent.ACTION_POINTER_UP) removeCallbacks(holdFired);
                break;
        }
    }

    private float holdX, holdY;

    private final Runnable holdFired = () -> {
        swipeTracking = false;   // the finger stayed still: this touch was a hold, not a swipe
        Spike.log("pins: the song was held");
        if (controls != null) controls.pinNowPlaying();
    };

    /** On the song row or the radio card, where they are showing. */
    private boolean inHoldArea(float x, float y) {
        for (View v : new View[]{songRow, radioBox}) {
            if (v == null || !v.isShown()) continue;
            android.graphics.Rect r = new android.graphics.Rect();
            v.getDrawingRect(r);
            offsetDescendantRectToMyCoords(v, r);
            if (r.contains((int) x, (int) y)) return true;
        }
        return false;
    }

    /** The song area (or the radio card) and everything below it, but not the song's own bar or any top button. */
    private boolean inSwipeArea(float x, float y) {
        View top = ControlsPolicy.isRadio(now.pkg) ? radioArea : songRow;
        if (top == null || top.getVisibility() != VISIBLE) return false;
        android.graphics.Rect r = new android.graphics.Rect(0, 0, top.getWidth(), top.getHeight());
        try { offsetDescendantRectToMyCoords(top, r); } catch (IllegalArgumentException ex) { return false; }
        if (y < r.top) return false;
        if (progRow.getVisibility() == VISIBLE && mediaBar.isSeekable()) {
            android.graphics.Rect b = new android.graphics.Rect(0, 0, mediaBar.getWidth(), mediaBar.getHeight());
            try { offsetDescendantRectToMyCoords(mediaBar, b); } catch (IllegalArgumentException ex) { return true; }
            if (b.contains(Math.round(x), Math.round(y))) return false;
        }
        return true;
    }

    void setSwipeEnabled(boolean on) { swipeEnabled = on; }

    /** Decides what fills the space under the controls: lyrics, the song large, or the prayer table when nothing plays. */
    private void bindLyricsArea() {
        boolean idle = now.pkg == null;
        updateStrip();
        boolean radio = !idle && ControlsPolicy.isRadio(now.pkg);
        radioArea.setVisibility(radio ? VISIBLE : GONE);
        if (radio) {
            scroll.setVisibility(GONE);
            bigText.setVisibility(GONE);
            idleScroll().setVisibility(GONE);
            nowBox.setVisibility(GONE);   // its only content, the controls, sits under the station card now
            return;
        }
        boolean haveLyrics = !idle && !now.lyricsLoading && now.lyrics != null;
        scroll.setVisibility(haveLyrics ? VISIBLE : GONE);
        bigText.setVisibility(!idle && !haveLyrics ? VISIBLE : GONE);
        idleScroll().setVisibility(idle ? VISIBLE : GONE);
        nowBox.setVisibility(VISIBLE);
        applySky(idle);
        if (idle) {
            title.setVisibility(VISIBLE);
            bindIdle();
            return;
        }
        if (!haveLyrics) {
            // no lyrics (yet): the song stays up top with its cover, and the space says what is going on
            title.setVisibility(VISIBLE);
            artist.setVisibility(artist.getText().length() == 0 ? GONE : VISIBLE);
            bigText.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp(24));
            Changed.set(bigText, now.lyricsLoading ? "Finding lyrics…" : "No lyrics for this track");
            return;
        }
        title.setVisibility(VISIBLE);
        artist.setVisibility(artist.getText().length() == 0 ? GONE : VISIBLE);
        if (now.lyrics != shownLyrics) rebuildLines();
        int idx = now.lyrics.lastNonEmptyAtOrBefore(now.line);
        light(idx, idx < 0);
    }

    /** Nothing playing: the backdrop takes the look of the current prayer. Otherwise the usual night blue. Swapped only when it changes. */
    private void applySky(boolean idle) {
        String name = "";
        if (idle && prayer != null) {
            java.util.Calendar c = java.util.Calendar.getInstance();
            name = PrayerSky.skyName(prayer.currentName, prayer.syuruk, c.get(java.util.Calendar.HOUR_OF_DAY) * 60 + c.get(java.util.Calendar.MINUTE));
        }
        if (!skyShown.isEmpty()) return;
        skyShown = "flat";   // the panel's background is one flat colour now; the prayer sky is no longer drawn here
        setBackground(new android.graphics.drawable.ColorDrawable(Palette.bg(dark)));
    }

    private void bindIdle() {
        if (prayer == null) {
            idleNote.setVisibility(VISIBLE);
            Changed.set(idleNote, "Prayer times appear once the unit is online and has a location.");
            idleTable.setVisibility(GONE);
        } else {
            idleNote.setVisibility(GONE);
            idleTable.setVisibility(VISIBLE);
            idleTable.bind(prayer, System.currentTimeMillis());
        }
        Changed.set(idleWeather, weather == null ? "" : weather.emoji + " " + Math.round(weather.tempC) + "°C  " + weather.city + "  ·  forecast");
        idleWeather.setVisibility(weather == null ? GONE : VISIBLE);
    }

    private void rebuildLines() {
        lyricList.removeAllViews();
        lineViews.clear();
        shownLyrics = now.lyrics;
        litLine = -2;
        header = lyricText(20, true, PanelStyle.fg(dark));
        header.setText(now.title + (now.artist.isEmpty() ? "" : "\n" + now.artist));
        header.setPadding(0, dp(8), 0, dp(16));
        lyricList.addView(header);
        for (String l : now.lyrics.lines) {
            TextView t = lyricText(18, false, PanelStyle.dim(dark));
            t.setText(l.isEmpty() ? " " : l);
            t.setPadding(0, dp(6), 0, dp(6));
            lyricList.addView(t);
            lineViews.add(t);
        }
        // room at the end so the last line can be centred too
        View pad = new View(getContext());
        lyricList.addView(pad, new LayoutParams(1, dp(160)));
    }

    /** Lights one line (or the header while the song has not reached its first line) and scrolls to it, only when it changed. */
    private void light(int idx, boolean headerLit) {
        int key = headerLit ? -1 : idx;
        if (key == litLine) return;
        litLine = key;
        int fg = PanelStyle.fg(dark), dim = PanelStyle.dim(dark);
        header.setAlpha(headerLit ? 1f : 0.5f);
        for (int i = 0; i < lineViews.size(); i++) {
            TextView t = lineViews.get(i);
            boolean lit = !headerLit && i == idx;
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, lyricSp(lit ? 26 : 18));
            t.setTypeface(Typeface.DEFAULT, lit ? Typeface.BOLD : Typeface.NORMAL);
            t.setTextColor(lit ? fg : dim);
        }
        final View target = headerLit || idx < 0 ? header : lineViews.get(idx);
        scroll.post(() -> scroll.smoothScrollTo(0, Math.max(0, target.getTop() - (scroll.getHeight() - target.getHeight()) / 2)));
    }
}
