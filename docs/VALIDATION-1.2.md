# Tiho 1.2.0 Verification — Text Interface

Date: December 8, 2026. Package `app.tiho.launcher`, versionCode 3, min SDK 26, target SDK 36.

## Changes

A monochrome text-first interface without app icons, cards, widget previews, color palettes, or graphical switches. Navigation and actions are text labels with 48 dp+ touch targets. Updated the home screen, app list, settings, favorite editor, widgets, widget picker, and onboarding. Text size and widget height are adjusted with Smaller and Larger actions. Light, dark, system, and AMOLED themes remain available.

Fresh installs default to 28 sp text size and a disabled personal note. Explicit preferences for size, note, language, and theme are preserved. Legacy palette and icon fields are still accepted from backups for compatibility without affecting the text UI. Widget bindings, favorites, and aliases are not deleted.

## Build

- Release built with R8 and signed with the same local key. v2/v3 signatures verified.
- APK SHA-256: `3a25e74423e3ad632a383450e24ff8a7e44447e42b3c876a30f02c22a409d376`.
- 7 search unit tests: 0 failures and 0 skipped.
- Lint release: 0 errors, 8 warnings (synchronous preference writes, tool/Android versions, manifest/icon attributes).
- Build log: `artifacts/text-build.log`.

## UI verification

Run on a dedicated Android 15 emulator (720×1280, 280 dpi).

- Upgrading over 1.1 preserved favorites, language, and the active Google Clock widget.
- Text settings: toggling the clock off/on, changing and restoring text size, switching light and dark themes.
- Keyboard search: results remain visible while bottom navigation hides; Back dismisses the keyboard without losing results and then returns home.
- Favorites: text actions to add, remove, and reorder; launching Camera by name and persisting favorites after process death.
- Real Google Clock: resizing and restoring height via text actions; persisting the new size and launching the provider app on tap.

Logs: `artifacts/text-controls.log`, `artifacts/text-favorites.log`, `artifacts/text-capture.log`. All three scripts passed. Eight screenshots of the Russian UI were captured and reviewed: home and search in both themes, settings, favorite editor, widgets page, and widget picker. Files were saved alongside the APK in `~/inbox/tiho-text/`.

A System UI ANR appeared during cold emulator boot. After selecting Wait, the system UI recovered and subsequent checks continued. No `AndroidRuntime` errors appeared in the crash buffer.

## Limitations

Third-party widgets and Android system dialogs keep their own appearance. Google Clock is used as a real widget example; its clock face is not part of Tiho's theme.

Version 1.2 was not tested on physical phones or OEM skins. Android 8 checks and process-death widget recovery scenarios from 1.1 were not re-run for this UI iteration. History: [version 1.1](VALIDATION-1.1.md), [version 1.0](VALIDATION-1.0.md).
