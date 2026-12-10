# Android Auto-style Redesign Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Restyle the Glass Panel into dark and light Android Auto-style cards with a bottom bar, a simpler way to choose music, and a VRadio view that fits.

**Architecture:** Change the existing screens in place, in five stages. `PanelActivity` keeps laying screens (views) over `PanelView`; a new `BottomBar` sits under that area. Colours come from one new `Palette` class, the accent from the cover art via a new `Accent` class. Pure decisions go in small, tested classes; views are verified by building and by the owner on the unit.

**Tech Stack:** Java 17, Android SDK 34 (min 31), views built in code, JUnit 4.

**Spec:** `docs/superpowers/specs/2026-12-10-android-auto-redesign-design.md`. Visual reference: `docs/superpowers/specs/2026-12-10-android-auto-redesign-mockup.html` (open in a browser; CSS variables hold every colour).

## Global Constraints

- minSdk 31, targetSdk 33, compileSdk 34, `applicationId com.glass.headunit`, Java 17. No new permissions.
- Screens stay built in code. No layout XML, no Compose.
- No change to drive recording, Home Assistant messages, auto-play, the split-screen layout or the window helper, or lyrics fetching.
- The text size setting (small, medium, large) and both panel widths (`PanelMode.COMPACT` under 400 dp, `REGULAR`) must keep working.
- Theme choices stay `0 Unit, 1 Light, 2 Dark, 3 Auto` (`Settings.theme()`, today's "Sun" is `3`).
- Palette values are exactly the spec's (see Task 1). Cards use 22 dp corners.
- Code comments are plain English, in the style of the existing files. One class per file.
- Work on branch `redesign`. Commit after every task with the trailer `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>`. Do not push, tag or publish unless the owner asks.
- Build environment (this container): `export JAVA_HOME=/opt/tc/jdk17 ANDROID_HOME=/opt/tc/sdk GRADLE_USER_HOME=/opt/tc/gradle`, and `echo "sdk.dir=$ANDROID_HOME" > local.properties` (git-ignored). Tests: `./gradlew --no-daemon :headunit:testDebugUnitTest`. Signed APK: `./gradlew --no-daemon :headunit:assembleRelease` (uses `headunit/keystore/`, git-ignored). Output: `headunit/build/outputs/apk/release/headunit-release.apk`.
- Stage checkpoint (the last step of Tasks 4, 8, 11, 14 and 16): all tests pass, build `assembleRelease`, copy the APK to `/root/workspace/GlassSidePanel-<stage>-redesign.apk`, tell the owner what to look at, and wait for the owner before the next stage.

## Review Focus

- A cover with no art, a grey, black or white cover, or a tiny one: the accent falls back to the default green and every control stays readable (Task 2).
- Light theme contrast: body text, dim text and the accent on cards stay readable (Tasks 1 and 2).
- A narrow COMPACT panel: five tabs fit, labels hide before they clip, each tab stays at least 48 dp wide (Task 5).
- Auto theme exactly at the Syuruk and Maghrib minute, and when those times are not known yet (Task 4).
- The player's app was uninstalled or has no launch screen: the app chip is hidden and nothing crashes. VRadio with no pinned stations: no chips (Tasks 12 and 14).
- A short panel (a split about 520 dp tall) with the bottom bar added: controls must not be pushed out of view. Checked by the owner at the Stage 2 checkpoint, since it needs a real split.

---

## Stage 1: Palette, accent and Auto theme

### Task 1: Palette

**Files:**
- Create: `headunit/src/main/java/com/glass/headunit/Palette.java`
- Create: `headunit/src/test/java/com/glass/headunit/PaletteTest.java`
- Modify: `PanelStyle.java` (`bg`, `fg`, `dim` now return `Palette` values); `PanelStyleTest.java` if it asserts the old navy values.

**Interfaces:**
- Produces: `final class Palette` with `static int bg(boolean dark)`, `card`, `raised`, `track`, `line`, `text`, `dim` (each `(boolean dark) -> int`, ARGB) and `static double contrast(int argbA, int argbB)` (WCAG contrast ratio, 1 to 21).
- Values. Dark: bg `0xFF131314`, card `0xFF1F2023`, raised `0xFF2C2D30`, track `0xFF3C4043`, line `0xFF26272A`, text `0xFFE8EAED`, dim `0xFF9AA0A6`. Light: bg `0xFFF1F3F4`, card `0xFFFFFFFF`, raised `0xFFE8EAED`, track `0xFFD5D9DE`, line `0xFFE3E6EA`, text `0xFF202124`, dim `0xFF5F6368`.

- [ ] **Step 1: Create branch** `git checkout -b redesign`.
- [ ] **Step 2: Write `PaletteTest`:** `darkValuesMatchTheSpec`, `lightValuesMatchTheSpec` (assert every value above), `textIsReadableOnBackgroundAndCard` (`contrast(text, bg)` and `contrast(text, card)` at least 4.5 for dark and light), `dimTextIsReadableOnCards` (`contrast(dim, card)` at least 4.5 both themes), `contrastOfBlackAndWhiteIs21` (`contrast(0xFF000000, 0xFFFFFFFF)` within 0.01 of 21).
- [ ] **Step 3: Run** `./gradlew --no-daemon :headunit:testDebugUnitTest --tests 'com.glass.headunit.PaletteTest'`. Expected: FAIL, `Palette` missing.
- [ ] **Step 4: Implement `Palette`** (constants above; contrast uses the WCAG relative-luminance formula). Make `PanelStyle.bg/fg/dim` delegate (`fg` is `Palette.text`).
- [ ] **Step 5: Run the whole suite.** Expected: PASS (fix any `PanelStyleTest` assertion that pinned the old navy colours).
- [ ] **Step 6: Commit** `git add -A && git commit -m "Palette: Android Auto-style dark and light colours"`.

### Task 2: Accent from the cover

**Files:**
- Create: `Accent.java`, `AccentTest.java`

**Interfaces:**
- Produces: `final class Accent` with
  - `static int dominant(int[] argbPixels)`: the most common coarse colour among pixels that are opaque (alpha 128 or more), have saturation of 0.20 or more and value between 0.15 and 0.95. Returns `0` if there is none, or if usable pixels are under 5% of all pixels.
  - `static int forTheme(int dominantArgb, boolean dark)`: the accent to use. `0` gives `PanelStyle.ACCENT_DARK` or `ACCENT_LIGHT`. Otherwise keeps the hue and saturation, and for dark raises HSL lightness to at least 0.70, for light lowers it to at most 0.38.
  - `static int onAccent(int accentArgb)`: `0xFF000000` or `0xFFFFFFFF`, whichever has more contrast with the accent.

- [ ] **Step 1: Write `AccentTest`:** `noPixelsGivesNone` (empty array and all-grey array both return 0); `ignoresBlackWhiteAndTransparent`; `picksTheCommonColour` (80% tan `0xFFC9A27E`, 20% blue: result is tan-ish, hue within 10 degrees of tan); `darkThemeAccentIsLight` (HSL lightness of `forTheme(tan, true)` at least 0.70); `lightThemeAccentIsDark` (at most 0.38); `accentReadableAgainstCards` (`Palette.contrast(forTheme(c, dark), Palette.card(dark))` at least 3.0 for tan, pink `0xFFFF6A88` and blue `0xFF4A90D9`, both themes); `noCoverFallsBackToTheDefaults`; `onAccentHasContrast` (at least 4.5 for each of those accents).
- [ ] **Step 2: Run the test class.** Expected: FAIL.
- [ ] **Step 3: Implement `Accent`** (quantise to 4 bits per channel for the vote; HSL conversion helper private).
- [ ] **Step 4: Run the whole suite.** Expected: PASS.
- [ ] **Step 5: Commit** `"Accent: a colour taken from the cover, made readable in both themes"`.

### Task 3: Use the palette and the accent in the views

**Files:**
- Modify: `PanelView.java` (flat background, cover accent), `PanelStyle.java`, `Glass.java`, `IconView.java`, `PanelActivity.java` (window background).

**Interfaces:**
- Consumes: `Palette`, `Accent.dominant`, `Accent.forTheme`, `Accent.onAccent` (Tasks 1, 2).
- Produces: `static int PanelStyle.accent(boolean dark, int coverAccent)` (returns `coverAccent` if it is non-zero, else `accent(dark)`). `PanelView` keeps a field `int accent` that every accent use (play button, progress fill, active states, prayer text) reads, set when the cover changes.

- [ ] **Step 1: In `PanelView.showNowPlaying`,** when `now.cover` changes, sample it (scale to at most 32 x 32, read pixels with `getPixels`), compute `Accent.forTheme(Accent.dominant(pixels), dark)`, and call a private `applyAccent(int)` that recolours the existing accent-using views without a full rebuild.
- [ ] **Step 2: Replace the prayer-time sky background** (`GlassBackground` with `PrayerSky`, around `PanelView.java:1037-1041`) with `new ColorDrawable(Palette.bg(dark))`. Keep the `PrayerSky` and `GlassBackground` classes (other code and the demo mode still refer to them). Set the window background in `PanelActivity.applyStyle` from `Palette.bg(dark)`.
- [ ] **Step 3: Make `Glass.button` fills** use `Palette.card` / `Palette.raised` / `Palette.track` and the current accent for "accent" buttons, so existing buttons already look right in both themes.
- [ ] **Step 4: Run the whole suite and `assembleDebug`.** Expected: PASS and BUILD SUCCESSFUL.
- [ ] **Step 5: Commit** `"Panel uses the new palette and a cover-art accent"`.

### Task 4: Auto theme, default for new installs

**Files:**
- Create: `ThemeDefault.java`, `ThemeDefaultTest.java`
- Modify: `Settings.java` (`theme()`), `SettingsPages.java` (segment labels near line 136), `PanelStyleTest.java`

**Interfaces:**
- Produces: `static int ThemeDefault.initial(boolean wizardDone)`: `3` when the wizard has not been done (a new install), else `0`. `Settings.theme()` returns the stored value if one exists, else `ThemeDefault.initial(wizardDone())`.

- [ ] **Step 1: Write tests.** `ThemeDefaultTest`: `newInstallsGetAuto` (initial(false) is 3), `existingInstallsKeepUnit` (initial(true) is 0). `PanelStyleTest` additions for theme 3, with sun times Syuruk 417 and Maghrib 1139 (minutes): `autoIsLightAtSyuruk` (nowMin 417, `isDark` false), `autoIsDarkAtMaghrib` (nowMin 1139, true), `autoIsDarkJustBeforeSyuruk` (416, true), `autoFollowsTheUnitWithoutTimes` (syuruk and maghrib `-1`: result equals the `systemNight` argument for both true and false).
- [ ] **Step 2: Run these test classes.** Expected: `ThemeDefaultTest` FAIL (class missing); the `PanelStyleTest` additions PASS (logic exists; they pin it).
- [ ] **Step 3: Implement** `ThemeDefault` and the `Settings.theme()` change. Rename the fourth segment label from "Sun" to "Auto" in `SettingsPages` and add the line "Auto: light from sunrise to Maghrib, by the car's prayer times" under the theme control.
- [ ] **Step 4: Run the whole suite.** Expected: PASS.
- [ ] **Step 5: Commit** `"Theme: Sun becomes Auto, the default for new installs"`.
- [ ] **Step 6: Stage 1 checkpoint** (see Global Constraints). Tell the owner to check both themes on every existing screen and a few covers.

---

## Stage 2: Bottom bar and tabs

### Task 5: Tab model and bar fit

**Files:**
- Create: `Tab.java`, `Screen.java` (enums), `TabPolicy.java`, `BottomBarFit.java`, `TabPolicyTest.java`, `BottomBarFitTest.java`

**Interfaces:**
- Produces: `enum Tab { MUSIC, DRIVE, PRAYER, WEATHER, APPS }`; `enum Screen { MAIN, PICKER, DRIVE, PRAYER, WEATHER, APPS, SETTINGS }`; `TabPolicy.tabFor(Screen) -> Tab` (MAIN and PICKER give MUSIC, SETTINGS gives APPS, the rest map to their own tab); `TabPolicy.screenFor(Tab) -> Screen` (MUSIC gives MAIN). `BottomBarFit.tabWidthDp(int panelWidthDp) -> int` is `panelWidthDp / 5`; `BottomBarFit.labelsFit(int panelWidthDp) -> boolean` is true when `tabWidthDp >= 56`.

- [ ] **Step 1: Write tests.** `TabPolicyTest`: every `Screen` maps to the expected `Tab` (table above); `screenFor(tabFor(s))` round-trips for DRIVE, PRAYER, WEATHER, APPS and MAIN. `BottomBarFitTest`: `labelsFitFrom280dp` (`labelsFit(280)` true, `labelsFit(270)` false); `tabsNeverNarrowerThan48dpFrom240dp` (`tabWidthDp(240)` is at least 48, tested for 240 to 800 step 20).
- [ ] **Step 2: Run both classes.** Expected: FAIL.
- [ ] **Step 3: Implement** the enums and the two policy classes.
- [ ] **Step 4: Run the whole suite.** Expected: PASS.
- [ ] **Step 5: Commit** `"Tabs: which screen belongs to which tab, and when labels fit"`.

### Task 6: The bottom bar view, and navigation

**Files:**
- Create: `BottomBar.java`
- Modify: `Icon.java` (add `MOON`), `Icons.java` (draw it), `PanelActivity.java`

**Interfaces:**
- Consumes: `Tab`, `Screen`, `TabPolicy`, `BottomBarFit` (Task 5); `Palette`; `Icon.NOTE` (Music), `Icon.GAUGE` (Drive), `Icon.MOON` (Prayer, new), `Icon.SUN` (Weather), `Icon.APPS` (Apps).
- Produces: `final class BottomBar extends LinearLayout` with constructor `BottomBar(Context, boolean dark, int accent, int panelWidthDp, java.util.function.Consumer<Tab> onTab)`, `void setActive(Tab)`, `void setStyle(boolean dark, int accent)`. In `PanelActivity`: `private void navigate(Screen)` hides every overlay and shows the target; all `show*`/`hide*` methods call `bar.setActive(TabPolicy.tabFor(...))`, and closing an overlay (Back) makes MAIN active.

- [ ] **Step 1: Implement `BottomBar`:** 68 dp tall, `Palette.card` fill (light: soft top shadow), five equal tabs of icon plus label, the active tab on a pill filled with the accent at about 30% over the card with accent text; labels hidden (kept as content descriptions) when `!BottomBarFit.labelsFit(panelWidthDp)`.
- [ ] **Step 2: Add `Icon.MOON`** drawn as a crescent in `Icons`, like the other shape-drawn icons.
- [ ] **Step 3: Restructure `PanelActivity.onCreate`:** the activity's content becomes a vertical `LinearLayout`: the existing `root` `FrameLayout` (panel and overlays) with weight 1, then the `BottomBar`. Every overlay keeps being added to `root`. `onTab(Tab t)` calls `navigate(TabPolicy.screenFor(t))`. Pressing the active tab again returns to MAIN's top (hides overlays). Restyle the bar in `applyStyle`.
- [ ] **Step 4: Run the whole suite and `assembleDebug`.** Expected: PASS and BUILD SUCCESSFUL.
- [ ] **Step 5: Commit** `"Bottom bar with five tabs"`.

### Task 7: Move the old top-row shortcuts

**Files:**
- Create: `ShortcutTiles.java`, `ShortcutTilesTest.java`
- Modify: `PanelView.java` (remove the icon buttons), `PanelActivity.java`, `AppsGrid.java`, `PrayerScreen.java`, `SettingsPages.java`

**Interfaces:**
- Produces: `enum ShortcutTiles.Id { MAP, ANDROID_AUTO, SETTINGS }` and `static java.util.List<Id> ShortcutTiles.front(boolean hasMap, boolean hasAndroidAuto)` (MAP then ANDROID_AUTO, each only if present) and `static java.util.List<Id> ShortcutTiles.back()` (just SETTINGS). `AppsGrid.setShortcuts(Runnable openMap, Runnable openAndroidAuto, Runnable openSettings)`; the grid shows the front tiles first, every launchable app, then the back tile. `PanelView.openMapApp()` and `PanelView.openAndroidAutoApp()` (package-private; the existing `openMaps` and `openAndroidAuto`), `boolean PanelView.hasAndroidAuto()`. `PrayerScreen` gets a `java.util.function.Consumer<String> onSearch` parameter and shows the "Find masjid" button (moved from `PanelView.masjidChip`).

- [ ] **Step 1: Write `ShortcutTilesTest`:** `bothPresent` (front is [MAP, ANDROID_AUTO]), `onlyMap`, `neither` (front is empty), `settingsIsAlwaysLast` (`back()` is [SETTINGS]).
- [ ] **Step 2: Run it.** Expected: FAIL.
- [ ] **Step 3: Implement `ShortcutTiles`; wire `AppsGrid.setShortcuts`** and call it from `PanelActivity.showApps`.
- [ ] **Step 4: Remove from `PanelView.build()`** the player, settings, apps, map and Android Auto round buttons and the `TopRowFit` use for them (keep the speed and Score chip, finished in Task 9). Delete `PanelView.setOnSettings/setOnApps` and their callers; keep `setOnPlayer` (Task 12 reuses it for the cover tap). Remove the `homeLauncher ? showApps : null` gating: the Apps tab always shows the apps grid. Move the masjid button into `PrayerScreen`; the trip line under the prayer strip keeps only the "arrive" text.
- [ ] **Step 5: Run the whole suite and `assembleDebug`.** Expected: PASS and BUILD SUCCESSFUL.
- [ ] **Step 6: Commit** `"Map, Android Auto and Settings move into the Apps tab; masjid search moves to Prayer"`.

### Task 8: Hide the bubbles while the panel is in front

**Files:**
- Create: `PanelFront.java`, `BubblePolicy.java`, `BubblePolicyTest.java`
- Modify: `PanelActivity.java` (`onStart`, `onStop`), `BubbleService.java`

**Interfaces:**
- Produces: `PanelFront` with `static volatile boolean visible`, `static void set(boolean)`, `static void addListener(Runnable)`, `static void removeListener(Runnable)`; `static boolean BubblePolicy.showMediaAndApps(boolean panelFront)` returns `!panelFront`. The back bubble is not affected by this.

- [ ] **Step 1: Write `BubblePolicyTest`:** `hiddenWhilePanelInFront` (true gives false), `shownOverOtherApps` (false gives true).
- [ ] **Step 2: Run it.** Expected: FAIL.
- [ ] **Step 3: Implement the two classes.** `PanelActivity.onStart` calls `PanelFront.set(true)`, `onStop` calls `PanelFront.set(false)` (skip both in demo mode). `BubbleService` registers a listener on create (removes it on destroy) that re-runs its existing `sync()`, and `sync()` hides the media and apps bubbles when `!BubblePolicy.showMediaAndApps(PanelFront.visible)`.
- [ ] **Step 4: Run the whole suite and `assembleDebug`.** Expected: PASS and BUILD SUCCESSFUL.
- [ ] **Step 5: Commit** `"Bubbles stay hidden while the panel itself is in front"`.
- [ ] **Step 6: Stage 2 checkpoint.** Tell the owner to check: each tab opens its screen and highlights, Back returns to Music, the bar in a short split and a narrow split, the Apps tab has Map, Android Auto and Settings, and the bubble hides over the panel but shows over Maps.

---

## Stage 3: New main screen

### Task 9: Speed, Score chip, and no clock

**Files:**
- Create: `SpeedLook.java`, `SpeedLookTest.java`
- Modify: `PanelView.java`, `Settings.java`, `SettingsPages.java` (rows at lines 144-145), `PanelActivity.java` (line 110); delete `ClockText.java` and `ClockTextTest.java` if nothing else uses them.

**Interfaces:**
- Produces: `static boolean SpeedLook.isOver(float kmh, boolean alertOn, int limitKmh)` is true when `alertOn && kmh > limitKmh`. The speed text takes `Palette` red (use `0xFFFF6B6B` dark, `0xFFD93025` light) when over.

- [ ] **Step 1: Write `SpeedLookTest`:** `overOnlyWhenAlertIsOn`, `notOverAtTheLimit` (110 with limit 110 is false), `overJustAbove` (110.1 is true), `offWhenAlertDisabled`.
- [ ] **Step 2: Run it.** Expected: FAIL.
- [ ] **Step 3: Implement `SpeedLook`.** In `PanelView`, make the top row exactly: speed (large, bold, "km/h" smaller) on the left, the Score chip on the right (existing `scoreChip`, still opening Drive), using the existing speed-alert on/off and limit settings for `SpeedLook.isOver`.
- [ ] **Step 4: Remove the clock:** the `clockOn` block and views in `PanelView`, `setClock`, `Settings.showClock/clockMode` and their setters, the two settings rows. Ignore the old stored keys.
- [ ] **Step 5: Run the whole suite and `assembleDebug`.** Expected: PASS and BUILD SUCCESSFUL (remove tests that only covered the clock).
- [ ] **Step 6: Commit** `"Top row: bigger speed and the Score chip; the clock goes"`.

### Task 10: Prayer and weather card

**Files:**
- Modify: `PanelView.java` (the `stripBox` block, around lines 358-420), `WeatherLine.java`, `WeatherLineTest.java`

**Interfaces:**
- Produces: `static String[] WeatherLine.parts(String tempText, String city)` returns `{temperature with a degree sign and no unit letter, city}` (for example `{"29°", "Sepang"}`); the card's right half shows these on two lines, the temperature large.

- [ ] **Step 1: Write the test in `WeatherLineTest`:** `partsSplitTemperatureAndPlace` (input `"29°C"`, `"Sepang"` gives `{"29°","Sepang"}`), `partsWithNoCityGivesEmptyPlace`.
- [ ] **Step 2: Run it.** Expected: FAIL.
- [ ] **Step 3: Implement `parts`, then restructure `stripBox`** into one card (`Palette.card`, 22 dp corners): the left tap area (prayer icon, next prayer name and time, countdown) opens Prayer; a thin `Palette.line` divider; the right tap area (temperature large, place under it) opens Weather. The existing `tapArea` helpers and the `onPrayer` / `onWeather` callbacks are kept.
- [ ] **Step 4: Run the whole suite and `assembleDebug`.** Expected: PASS and BUILD SUCCESSFUL.
- [ ] **Step 5: Commit** `"Prayer and weather as one card with two tap areas"`.

### Task 11: Player card and lyrics treatment

**Files:**
- Create: `LyricFocus.java`, `LyricFocusTest.java`
- Modify: `PanelView.java` (the now-playing block and the lyrics list)

**Interfaces:**
- Produces: `static int LyricFocus.scrollFor(int lineTopPx, int lineHeightPx, int viewHeightPx, int contentHeightPx)`: the scroll offset that puts the middle of the current line at 33% of the view height, clamped to `0 .. max(0, contentHeightPx - viewHeightPx)`.

- [ ] **Step 1: Write `LyricFocusTest`:** `centresTheLineAtAThird` (line top 600, height 40, view 300, content 2000 gives 600+20-99 = 521), `firstLineClampsToZero` (line top 0 gives 0), `lastLineClampsToTheEnd` (line top 1960, height 40, view 300, content 2000 gives 1700).
- [ ] **Step 2: Run it.** Expected: FAIL.
- [ ] **Step 3: Implement `LyricFocus`;** replace the current "scroll to the lit line" calculation in `PanelView` with it.
- [ ] **Step 4: Restyle the now-playing block** into one card (`Palette.card`, 22 dp corners): cover, title and artist on top; lyrics in the middle with a fade at the top and bottom (a short gradient from the card colour to transparent, 26 dp); progress bar and times; then shuffle, previous, play or pause (largest, accent fill, `Accent.onAccent` icon), next, repeat. Current lyric line larger and in `Palette.text`; other lines in `Palette.dim`. Behaviour (shuffle and repeat hiding, seeking, swipe to skip, hold to pin) is unchanged.
- [ ] **Step 5: Run the whole suite and `assembleDebug`.** Expected: PASS and BUILD SUCCESSFUL.
- [ ] **Step 6: Commit** `"Player card with faded, centred-at-a-third lyrics"`.
- [ ] **Step 7: Stage 3 checkpoint.** Tell the owner to check the main screen in small, medium and large text, in a narrow and a regular split, with a song, with a song that has no lyrics, and with nothing playing.

---

## Stage 4: Choosing music and VRadio

### Task 12: App chip on the player card

**Files:**
- Create: `AppChip.java`, `AppChipTest.java`
- Modify: `PanelView.java`, `PanelActivity.java`

**Interfaces:**
- Consumes: `TopIcons.player(String playingPkg, String lastPlayer)` for the player package; `OpenInPanel.request(Context, String pkg, String label, int[] bounds)`.
- Produces: `static String AppChip.label(String playerLabel, boolean installed)` returns `playerLabel + " ›"` when installed and the label is not empty, else `""` (empty means the chip is hidden). `PanelView.setOnOpenPlayerApp(java.util.function.Consumer<String> pkg)`.

- [ ] **Step 1: Write `AppChipTest`:** `showsLabelAndArrow` ("YouTube Music", true gives "YouTube Music ›"), `hiddenWhenNotInstalled`, `hiddenWhenNoLabel` (empty and null).
- [ ] **Step 2: Run it.** Expected: FAIL.
- [ ] **Step 3: Implement `AppChip`.** In `PanelView`, add a small chip (app icon from `AppIcons.get`, label from `AppChip.label`, pill shape on `Palette.raised`) at the top right of the player card, and hide it when the label is empty; tapping it calls the callback with the package. In `PanelActivity`, the callback calls `OpenInPanel.request(this, pkg, label, new int[]{x, y, w, h})` with the panel's on-screen bounds, exactly as `PlayerPicker.openApp` does today.
- [ ] **Step 4: Make a tap on the cover or title call the existing `setOnPlayer` callback** (`PanelActivity.showPicker`), as the old round player button did. Holding it still pins the song.
- [ ] **Step 5: Run the whole suite and `assembleDebug`.** Expected: PASS and BUILD SUCCESSFUL.
- [ ] **Step 6: Commit** `"App chip: one tap opens the player's own app"`.

### Task 13: The picker opens apps

**Files:**
- Modify: `PlayerPicker.java`

**Interfaces:**
- Consumes: the existing `PlayerPicker.openApp()` route (renamed `openApp(String pkg, String label)`).

- [ ] **Step 1: Make tapping a player tile open that app** (replace `selectPlayer`, which switched the player and pressed Play, with a call to `openApp(pkg, name)`). Delete the "Open … to choose music" button (`openBtn`) and the `selectedPkg` bookkeeping that only it used. Keep "More apps", Quick picks, Recent and Search unchanged.
- [ ] **Step 2: Retitle the page "Choose music"** and add one dim line under the tiles: "Tap an app to open it, choose what to play, then press back."
- [ ] **Step 3: Run the whole suite and `assembleDebug`.** Expected: PASS and BUILD SUCCESSFUL.
- [ ] **Step 4: Commit** `"Choose music: a player tile opens the app; the extra button goes"`.

### Task 14: VRadio view and station chips

**Files:**
- Create: `RadioChips.java`, `RadioChipsTest.java`
- Modify: `PanelView.java` (the radio block, around lines 548-580), `PanelActivity.java`

**Interfaces:**
- Consumes: `Pin` (fields `pkg`, `kind`, `name`), `Pins.all(Context)`, `Proxy.VRADIO`, `PlayerSwitcher.playPin(Pin)`.
- Produces: `static java.util.List<Pin> RadioChips.pick(java.util.List<Pin> pins, String radioPkg, int max)`: pins with `kind == Pin.STATION` and `pkg` equal to `radioPkg`, in pinned order, at most `max`. `PanelView.setOnPlayPin(java.util.function.Consumer<Pin>)`.

- [ ] **Step 1: Write `RadioChipsTest`:** `noPinsGivesNoChips`, `onlyStationsOfThatApp` (a song pin and a station pin of another app are skipped), `keepsPinnedOrder`, `capsAtMax` (6 stations, max 4 gives the first 4).
- [ ] **Step 2: Run it.** Expected: FAIL.
- [ ] **Step 3: Implement `RadioChips`.** In the radio block of `PanelView`: station picture large and rounded, name large, song info under it (as today), a pulsing dot and "player · LIVE" in the accent colour, then the controls, then a row of chips (`RadioChips.pick(Pins.all(ctx), Proxy.VRADIO, 4)`, pill shape; the playing station's chip filled with the accent). Hide the row when empty. A chip tap calls the callback; `PanelActivity` passes `new PlayerSwitcher(this, follower)::playPin`. Radio keeps no lyrics, progress bar, shuffle or repeat.
- [ ] **Step 4: Run the whole suite and `assembleDebug`.** Expected: PASS and BUILD SUCCESSFUL.
- [ ] **Step 5: Commit** `"VRadio view with pinned-station chips"`.
- [ ] **Step 6: Stage 4 checkpoint.** Tell the owner to check: the app chip, a tile opening each player and Back returning to the panel with the new song or station showing, Quick picks, Search, and VRadio with and without pinned stations.

---

## Stage 5: The other screens

### Task 15: Cards for Drive, Prayer and Weather

**Files:**
- Create: `Cards.java`
- Modify: `DriveScreen.java`, `PrayerScreen.java`, `PrayerTableView.java`, `WeatherScreen.java`

**Interfaces:**
- Produces: `Cards.card(Context, boolean dark) -> Drawable` (22 dp corners, `Palette.card` fill), `Cards.raised(Context, boolean dark) -> Drawable` (`Palette.raised`), `Cards.apply(View, boolean dark)` (sets the card drawable and, in light, a 2 dp elevation).

- [ ] **Step 1: Implement `Cards`.**
- [ ] **Step 2: Restyle each of the three screens** to match the mockup: content in `Cards`, headings in `Palette.text`, secondary text in `Palette.dim`, the accent for highlights (score ring, NOW marker, progress, AQI marker keep their own scale colours), back arrow at the top left as today. The bottom bar stays visible under them.
- [ ] **Step 3: Run the whole suite and `assembleDebug`.** Expected: PASS and BUILD SUCCESSFUL.
- [ ] **Step 4: Commit** `"Drive, Prayer and Weather restyled as cards"`.

### Task 16: Apps, picker and Settings, then docs

**Files:**
- Modify: `AppsGrid.java`, `PlayerPicker.java`, `SettingsWidgets.java`, `SettingsPages.java`, `README.md`

- [ ] **Step 1: Restyle `AppsGrid`, `PlayerPicker` and the Settings widgets** (rows, switches, steppers, segments) with `Cards`, `Palette` and the accent, matching the mockup's Apps, Choose music and Settings pages.
- [ ] **Step 2: Update `README.md`:** the Features text for the new bottom bar and tabs, "Auto" theme, the app chip and the Choose music flow, and note that the screenshots in `docs/screenshots/` predate the redesign.
- [ ] **Step 3: Run the whole suite and `assembleDebug`.** Expected: PASS and BUILD SUCCESSFUL.
- [ ] **Step 4: Commit** `"Apps, Choose music and Settings restyled; README updated"`.
- [ ] **Step 5: Stage 5 checkpoint.** Tell the owner to check every screen in both themes. When the owner approves, and only then: set `versionCode 23` and `versionName '0.10.0-headunit'` in `headunit/build.gradle`, add `docs/GlassSidePanel-0.10.0-headunit.apk.sha256`, build `assembleRelease`, and ask before pushing, tagging or publishing.
