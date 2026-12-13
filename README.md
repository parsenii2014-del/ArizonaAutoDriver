# Arizona AutoDriver

Android utility for recording and replaying user-performed touch routes.

## Version 0.5.0
- Dark purple dashboard with Home, Routes and Settings tabs.
- Floating STOP + SAVE control while recording.
- Experimental touchscreen capture through Android TouchInteractionController (Android 13+).
- Captures touch-down, movement samples, release position and gesture duration.
- Re-dispatches captured gestures through AccessibilityService so the target app can receive them.
- Local route library with rename, delete and selection.
- Route editor: edit tap/swipe coordinates, timing, add steps and reorder/remove steps.
- Playback with pause, resume, stop and repeat loop.
- JSON import/export for a route or the complete library.

## Enable and use
1. Install the APK from the latest successful Android APK workflow.
2. Enable Arizona AutoDriver in Android Accessibility settings.
3. Return to the app and start recording.
4. The service temporarily requests Android touch-exploration control while recording.
5. Perform the actions in the target game. Each captured gesture is re-dispatched after capture.
6. Tap the floating STOP + SAVE control to store the route.
7. Select a route and press Repeat to play it.

## Important behavior
The raw capture mode uses Android's accessibility touch-interaction controller. It temporarily handles the physical touch stream and re-dispatches each completed gesture using Android's accessibility gesture API. This can add a small delay and may behave differently across Android builds, games, multi-touch actions and OEM accessibility implementations. The current recorder captures a single pointer path per gesture; multi-finger gestures are not yet supported. Test first in a safe area of the game. If the game does not respond normally during recording, stop recording and disable the service.

The recorder does not use root, inject input through hidden APIs, or bypass Android security controls.

## Build
Pushes to `main` trigger the **Android APK** workflow. The artifact is named `ArizonaAutoDriver-release`.
