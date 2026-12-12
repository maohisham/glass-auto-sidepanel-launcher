# Auto Panel Launcher

A side panel for Android car head units. It sits beside Google Maps or Waze in split-screen and keeps everything else you glance at while driving on one big, easy-to-tap screen:

- the song that's playing, with lyrics that scroll along;
- prayer times for where you are;
- the weather;
- your driving score and speed.

<p align="center">
  <img src="docs/screenshots/panel-map.png" alt="Auto Panel Launcher beside Google Maps, showing a song with its lyrics" width="900">
</p>

It's built for Malaysian roads and runs on Android 12 or newer. In daily use on a **Carlinkit Ultra 2** and an **Eonon UX7ST**.

## Features

> The screenshots below show the panel before the Android Auto-style redesign and will be replaced.

### Music

- **Now playing:** the song and its cover from whatever player is running (YouTube Music, Spotify, VRadio and others), with **synced lyrics** that scroll along.
  - Swipe the song to skip.
  - Shuffle and repeat are remembered for each player.
- **Switching players:** tap the small app chip on the player card to open that player's own app, choose what to play there, and press Back. Tap the song to open **Choose music**, which starts with your **Quick picks**: playlists and radio stations you pinned.
  - To pin something, hold the song for a second, or share a YouTube Music or Spotify playlist to Auto Panel Launcher.
  - **Recent** and **Search** sit underneath the Quick picks.
- **Auto-play:** starts the last player when the car starts.

<p align="center">
  <img src="docs/screenshots/picker.png" alt="The player picker with Quick picks and Recent" width="640">
</p>

### Prayer times

- **Times for where you are:** they follow the car, by JAKIM zone, with a countdown to the next prayer.
- **When nothing is playing:** the panel shows the day's prayer table.

<p align="center">
  <img src="docs/screenshots/prayer.png" alt="The prayer table shown when nothing is playing" width="640">
</p>

### Weather

- **Weather where you are:** the current weather, an hourly and weekly forecast, and air quality.
- **Rain heads-up:** "🌧 Rain likely from 5 PM" appears in the weather line before it starts.

<p align="center">
  <img src="docs/screenshots/weather.png" alt="The weather screen with the hourly and weekly forecast" width="640">
</p>

### Driving

- **Driving score and speed:** an eco score for each drive, with charts for the week, month and year.
- **Speed alert:** one beep when you go over your limit. The music keeps playing.
- **Volume that rises with speed** (optional): one step up at 80 km/h and another at 100 km/h. If you change the volume yourself, it leaves it alone for the rest of the drive.
- **Start-of-drive summary:** a short card when the car starts. It shows the weather, the next prayer, and the last drive's time and fuel cost, with and without BUDI95.
- **Android Auto button:** opens AutoKit or Xlink full screen.


### Made for the car

- **Android Auto style:** soft cards, a bottom bar with Music, Drive, Prayer, Weather and Apps, and an accent colour taken from the cover. Map and Android Auto are the first tiles in the Apps tab, and Settings is the gear button in its header.
- **Light or dark:** big buttons and text, in a Light, Dark or **Auto** theme. Auto is light from Syuruk to Maghrib and dark after, by the prayer times where the car is. The speed is large and turns red over your speed-alert limit.
- **Settings you can use while driving:** groups on a rail, with large switches and − / + buttons.
- **Floating bubbles:** optional, for media and apps, on top of other apps (they stay out of the way while the panel is in front).
- **Split-screen by itself:** with the window helper on, the screen splits into the map and the panel at start-up.

<p align="center">
  <img src="docs/screenshots/settings.png" alt="Settings, with the group rail on the left" width="640">
</p>

## Home Assistant

Auto Panel Launcher can send each car to your Home Assistant:

- when it starts and stops, with its position on the map while driving;
- each drive's score, distance and fuel cost;
- the estimated odometer, the next service, and the road tax and insurance renewal, with reminders on your phone.

It saves everything on the unit first and sends it when there's a signal. It uses a webhook only, with no access token on the unit. Two cars, each with its own head unit, appear side by side.

See [Home Assistant setup](docs/home-assistant.md) for the steps and the YAML to paste.

## Install

### 1. Get the APK

Download the newest `GlassSidePanel-…-headunit.apk` from the [Releases page](https://github.com/maohisham/glass-auto-sidepanel-launcher/releases/latest).

Each release has the same signature, so a newer one installs over an older one without uninstalling. Your settings and pins stay.

### 2. Put it on the unit

- **With adb** (Carlinkit and most Android boxes):

  ```bash
  adb install -r GlassSidePanel-<version>-headunit.apk
  ```

- **Without adb** (Eonon and most head units):
  - Open the Releases page in the unit's browser and download the APK, then tap it.
  - Or copy it to Google Drive and open it in Drive on the unit.
  - The first time, allow "install unknown apps" for the browser or for Drive.

### 3. Turn things on

Open Auto Panel Launcher, then **Settings → Setup**. The checklist shows what's still missing, and its **Allow** buttons go straight to the right page:

1. **Media access** (notification access): needed to show what's playing and the lyrics.
2. **Location:** prayer times, weather and the speed follow the car.
3. **Display over other apps:** only for the floating bubbles.
4. **Window helper** (Accessibility → Auto Panel Launcher): splits the screen by itself at start-up, and opens Android Auto full screen.

### 4. Keep it running

Many head units close apps when the car is switched off, and Android then switches the window helper off as well. If the helper keeps turning itself off:

- add Auto Panel Launcher to the unit's keep-alive or auto-start list, if it has one;
- set its battery use to **Unrestricted** (App info → Battery).

After a car start, **Settings → Setup → Open the log** shows why the app last stopped.

### Updating

From 0.10.4 on, the app updates itself from the Releases page: **Settings → Setup → App updates**.

- It looks for a new release twice a day by itself (you can turn this off there, and **Check for updates** looks right away). Nothing shows on the panel; a dot appears on **Setup** when there's one.
- **Download and install** downloads the APK, checks its SHA-256 and that it's signed with the same key as the installed app, then opens Android's installer. The first time, Android asks you to allow "Install unknown apps" for Auto Panel Launcher.
- After the update, the panel opens again by itself (when "display over other apps" is on).

Versions before 0.10.4 can't do this: install the first one with the in-app updater the usual way. You can always still download the newer APK and install it by hand. There's no need to uninstall first.

## Privacy

Auto Panel Launcher has no account and no analytics. It contacts these services only:

| For | Service | What's sent |
|---|---|---|
| Prayer times | e-solat.gov.my (JAKIM), waktusolat.app, aladhan.com | Your zone, or your approximate location |
| Weather and air quality | open-meteo.com | Your approximate location |
| Lyrics | lrclib.net, lyrics.ovh, music.163.com | The song's title and artist |
| Fuel prices | data.gov.my | Nothing: it reads the public weekly prices |
| App updates | api.github.com, github.com (this project's Releases page) | Nothing: it reads the latest release and downloads its APK |
| Home Assistant (only if you turn it on) | Your own Home Assistant, at the address you enter | Car started and stopped, position while driving, drive results, mileage and service, and optionally the song playing |

It reads the notifications of **Google Maps and Waze only**, and only into its own on-screen log. It never reads messages or other apps' notifications. Media access is used to see what's playing.

## Building it yourself

You need JDK 17 and the Android SDK. Put the SDK's path in `local.properties` as `sdk.dir=...`.

```bash
./gradlew :headunit:testDebugUnitTest   # unit tests
./gradlew :headunit:assembleDebug       # headunit/build/outputs/apk/debug/headunit-debug.apk
```

### Signing

Release builds are signed with a key in `headunit/keystore/`, which isn't in git. To make one:

```bash
keytool -genkeypair -keystore headunit/keystore/headunit.jks -alias headunit -keyalg RSA -keysize 2048 -validity 10000
```

Then create `headunit/keystore/keystore.properties`:

```
storeFile=keystore/headunit.jks
storePassword=...
keyAlias=headunit
keyPassword=...
```

Back both files up outside this folder. Without them, the build falls back to the debug key, and an APK signed with a different key can't install over one already on the unit. Never commit them.

### Releasing

Pushing a tag `vX.Y.Z` runs `.github/workflows/release.yml`. It runs the unit tests, builds the release APK, signs it with the same key, checks that the key and a higher versionCode match the last release, and publishes `GlassSidePanel-X.Y.Z-headunit.apk` as the latest release (not a draft or pre-release), which is what the in-app updater reads.

Once, add these repository secrets under **Settings → Secrets and variables → Actions**:

| Secret | Value |
|---|---|
| `RELEASE_KEYSTORE_BASE64` | The keystore file, base64-encoded (below) |
| `RELEASE_STORE_PASSWORD` | `storePassword` from `keystore.properties` |
| `RELEASE_KEY_ALIAS` | `keyAlias` from `keystore.properties` |
| `RELEASE_KEY_PASSWORD` | `keyPassword` from `keystore.properties` |

To base64-encode the keystore as one line:

```bash
base64 -w0 headunit/keystore/headunit.jks > keystore.b64            # Linux
base64 -i headunit/keystore/headunit.jks -o keystore.b64            # macOS
[Convert]::ToBase64String([IO.File]::ReadAllBytes("headunit\keystore\headunit.jks")) | Set-Content keystore.b64   # Windows PowerShell
```

Paste the contents of `keystore.b64` as the secret, then delete `keystore.b64`. With the `gh` CLI instead: `gh secret set RELEASE_KEYSTORE_BASE64 < keystore.b64`.

For each release:

1. Raise `versionCode` and `versionName` in `headunit/build.gradle`.
2. Write the notes in `docs/release-notes/X.Y.Z.md`. The workflow adds the SHA-256 line.
3. Commit, then `git tag vX.Y.Z && git push origin vX.Y.Z`.

The tag must match `versionName` (without `-headunit`). If a release for the tag already exists, the workflow stops, so delete a release made by hand first.

### Project layout

| Folder | What it is |
|---|---|
| `headunit/` | The app (package `com.glass.headunit`) |
| `docs/superpowers/` | Design notes and implementation plans for each release |
| `docs/unit-notes.md` | What was found while testing on each unit |
| `docs/screenshots/` | The pictures in this README |
