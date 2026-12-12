# In-app updates from GitHub Releases (2026-12-12)

**Goal:** install a new release on the unit without opening the Releases page in the unit's browser.

## How it works

- `UpdateCheck` (pure, unit-tested) reads `GET /repos/maohisham/glass-auto-sidepanel-launcher/releases/latest`, skips drafts and pre-releases, picks the first `.apk` asset and its `digest` (SHA-256), and compares the tag (`v0.10.4`) with the installed `versionName` (`0.10.3-headunit`) by number.
- `Updater` checks by itself at most every 12 hours (process start, panel start, Settings), stores the newest release in its own prefs, and downloads into `cacheDir/updates/update.apk`.
- Before installing it checks: size, SHA-256 (when GitHub gives one), package name, a higher versionCode, and the same signing certificate as the installed app. A mismatch is reported in words instead of Android's "App not installed".
- Install: `ACTION_VIEW` on a `FileProvider` URI. Needs `REQUEST_INSTALL_PACKAGES`; the first time it opens "Install unknown apps" for this app. Android's own installer always asks before it installs.
- `UpdatedReceiver` (`MY_PACKAGE_REPLACED`) opens the panel again, only after an install started from Settings and only with "display over other apps".

## Design constraint kept

Nothing new appears on the panel (2026-11-15 glance spec). An available update only shows as the existing red dot on Settings → Setup, and a fold there titled "Update available: x.y.z".

## Releasing

No change: build the release locally with the key in `headunit/keystore/`, bump `versionCode` and `versionName`, and attach the APK to a GitHub release tagged `vX.Y.Z`. The tag must be a plain number version and higher than the installed one, and the release must not be a draft or pre-release.
