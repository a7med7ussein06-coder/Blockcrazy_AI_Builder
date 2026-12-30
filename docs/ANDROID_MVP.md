# Android MVP 0.1

## Implemented in this milestone
- Native Android application shell written in Kotlin.
- Share-intent entry point for receiving a JSON blueprint.
- Local validation of required fields, dimensions (1..128), and a 10,000-block cap.
- Accessibility service declaration with gesture capability, requiring explicit user enablement.
- GitHub Actions workflow that builds a debug APK in the cloud.

## Not implemented yet
- No automated taps or block placement are executed.
- The ChatGPT conversation is not directly connected to the phone app. This MVP accepts a blueprint through Android Share; a secure remote command channel is a later milestone.
- Game-specific control coordinates, block selection, camera movement, and verification are unknown.
- The reported game package ID still needs on-device confirmation.

## Next milestone
1. Install the APK on the same Android device.
2. Confirm the accessibility service can be enabled.
3. Detect the foreground game package and inspect the visible UI.
4. Add a calibration screen for touch targets and camera orientation.
5. Test one reversible placement in a disposable world before enabling batches.

## Build
GitHub Actions builds `app-debug.apk` on pushes to Android source/configuration files or via manual workflow dispatch.
