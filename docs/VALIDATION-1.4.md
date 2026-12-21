# Tiho 1.4.0 — Icon Grid and Compact Dock

Date: December 8, 2026. Package `app.tiho.launcher`, versionCode 5. Android 8.0+, target SDK 36.

## What changed

- Home screen: four-column grid, labels below icons, clock and date over full-screen gradient wallpapers. No unified favorites card. The Edit button opens order management.
- Adaptive icons use a rounded-square shape with original app layers. Work-profile badges and pinned shortcuts preserve their system appearance.
- Compact glass dock: Home, Widgets, Search, Settings. Actions have TalkBack labels and long-press tooltips with no permanent text captions in the dock.
- The app library also uses a grid. Long-pressing an icon opens a menu to add to home, rename, hide, or open app info.
- Menus and dialogs open as bottom sheets. Settings uses a neutral background, compact groups, and green switches.
- Light, dark, system, and AMOLED themes; transparency and motion toggles preserved. No continuous idle animations.
- Removed Material Components from dependencies; uses Android Views and AndroidX AppCompat 1.7.1. Transitive Kotlin libraries are aligned via BOM 1.8.22.
- Legacy text size maps to label sizes of 11–18 sp; stored value `28` corresponds to `12 sp`. With enlarged system font scaling, the grid switches to three columns. Favorites, aliases, and widget bindings are preserved.

## Verification

- Release built with R8 and signed with the same local upgrade key.
- APK SHA-256: `ac850dd018c2f3282037a5e5a4cc6289112604396eb2103dcb8b5482c374f6af`. Size: 709,931 bytes.
- 7 search unit tests: passed.
- Lint release: 0 errors, 9 warnings. Build log: `artifacts/ios-build-delivery.log`.
- 31 Android state and lifecycle checks: passed. Uses isolated test preferences.
- The first instrumentation run timed out while Tiho was set as the default home app. Re-running after temporarily switching to the system launcher succeeded; Tiho was restored as home for UI tests. Logs: `artifacts/ios-state-checks.log`, `artifacts/ios-state-retry.log`.
- UI script `scripts/ios-smoke.py`: passed. Verified favorite preservation, adding/removing via icon menu, grid layout, keyboard search with Back handling, transparency and motion toggles, favorite reordering, app launch, resizing and tapping the real Google Clock widget, and persistence after restart. Log: `artifacts/ios-ui.log`.
- On the final APK, checked 200% system font scale (three-column grid, settings) and landscape navigation. The home screen scrolls in landscape. Emulator settings were restored afterward. Script and log: `scripts/ios-layout.py`, `artifacts/ios-layout.log`.
- `scripts/capture-ios.py` saved 10 screenshots of the final APK. `scripts/record-ios.py` recorded ~16 seconds of real transitions at 720×1280 with system animations temporarily enabled and restored afterward.
- Final crash buffer is empty and no ANRs occurred after emulator boot. Logs: `artifacts/ios-final-crash.log`, `artifacts/ios-final-anr.txt`.

## Verification boundaries

Run on a dedicated Android 15 emulator (720×1280, 280 dpi). This design was not tested separately on physical phones or OEM skins. Android system screens and third-party widget content keep their providers' styling. The demo uses a real Google Clock widget. Emulator video does not measure phone frame rate.

History: [1.3](VALIDATION-1.3.md), [1.2](VALIDATION-1.2.md), [1.1](VALIDATION-1.1.md), [1.0](VALIDATION-1.0.md).
