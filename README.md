# Arizona AutoDriver

Android prototype for creating and replaying a sequence of screen taps.

## Build APK
Every push to `main` starts the **Android APK** GitHub Actions workflow. You can also run it manually from the Actions tab. Download `ArizonaAutoDriver-debug` from the completed run's Artifacts.

## Setup
1. Install the debug APK on your Android device.
2. Open Arizona AutoDriver.
3. Open Android Accessibility settings using the button and enable Arizona AutoDriver.
4. Add screen coordinates and timing, then test with a harmless route.

## Current limitations
- Android AccessibilityService dispatches gestures only after the user explicitly enables the service.
- This prototype does not capture arbitrary raw touches inside another app. Coordinates must be entered manually.
- It currently replays single-pointer taps/holds sequentially.
- Simultaneous multi-touch, route import/export, persistent route storage, looping, and game-state detection are not implemented yet.
- No anti-cheat bypass is included. Check the game's rules before use.
