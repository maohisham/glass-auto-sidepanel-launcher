# Android Auto-style redesign of the panel

Reference: `2026-12-10-android-auto-redesign-mockup.html` in this folder. Open it in a browser. It is a working mockup of every screen below (tabs, player, VRadio, picker, in-app view, Drive, Prayer, Weather, Apps, Settings theme row, dark and light). The mockup is the visual reference; this document is the behaviour reference. Where they differ, this document wins.

## Intent

The owner wants the panel to look and feel like Android Auto: dark rounded cards, one soft accent colour, and a bottom bar to move between a few places. The panel sits beside Maps on a car head unit, so it is read in glances while driving.

What bothers them today (from the screenshots and the owner's words):

- The main screen is crowded. Speed is small and competes with the Score button. The three top icons have no labels.
- Choosing music takes too many steps: open the picker, tap an app, tap "Open <app> to choose music".
- The floating player bubble covers content on every screen (lyrics, prayer times, buttons, weather cards).
- The car already shows the clock, so the panel's clock is redundant.

Success looks like:

- Speed, the driving score, the next prayer and the player are readable in one glance.
- Choosing something to play takes two taps: the app chip on the player, then the choice inside the app. Back returns to the panel showing it.
- One look across every screen, in a light and a dark version, the theme following the prayer times by default.

## Goals

- A new look for the main (Music) screen, built from cards: a top row with speed and the Score chip, a prayer-and-weather card, and a player card.
- A bottom bar with five tabs: Music, Drive, Prayer, Weather, Apps. It stays visible on every screen of the panel.
- Light and dark palettes in the Android Auto style. The accent colour is taken from the cover art.
- A VRadio view that fits the new look.
- A simpler path to choosing music (see Choosing music).
- Every other screen (Drive, Prayer, Weather, Apps, picker, Settings) restyled to the same palette and cards.

## Non-goals

- No change to what the app measures, stores or sends: driving score, trips, Home Assistant messages, auto-play, split-screen layout, speed alerts, lyrics fetching.
- No rewrite into a new UI toolkit (no Compose, no layout files). Screens stay built in code, like today.
- No redesign of the Settings pages' contents or order; they get the new colours and cards only.
- No new permissions.

## Anti-goals

A version that looks right but:

- makes a glance slower (more text, smaller speed, hidden controls);
- breaks the split-screen layout, the window helper, auto-play, or the Home Assistant link;
- can only be tested all at once at the end.

## Constraints

- Java, views built in code (`PanelView`, `PanelActivity`, the separate screen views). Min SDK 31.
- Two panel widths exist: COMPACT (under 400 dp) and REGULAR. Both must work. The text size setting (small, medium, large) must still work.
- The panel sits in a split next to Maps (about a third of a 1504 x 940 screen), and some screens (Settings) can go full screen.
- Each stage is installed and tried on the owner's unit. There is no emulator or device in the build environment, so unit tests cover pure logic only and the owner's unit is the visual test.
- Releases are signed with the owner's existing key so each build installs over the last.
- The panel must be understandable with the existing text size, COMPACT mode, and both themes.

## Approaches considered

1. **Change the existing screens in place, in stages (chosen).** Keep how screens open and close today (views laid over the panel by `PanelActivity`), add the bottom bar above them, restyle the main screen, then restyle the rest. Every stage ships and can be tried on the unit. Reuses the screens and tests the owner already trusts.
2. **Rebuild navigation around five pages.** Cleaner structure, but rewrites most of `PanelActivity`'s show-and-hide logic and the bubble's picker, and nothing works until it is all done. Rejected for risk.
3. **New UI toolkit.** Rewrites about 19,000 lines for no gain the owner asked for. Rejected.

## Design

### Main screen (Music tab)

From the top:

1. **Top row.** Speed on the left, large, with "km/h". The Score chip on the right, showing the current score; tapping it opens Drive. The speed turns red while over the alert limit (the speed alert setting already exists). **No clock.**
2. **Prayer-and-weather card**, two tap areas split by a thin divider. Left: prayer icon, next prayer name and time, countdown; tapping opens Prayer. Right: temperature and place; tapping opens Weather.
3. **Player card.**
   - An app chip at the top right, for example "YouTube Music ›". Tapping it opens that app (see Choosing music).
   - Cover, title, artist. Tapping the cover or title opens the Choose music page. Holding it pins the song to Quick picks (as today).
   - Lyrics: the current line is larger and bright, others dim, the block fades at the top and bottom, and the current line sits about a third of the way down. Lyrics fetching and synced scrolling are unchanged.
   - Progress bar with elapsed and total time, seekable by tapping (as today).
   - Controls: shuffle, previous, play or pause (largest), next, repeat. Shuffle and repeat hide when the player does not offer them (as today).
4. **Bottom bar**, below everything: Music, Drive, Prayer, Weather, Apps, each an icon with a label. The current tab is highlighted with the accent colour.

COMPACT and REGULAR keep today's rule: only a narrow split changes the arrangement (for example the card's two halves stack). Details are left to the builder.

### VRadio view (player card for radio)

Keeps today's behaviour for radio: no lyrics, no progress bar, no shuffle or repeat. Shows the station picture large, the station name, the song info the player reports (up to a few lines), a pulsing dot and "VRadio · LIVE", then previous, play or pause, next under it. Previous and next switch station.

My call (the owner has not decided it): below the info, show the pinned stations from Quick picks as chips, so changing station is one tap. Hidden when none are pinned.

### Other tabs

- **Drive.** The existing driving score screen, restyled: score ring, this trip, week chart, last drive and fuel. The Score chip and the Drive tab open the same screen.
- **Prayer.** The existing prayer table, restyled; the NOW and NEXT markers and the progress to the next prayer stay. The "masjid nearby" button moves here from the old main screen.
- **Weather.** The existing weather screen, restyled.
- **Apps.** The existing apps grid with search. The first two tiles are the map app and the Android Auto launcher (the shortcuts that used to be on the old top row). **Settings** is the last tile. The old sliders icon on the main screen is removed.

### Choosing music

- **App chip on the player card:** opens the current player's own app, one tap.
- **Cover or title:** opens the Choose music page: the player tiles, Quick picks, Recent, and Search and play. **Tapping a player tile opens that app.** The old "Open <app> to choose music" button is removed.
- When an app opens, it takes the panel's side of the split (the existing `OpenInPanel` route), so Maps stays visible. The owner picks a song, playlist or station inside that app and presses back. The panel then shows what is playing, following the media session exactly as it does today. Choosing nothing changes nothing.
- Quick picks, Recent, Search, pinning and the share-to-pin flow keep their current behaviour.

### Look

- **Palettes.** Dark: background `#131314`, cards `#1f2023`, raised surfaces `#2c2d30`, text `#e8eaed`. Light: background `#f1f3f4`, white cards with a soft shadow, text `#202124`. These replace today's navy palette in `PanelStyle` everywhere (see the mockup's CSS variables for the full list).
- **Accent.** Taken from the current cover art (one colour), with a darker variant used in the light theme so buttons, the progress bar and the active tab stay readable. When there is no cover, use today's green accent. The mockup shows tan, pink, blue and per-station colours. How the colour is taken is left to the builder.
- **Shapes.** Cards have large rounded corners (about 22 dp), round buttons, pill chips.
- **Theme setting.** Keep the existing four choices (Unit, Light, Dark, Sun). "Sun" (dark from Maghrib until Syuruk, by today's prayer times for where the car is) is renamed "Auto" and becomes the default for new installs. Existing users keep what they chose. This needs no new location code: the prayer times already follow the car's JAKIM zone.

### The floating bubble

My call (the owner has not decided it): the bubble stays, and its behaviour over other apps (Maps, video, and so on) is unchanged. While the panel itself is in front, the bubble is hidden, because the app chip and the Music tab do its job there, and that removes the overlap with the panel's content. If the owner prefers the bubble to show over the panel as today, this is a one-line setting to restore.

## Stages

Each stage builds, passes the unit tests, and produces a signed APK the owner installs and tries before the next one starts.

1. **Palette, accent and Auto theme.** New light and dark palettes in `PanelStyle`, accent from the cover, "Sun" renamed "Auto" and made the default for new installs. Everything keeps its current layout, only the colours change.
2. **Bottom bar and tabs.** The bar, the five tabs, the Settings and shortcut tiles moved into Apps, the old top icons removed, "masjid nearby" moved to Prayer. The bubble hidden while the panel is in front.
3. **New main screen.** Top row with the Score chip and no clock, the two-part prayer and weather card, the player card with the new lyrics treatment.
4. **Choosing music and VRadio.** App chip, tiles that open apps, the "Open … to choose music" button removed, the VRadio view with station chips.
5. **Other screens.** Drive, Prayer, Weather, Apps, picker and Settings restyled to match.

## Testing

- Pure logic gets unit tests in the repo's style: Auto theme from prayer times, the accent's darker light variant, which tab is active for each screen, the tab-to-screen mapping, and whether the bubble should show.
- Everything visual is judged by the owner on the unit after each stage, in both themes and both panel widths.
- A release is cut per stage only when the owner asks.

## Left to the builder

- The icon set for the tabs and buttons (the existing `Icons` class or new drawables).
- How the accent colour is taken from the cover, and the exact darkening for light mode.
- Exact sizes, spacing, text sizes per mode, and animations.
- How COMPACT arranges the cards.
- How the bottom bar sits with the unit's own navigation bar and with Android's back button.

## Risks

- Nothing can be seen on a unit in the build environment, so the first view of each stage is the owner's.
- The panel's width is set by the window helper's split, so the bottom bar must not push controls out of view at small heights.
- Opening another app on the panel's side depends on how each unit places windows; the existing route is reused, not changed.
