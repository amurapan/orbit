<div align="center">

<img src="docs/screenshots/icon.svg" width="96" height="96" alt="Tiho icon" />

# Tiho 3.0 · Orbit

**An independent Java Android launcher with a planet at the center and radial app launching.**

[![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-0D1528?style=flat-square&logo=android&logoColor=FF9B55)](app/build.gradle)
[![API 26–36](https://img.shields.io/badge/API-26%E2%80%9336-0D1528?style=flat-square)](app/build.gradle)
[![Java 17](https://img.shields.io/badge/Java-17-0D1528?style=flat-square&logo=openjdk&logoColor=white)](app/build.gradle)
[![Offline](https://img.shields.io/badge/Internet-not%20required-0D1528?style=flat-square)](app/src/main/AndroidManifest.xml)
[![Android checks](https://github.com/amurapan/tiho-launcher/actions/workflows/android.yml/badge.svg)](https://github.com/amurapan/tiho-launcher/actions/workflows/android.yml)

[Screenshots](#screenshots) · [Features](#features) · [Controls](#controls) · [Installation](#installation) · [Build](#build-from-source) · [Architecture](#architecture) · [Verification](#verification)

<br />

<img src="docs/screenshots/showcase.webp" width="100%" alt="Tiho 3.0 Orbit — screen preview" />

</div>

---

The **Tiho** home screen is built around a 3D planet and six radial directions leading to your favorite apps. Touch the planet and drag toward an icon to launch an app in one motion — or simply tap the icon directly. Returning to the center cancels the launch.

On first launch, Tiho picks familiar apps from those installed on your device. Every orbit slot stays under your control and is never reshuffled by launch statistics.

## Screenshots

> Captured on an Android 15 emulator with the Russian locale. The app fully supports both English and Russian interfaces.

### Home screen, scenes, and launch gesture

| Amber | Tide | Rose |
| :---: | :---: | :---: |
| <img src="docs/screenshots/home-amber.webp" width="230" alt="Amber cosmic scene" /> | <img src="docs/screenshots/home-tide.webp" width="230" alt="Tide cosmic scene" /> | <img src="docs/screenshots/home-rose.webp" width="230" alt="Rose cosmic scene" /> |

| Dunes | Graphite (AMOLED) | Launch gesture |
| :---: | :---: | :---: |
| <img src="docs/screenshots/home-dunes.webp" width="230" alt="Dunes landscape" /> | <img src="docs/screenshots/home-graphite.webp" width="230" alt="Graphite solid theme" /> | <img src="docs/screenshots/gesture-aim.webp" width="230" alt="Selecting an app with the orbit drag gesture" /> |

### Interface screens

| Wallpaper picker | Orbit favorites | App library | Widgets & calendar |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/wallpapers.webp" width="175" alt="Wallpaper and scene picker" /> | <img src="docs/screenshots/favorites.webp" width="175" alt="Customizing favorite slots on the orbit" /> | <img src="docs/screenshots/library.webp" width="175" alt="App library with list view and letter rail" /> | <img src="docs/screenshots/widgets.webp" width="175" alt="Widgets page with calendar" /> |

## Features

- **Radial orbit.** Six fixed slots around the planet; once you have more than six favorites, a page switcher appears beneath the orbit ("Orbit 1", "Orbit 2", etc.).
- **Cosmic scenes and landscapes.** Three scenes with matching planets (Amber, Tide, Rose), three landscapes (Lake, Lighthouse, Dunes), solid Graphite, and custom photo wallpaper (applied only inside Tiho).
- **Fine visual control.** Toggle the clock, date, labels, and line icons independently, add a personal note on the home screen, and choose the label font (`Onest` or serif) and size.
- **Icons.** Custom line icons for common apps, adaptive monochrome icon layers on Android 13+, and original icons with system badges for other apps, pinned shortcuts, and work profile apps.
- **Themes and accessibility.** System, light, dark, and true-black AMOLED themes for the library, settings, and widgets. Transparency, animations, auto-opening keyboard, and haptic feedback can each be disabled separately. Supports large system font sizes, keyboard focus, and screen-reader labels.
- **Smart search.** English and Russian UI; search matches custom aliases, original app names, transliteration, diacritics, and mistyped Russian/English keyboard layouts.
- **Real Android widgets.** Pin widgets to the home screen or the dedicated widgets page with calendar, reorder and resize them, reconfigure, or remove them.
- **Offline and private.** No `INTERNET` permission in the manifest — no ads, accounts, telemetry, or cloud services.

## Controls

| Action | How to perform |
| --- | --- |
| Quick orbit launch | Touch the planet, drag toward the target icon, and release. Returning to the center cancels the launch. Any icon can also be tapped directly. |
| Search | Tap the planet at the center, or open Search in the app library. Pressing Enter launches the first result. |
| Multiple orbits | When you have more than six favorites, a page switcher appears beneath the orbit ("Orbit 1", "Orbit 2", etc.). |
| App library | Swipe up on empty space or tap Apps in the bottom-left corner. Switch between grid and list at the top. |
| Widgets | Tap Widgets in the bottom-right corner or swipe sideways on the background. |
| Home menu | Long-press the background or tap the settings button in the bottom center. |
| Favorites and slots | Open Favorites from the home menu. Tap an empty `+` slot to add an app, or select an icon to move, replace, or remove it. |
| App actions | Long-press an app icon in the library to add it to home, rename, hide, open app info, or uninstall via Android. |
| Alarms and calendar | Tap the clock or date. On the widgets page, tap the month header to expand the calendar. |
| Wallpapers | Open Wallpapers from the home menu. Swipe sideways on the preview or tap a thumbnail, then tap Apply. |

When widgets are pinned to the home screen, the page scrolls while the bottom action bar stays anchored. Scrollable lists inside widgets receive touch gestures first.

## Installation

1. Copy the built `tiho-3.0.0.apk` to your phone (after a local build it is placed at `artifacts/tiho-3.0.0.apk`), open it, and confirm installation in Android.
2. Updating over a previous Tiho build signed with the same key preserves settings, app order, orbit slot positions, and widget bindings. Uninstalling wipes local data.
3. To set Tiho as your default launcher, open the home menu and select "Set as default" (or Settings → Default launcher). To switch back, change the default home app in Android system settings.

### Widgets and calendar

- "Add widget" in the home menu places a widget on the home screen; the `+` button on the widgets page adds it there instead. Android prompts for permission and opens the provider's configuration screen when required.
- A widget's menu lets you move it to or from the home screen, reorder it, adjust its height, reconfigure, or remove it.
- The built-in calendar does not read events: tapping a day passes the selected date to your installed calendar app. External pin requests for widgets and shortcuts may require Tiho to be set as the default launcher.

## Data and privacy

- Only permissions for widget hosting (`BIND_APPWIDGET`) and system uninstall requests (`REQUEST_DELETE_PACKAGES`) are declared. There is no internet access.
- Hidden apps can be restored under Settings → Hidden apps.
- For a custom wallpaper, pick Photo and choose an image through the system file picker. Tiho stores a local downscaled copy; selecting another wallpaper deletes it, and the original file is never modified (48 MiB input limit).
- Settings includes JSON export and import through the system file picker. The backup stores preferences, personal note, app identifiers, renames, favorites, orbit positions (`orbitSlots`), hidden apps, and widget layout metadata. Personal photos and system widget instance IDs are excluded.

## Build from source

Requirements: **JDK 17**, **Android SDK Platform 36**, **Build Tools 36.0.0**, and the repository's Gradle Wrapper (`minSdk 26`, `targetSdk 36`).

### Debug build and unit tests

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/android-sdk
./gradlew "-Dorg.gradle.java.home=$JAVA_HOME" :app:assembleDebug :app:testDebugUnitTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Signed release APK

```bash
bash scripts/build-release.sh
```

The script runs the release build with R8 (`minifyEnabled true`, `shrinkResources true`), unit tests, Android Lint, `zipalign`, and `apksigner`. Output is saved to `artifacts/tiho-3.0.0.apk`.

> On the first run, a local signing key is created inside `.keys/`. Back it up separately: Android requires the same signature for future in-place upgrades.

## Architecture

Written in plain Java 17 using Android Views and Canvas, with no third-party UI frameworks.

```text
.
├── app/src/main/
│   ├── java/app/tiho/launcher/
│   │   ├── MainActivity.java       # Coordinates screens, gestures, and system requests
│   │   ├── HomeScreen.java         # Home screen: clock, date, note, widgets, action bar
│   │   ├── OrbitView.java          # Radial orbit, planet rendering, and cancelable drag gesture
│   │   ├── Orbit.java              # 6-sector geometry, hysteresis, and slot invariants
│   │   ├── Planet.java             # 3D-shaded planet and ring drawing
│   │   ├── Backdrop.java           # Cosmic scenes, landscapes, Graphite, and background blur
│   │   ├── PhotoWallpaper.java     # Local photo copy with EXIF orientation handling
│   │   ├── AppScreen.java          # App library (grid/list), search, and context menu
│   │   ├── LetterRail.java         # Alphabetical fast-scroll rail
│   │   ├── Search.java             # Search with transliteration and RU/EN layout mapping
│   │   ├── FavoriteScreen.java     # Favorite apps and orbit slot editor
│   │   ├── WidgetScreen.java       # Widgets page and management actions
│   │   ├── CalendarCard.java       # Built-in calendar card with no event-reading permission
│   │   ├── WallpaperScreen.java    # Wallpaper preview and apply flow
│   │   ├── SettingsScreen.java     # Preferences, themes, hidden apps, JSON backup
│   │   ├── Store.java              # State persistence, migrations, and JSON validation
│   │   ├── Design.java             # Palettes, typography, and UI tokens
│   │   └── Glyph.java              # Line icons and control glyphs
│   └── res/                        # Onest font, WebP scenes, EN/RU resources, adaptive icon
├── app/src/test/                   # JUnit unit tests (SearchTest, OrbitTest)
├── app/src/androidTest/            # Instrumented StateChecks suite
├── widget-fixture/                 # Test widget provider module (emulator only)
├── scripts/                        # Release build script and UI automation scripts
├── docs/                           # Screenshots and validation logs for prior versions
└── third-party/                    # Third-party and Onest font licenses
```

## Verification

The current verification report for 3.0.0 (`versionCode 7`) is in [VALIDATION.md](VALIDATION.md):

- **Build and lint:** `:app:assembleRelease` (R8 + shrinkResources), `:app:assembleDebug`, `:app:lintRelease` — 0 errors.
- **JUnit unit tests:** 18 tests (`11` in `SearchTest`, `7` in `OrbitTest`).
- **Instrumented checks:** All 69 `StateChecks` assertions passed on an Android 15 emulator (`Tiho_API35`).
- **Upgrade check:** Installing `tiho-3.0.0.apk` over `2.0.0` preserved data; the SHA-256 signing certificate fingerprint matches `1.4.0` and `2.0.0`.
- **CI:** [.github/workflows/android.yml](.github/workflows/android.yml) runs on every `push` and `pull_request`.

<details>
<summary><b>UI evolution: from Horizon (2.0) to Orbit (3.0)</b></summary>

<br />

Version 2.0 paired a full-screen landscape with left-aligned clock digits, a five-icon row, and a bottom search bar. Version 3.0 reimagines both composition and interaction around a central planet and radial orbit — see [PRODUCT.md](PRODUCT.md) for details.

| 2.0 · Horizon | 3.0 · Orbit |
| :---: | :---: |
| <img src="docs/screenshots/history-v2-horizon.webp" width="230" alt="Tiho 2.0 Horizon home screen" /> | <img src="docs/screenshots/home-amber.webp" width="230" alt="Tiho 3.0 Orbit home screen" /> |

Validation history: [1.0](docs/VALIDATION-1.0.md) · [1.1 Material 3](docs/VALIDATION-1.1.md) · [1.2 Text](docs/VALIDATION-1.2.md) · [1.3 Glass](docs/VALIDATION-1.3.md) · [1.4 Grid](docs/VALIDATION-1.4.md) · [2.0 Horizon](docs/VALIDATION-2.0.md) · [3.0 Orbit](docs/VALIDATION-3.0.md)

</details>

## Asset provenance

No Olauncher source code or resources are included. Landscape artwork and planet textures were created specifically for Tiho. Control icons are drawn in code. The **Onest** typeface is licensed under SIL OFL 1.1. Full license texts are available in app settings and in [third-party/NOTICE.txt](third-party/NOTICE.txt).
