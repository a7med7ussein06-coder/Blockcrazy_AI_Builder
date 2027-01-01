# Android game adapter status

The Android Accessibility service is now an actual observation and gesture-adapter layer:
- tracks the foreground package and window class;
- snapshots a bounded set of visible accessibility nodes when Block Crazy is active;
- exposes a serialized tap/swipe queue guarded by target-package and screen-bound checks;
- clears queued commands when the user leaves the game or Android interrupts the service;
- provides an emergency queue-clear action in the companion app.

## Important boundary

This is not yet a ChatGPT network bridge and it is not yet a block-placement executor. The game's camera, hotbar, interaction mode, screen coordinate mapping, and placement feedback have not been calibrated. Sending guessed gestures could damage the user's build, so blueprint execution remains disabled.

A live ChatGPT-to-device bridge also requires a reachable authenticated relay or a supported connector endpoint. GitHub Actions is only the build pipeline; it is not used as a live control channel. Do not embed relay credentials in the APK.

## Next implementation milestone

Implement the authenticated relay contract and phone-side foreground connection service, then add a game-specific control profile and verified placement routines. The relay endpoint and authentication method must be provisioned before the network client can connect.
