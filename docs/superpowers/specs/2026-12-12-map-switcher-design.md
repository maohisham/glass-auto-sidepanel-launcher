# Map switcher

Asked for on 2026-12-12: a quick way to change the map app in the split without going into Settings.

## What it does

- A round map button sits in the panel's top row, just before the Music button. It shows only when the unit has two
  map apps or more, so a car with one map app sees no change.
- Tapping it opens a short list of the map apps, one large row each (72 dp, 48 dp icon, 20 sp name). The app in use
  is bold and marked "In use".
- Tapping a row saves that app as the map app (the same setting as Settings, Map and split, Map app) and opens it
  beside the panel. When the screen is already split, it opens in the map's half and takes the place of the map app
  showing there. The window helper then checks the map is on the wanted side, as it does after a wake.
- The list never stays on screen: a tap on a row, a tap outside the list, Back, or 10 seconds with no tap close it.

## Which apps count as map apps

The known navigation apps and name matches (MapApps), plus any app that opens a `geo:` link, plus the saved app if it
is installed. The `geo:` apps are also offered under Map app in Settings now.

## Design constraint kept

The panel must not get busier: the only new thing that stays on screen is one icon button, and only on units with a
second map app. The list itself closes by itself.

## Not done

- The choice is saved: there is no separate default that comes back at the next drive. Settings still decides the
  map app the panel opens at start; the switcher changes that same setting.
- The map app that was replaced keeps running behind the new one (Android gives no way to close another app). If it
  was navigating, its voice guidance may keep talking until it is stopped in that app.
