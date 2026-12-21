# Tiho 1.3.0 — Glass Interface

Date: December 8, 2026. Package `app.tiho.launcher`, versionCode 4, min SDK 26, target SDK 36.

## Changes

- Original procedural background in pearlescent light and graphite dark themes. System and AMOLED themes remain available.
- Glass panels with blurred backdrops, thin light borders, and soft shadows; app icons; unified favorites panel; floating bottom navigation.
- Native press, screen-transition, and tab-selection animations. Bottom bar height respects system font scaling. No continuous idle animations.
- Transparency and motion toggles; system disabled-animation settings are respected. Only the cached built-in backdrop is blurred while content and text stay sharp.
- Updated search, settings, widgets, widget picker, favorite editor, onboarding, and app icon. UI icons are drawn in project code.
- Mapped the legacy list size scale onto denser label typography: stored value `28` corresponds to `20 sp` in the new UI. Favorites, aliases, and widget bindings are preserved.
- Backups include transparency and motion settings; older backups without those fields restore cleanly. Invalid new fields do not trigger partial imports.

The first run uncovered a late list refresh after Activity destruction (`RejectedExecutionException`). Lifecycle guards were added before dispatching background work, including external Activity results; the regression is covered in Android instrumentation.

## Build and automated checks

- Release built with R8 and signed with the same key. v2/v3 signatures verified.
- APK SHA-256: `f67d053ca39f6b51cbffdc730a397fa3f1f916369cd9e56d0accbe9f0209eb08`.
- 7 search unit tests: 0 failures and 0 skipped.
- 31 state and lifecycle checks on Android 15: passed. Uses isolated preferences so real favorites and widgets are untouched. Instrumentation ran on a debug APK built from the same source, followed by installing the final release APK.
- Lint release: 0 errors, 9 warnings. The new `GlassDock` is created programmatically without an XML constructor; other warnings cover synchronous writes, tool/Android versions, and resource attributes.

Logs: `artifacts/glass-build.log`, `artifacts/glass-state-checks.log`.

## UI verification

Final release script: `scripts/glass-smoke.py`; native transition recording: `scripts/record-glass.py`. Screenshots and video were captured from the real app on a dedicated Android 15 emulator (720×1280, 280 dpi).

Passed: preserving favorites on upgrade, transparency and motion toggles, keyboard search with Back handling, pinning/unpinning favorites, reordering, launching an app, resizing the real Google Clock widget and opening its provider on tap, widget picker, light/dark themes, disabled system animations, and persistence of favorites and widget bindings after process stop/restart. The first run was interrupted by an emulator stop; the remaining steps finished after restarting. Logs: `artifacts/glass-ui-before-emulator-stop.log`, `artifacts/glass-ui-resumed.log`.

At 200% system font scale, navigation, search, and settings remain usable; in landscape orientation, navigation and the app list work properly. Emulator settings were restored afterward. Script: `scripts/glass-layout.py`, log: `artifacts/glass-layout.log`.

Saved 9 screenshots and an ~16-second dark-theme transition video at 720×1280. System animation scale was temporarily set to 1 during recording and then restored. After boot and relaunching the final APK, the remaining script completed with no new ANRs and an empty crash buffer. Logs: `artifacts/glass-final-crash.log`, `artifacts/glass-final-anr.txt`.

## Verification boundaries

Third-party widget styling and interactivity are controlled by their providers. A real Google Clock widget was used in the demo.

Physical phones, OEM skins, and the new visual design on Android 8 were not tested separately. The host encountered memory pressure and emulator interruptions during testing. On cold Android 15 boot, a launcher ANR occurred simultaneously with ANRs in System UI, Google Play Services, and the keyboard. The dump showed the launcher thread waiting on system `HardwareRenderer` with 86.8% emulator CPU pressure. This indicates host/emulator overload, though it does not replace startup testing on physical hardware. Dump saved to `artifacts/glass-anr-detail.txt`. Subsequent UI runs occurred after full boot. Emulator video does not measure smoothness on a physical device.

Compositional reference: [Android — Launcher, Carlos Costa](https://dribbble.com/shots/26325315-Android-Launcher). None of its images or code are included in the app.

History: [1.2](VALIDATION-1.2.md), [1.1](VALIDATION-1.1.md), [1.0](VALIDATION-1.0.md).
