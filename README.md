# Arizona AutoDriver

Android utility for building, managing and replaying accessibility-based action routes.

## Version 0.4.1
- Dark purple dashboard with Home, Routes and Settings tabs.
- Floating **STOP + SAVE** control while recording.
- Local route library with rename, delete and selection.
- Route step editor: edit coordinates, hold duration and delay; add taps or swipes; reorder and remove steps.
- Playback with pause, resume, stop and repeat loop, including a floating pause/stop control over the game.
- JSON import/export for a route or the complete library.
- Route playback uses Android AccessibilityService gesture dispatch.

## Install and configure
1. Install the APK from the latest successful **Android APK** GitHub Actions run.
2. Open Settings in the app and enable Arizona AutoDriver under Android Accessibility settings.
3. Return to the app and tap **Start recording**.
4. Switch to the target app. The floating **STOP + SAVE** control remains available on top.
5. Tap it to save the captured route. Choose the route in the library and press **Repeat** to play it.

## Recording behavior
The current recorder stores accessibility click, selection and long-click events exposed by the target app. It does not silently intercept or replace raw touchscreen input. Some games draw their entire interface in a custom surface and expose no accessibility click events; in that case the recording may be empty. The editor can still create tap and swipe steps manually. Playback dispatches the stored gesture coordinates through Android's accessibility API.

## Build
Pushes to `main` trigger the **Android APK** workflow. The artifact is named `ArizonaAutoDriver-release`.
