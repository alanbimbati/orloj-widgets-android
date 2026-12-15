# Orloj Widgets (Android)

The desktop widgets [orloj-widget](https://github.com/alanbimbati/orloj-widget) and
[fomenko-calendar](https://github.com/alanbimbati/fomenko-calendar) as Android home-screen widgets:

- **Prague clock**, **Astrolabe**, **Gleason map**: ported line by line from `orloj-widget.py` (cairo → `android.graphics.Canvas`);
- **Fomenko calendar**: 13 months of 4 weeks, years from the Nativity of 1152 (New Chronology), navigable from the widget (◀ ▶, months bar, tap a day, Today).

![Widgets on the home screen](zapstore/shot1.png)

Published on Zapstore as **Orloj Widgets** (`it.orologiopraga.widgets`).

## Build

```sh
ANDROID_HOME=~/Android/Sdk ./gradlew assembleRelease --offline
```

The release key is outside the repo (`~/.android-keys/orlojwidgets-release.properties`); without it the release APK stays unsigned.
No libraries beyond the Android framework; minSdk 26.

## How it works

| File | What |
|---|---|
| `Sky.java` | astronomy (Sun, Moon, sidereal time), as in the Python widget |
| `Pen.java` | the cairo helpers on a Canvas (paths, fills, centred rotated text) |
| `Faces.java` | clock, astrolabe, Gleason map, and their readings in words |
| `Fomenko.java` | the fixed calendar: dates (Julian Day Numbers), anniversaries, drawing in a 400 × 464 design stretched to the widget |
| `Widgets.java` | widget rendering, clickable overlay of the calendar, refresh every minute (non-waking alarm) |
| `MainActivity.java` | the four faces with their readings, the touchable calendar, place and time settings, "Add to home screen" |
| `tools/gen_calendar_layout.py` | generates `res/layout/widget_calendar.xml`, the transparent tap areas over the calendar, from the same design units |

The calendar widget is a bitmap stretched to the widget (fitXY) with a weight-based layout of transparent views on top,
so the tap areas line up at any widget size. If you move something in `Fomenko.draw`/`hitRect`, regenerate the layout.

Widget previews and icons are rendered with the desktop scripts (`orloj-widget.py --png`, `fomenko-calendar.py --png`).

Place for the astrolabe and the map: the device location when you ask for it (coarse, never sent), else the main city
of the time zone from `assets/zone1970.tab`, else Prague. Coastlines: Natural Earth (public domain).

## License

MIT
