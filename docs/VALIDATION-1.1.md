# Tiho 1.1.0 Verification — Material 3

Date: November 28, 2026. Package `app.tiho.launcher`, versionCode 2, min SDK 26, target SDK 36.

## Changes

Migrated the UI to Material Components 1.13.0 and AppCompat: MaterialButton, BottomNavigationView, MaterialSwitch, MaterialAlertDialog; Material icons, M3 color roles, and Android dynamic palettes. Updated home screen, search, widgets, settings, onboarding, and app icon. Explicit user preferences are preserved; fresh installs default to icons enabled and 24 sp text size.

RemoteViews use a separate platform context so the Material inflater does not replace standard views inside third-party widgets. The system Back action uses the AndroidX dispatcher.

## Build and automated checks

- Release built with R8 and signed with the same local key; v2/v3 signatures verified. APK SHA-256: `49853bfffadafecdae28e162dfdb9d1c75fd9e95e8e660f83798cddac39775f1`. Also recorded in `artifacts/SHA256SUMS`.
- 7 unit tests: 0 failures and 0 skipped.
- 26 Android storage checks: passed on a debug build sharing the same `Store`.
- Lint release: 0 errors, 12 warnings. No new global suppressions.
- The APK is not debuggable and has no `INTERNET` permission. Material/AndroidX adds an internal signature-level permission for non-public dynamic receivers.
- Upgrading over the previous design preserved favorites, aliases, widgets, language, and theme.

## Android 15 verification

- Basic flow: favorites, search, launch, rename, search by previous name, hide/restore, and persistence after process death.
- Widgets: real RemoteViews taps, updates, restart, home placement, height adjustment, canceling configuration, completing mandatory configuration after process `SIGKILL`, and removal.
- Restoring an existing widget after isolating the platform inflater.
- Real Google Clock widget: choosing a clock face in the provider app, rendering in the launcher, launching Clock via `PendingIntent`, and reconfiguring from the widget menu.
- Pixel comparison of the real clock container: manual Sage/Plum palettes change colors, and returning to Material You restores the system palette.
- System Back button: exiting settings, dismissing the keyboard while keeping search results, and returning home. Search keeps results visible with the keyboard open.
- Collection widget with `RemoteViewsService`: inner list scrolling without page interception and outer page scrolling from margins.
- Russian/English interfaces, system font scale 1.5, and landscape orientation; screenshots reviewed. After an emulator stop, orientation checks continued on a restarted instance. Scroll gestures in the test script were adjusted for new row heights.

Logs: `artifacts/material-basic.log`, `material-widgets.log`, `material-widget-repair.log`, `material-state-checks.log`, `material-upgrade.log`, `material-palettes.log`, `material-scroll.log`, `material-appearance.log`, `material-landscape.log`, `material-clock-widget.log`.

## Android 8 verification

The final release APK was installed over 1.0 on a dedicated AOSP API 26 emulator. Favorites, alias, and active widgets were preserved. Verified the baseline M3 palette without Material You, light and dark themes, search results with the keyboard open, and rendering of existing RemoteViews. Log: `artifacts/material-api26.log`.

## Limitations

Physical phones, OEM skins, and arbitrary widget providers were not tested. Dynamic palettes depend on Android/OEM support; other devices fall back to the baseline M3 palette. Third-party widget appearance is controlled by each provider app.

Historical 1.0 checks: [VALIDATION-1.0.md](VALIDATION-1.0.md). They do not replace verification of the new UI.
