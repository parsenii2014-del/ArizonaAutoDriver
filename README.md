# Arizona AutoDriver

Android app for saving and replaying supported accessibility click events.

## Current version
0.3.0 — dark dashboard, route library, local route storage, rename/delete, playback, pause/resume, stop and repeat loop.

## Build APK
Every push to `main` starts the **Android APK** GitHub Actions workflow. Download `ArizonaAutoDriver-release` from the completed run's Artifacts.

## Setup
1. Install the APK.
2. Open the app and go to Settings.
3. Enable Arizona AutoDriver in Android Accessibility settings.
4. Return to the app, start recording, switch to the target app and perform actions.
5. Return to Arizona AutoDriver and stop recording. Captured events are saved locally.
6. Select a saved route and start playback.

## Important recording limitation
Android AccessibilityService does not receive every raw touchscreen contact in other apps. This version records accessibility click/selection events exposed by the target app and replays their screen-center coordinates. Games rendered through a custom surface often do not expose those events, so a recording may contain no actions. The app reports this rather than saving a fake route. Full raw-touch capture in arbitrary games is not guaranteed by this non-root implementation.

Playback uses Android's official accessibility gesture API. It does not bypass anti-cheat or game protections. Use only where permitted by the game's rules.
