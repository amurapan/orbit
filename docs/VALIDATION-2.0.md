# Tiho 2.0.0 · Horizon Verification

Package `app.tiho.launcher`, version code 6. Min API 26, target API 36. The UI was tested on Android 8.0 and Android 15 emulators. This version has not yet been tested on a physical phone.

## Build and upgrade

- On JDK 17, `:app:assembleRelease`, `:app:assembleDebug`, `:app:assembleDebugAndroidTest`, `:app:testDebugUnitTest`, and `:app:lintRelease` succeeded. The release APK enables R8 and resource shrinking.
- Verified APK alignment and v2/v3 signatures. Certificate SHA-256 matches version 1.4.0. The APK checksum is stored in `SHA256SUMS` next to the APK.
- On Android 15, upgrading over 1.4.0 ran without clearing data. The five-app order, Russian locale, and previously bound Google analog clock widget were preserved. Test build signing matched the release key. The installed APK checksum matched the packaged file.
- Android Lint finished with 0 errors and 9 warnings. Four cover synchronous preference writes during widget binding updates and restore. The others concern target SDK, Gradle/Kotlin BOM versions, the Android 13 back attribute, and the monochrome icon. On Android 13+, the monochrome icon is defined in a separate `mipmap-anydpi-v33` resource.

Certificate SHA-256 fingerprint:

```text
5b2fc871bec0ce5abadd88a85f5d1199e9bedb691f1b89dd7c6335678a4706f2
```

## Default launcher

After an emulator restart between test builds, Pixel Launcher temporarily became the default home app. From Tiho's home menu → "Set as default", the choice was confirmed in Android's system dialog. `horizon-default.py` passed both before and after a full emulator reboot. In both cases Android resolved `app.tiho.launcher/.MainActivity` for `HOME`, pressing Home from system settings opened Tiho, and the default-launcher prompt disappeared.

## Automated checks

- 11 JUnit search tests: verified exact match priority, word prefix, original name after rename, diacritics, Cyrillic, transliteration, and keyboard layout mapping.
- All 64 `StateChecks` assertions passed on debug builds for Android 8.0 and Android 15 using isolated preferences, real Android JSON, and `SharedPreferences`. Covered initial app seeding, intentionally empty favorites, ordering, work-profile exclusions on test data, restoring legacy backups, rejecting corrupted files without partial writes, widget bindings, EXIF photo rotation, and late refresh after Activity recreation. A separate test measures Russian labels inside 58–73 dp cells and checks that they fit without clipping on a shared baseline.
- On clean Android 8.0, first launch picked Phone, Messaging, Gallery, Camera, and Calendar. On Android 15 with Google APIs, it picked Phone, Messages, Chrome, Photos, and Camera. Initial picks are chosen from installed packages and never override manual selection.

## Release build UI

Checks ran throughout the 2.0.0 cycle. After the general suites, home label layout changed; instrumented tests, multi-width checks, and screenshot reviews were added for it.

| Script | Verified |
| --- | --- |
| `horizon-fresh.py` | Clean install, no mandatory onboarding, grid and list, calendar without external widgets, widget picker, wallpaper/language/theme switching |
| `horizon-actions.py` | Opening alarms and calendar, drag reordering, rename, search by original name, hiding and restoring Gmail |
| `horizon-smoke.py` | Gestures, keyboard, search, camera launch, switching library view, calendar, multi-select, order persistence after restart, canceling wallpaper change, and appearance settings |
| `horizon-widgets.py` | Configuration and cancellation, widget clicks, resizing, reconfiguring, moving, removal, inner widget list scrolling, external pin requests |
| `horizon-files.py` | System file picker, preview and cancel, background persistence after deleting the test original and restarting, JSON export/restore, preserving clock binding |
| `horizon-names.py` | Five apps with Russian names at widths of 320, 340, 360, 390, and 411 dp |
| `horizon-layout.py` | 720×1280 at 340 dpi, 1280×720 at 280 dpi, 720×1500 at 280 dpi with 155% font scale, and 1080×2340 at 420 dpi |

At 155% system font scale, the five apps wrap into two rows. Element bounds and absence of overlap between search/widget buttons and favorites were checked separately.

## How to reproduce

Build commands are listed in [README.md](../README.md). For instrumentation tests, use a dedicated emulator with the system launcher as default and debug APKs built together. Leave system font scale at 100% and default Tiho label sizes for the typography test. Release and debug signing keys differ.

```bash
./gradlew "-Dorg.gradle.java.home=$JAVA_HOME" :app:assembleDebug :app:assembleDebugAndroidTest :widget-fixture:assembleDebug
export ANDROID_SERIAL=emulator-5560
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w app.tiho.launcher.test/app.tiho.launcher.StateChecks
```

UI scripts require a dedicated AVD whose name starts with `Tiho_`. The scripts use Python 3, ADB, and UI Automator. They modify test favorites, appearance preferences, and widgets. The layout script temporarily changes display size, density, and font scale and restores them on exit. Screenshots and hierarchy dumps are saved in `artifacts/`.

`python3 scripts/horizon-fresh.py` expects a clean English-locale instance. `horizon-names.py` expects a clean Google APIs install with Russian system locale and default font scale. Other scripts expect a dedicated Android 15 setup with English system locale, Russian Tiho UI, dark menus, Google system apps, and Tiho set as home. Favorites hold Calendar, Camera, Clock, Contacts, and Chrome, with Google Clock's Analog widget on the widgets page. Third-party provider checks require `widget-fixture/build/outputs/apk/debug/widget-fixture-debug.apk`, which is excluded from the main APK.

```bash
python3 scripts/horizon-default.py
python3 scripts/horizon-actions.py
python3 scripts/horizon-smoke.py
python3 scripts/horizon-widgets.py
python3 scripts/horizon-files.py
python3 scripts/horizon-layout.py
```

## Screenshots and video

All 19 screenshots were captured with Android `screencap` on a dedicated Russian-locale Android 15 emulator at 1080×2340. Screen Time and Stopwatch widgets were added through Android's standard dialog for widget pages. Raw PNGs are stored in `screenshots/`. Video was captured with Android `screenrecord` with animations enabled, converted to H.264 at 30 fps with the final frame held for 1.5 seconds (28 s duration, 720×1560). All 840 frames decoded cleanly. `index.html` opens the gallery offline without a server. In Chromium, all 19 screenshots, zoom, keyboard navigation, and wrap-around were checked across seven widths from 320 to 1180 px.

## Verification boundaries

Managed work profiles, OEM skins, vendor-specific permissions, large sets of third-party widgets, and battery usage on physical hardware were not tested. Moving to another phone may cause Android to re-prompt for widget permissions. Backup JSON excludes personal photos and system widget IDs.
