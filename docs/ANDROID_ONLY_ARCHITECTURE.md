# Android-only architecture

## Product requirement

BlockCrazy AI Builder must run on the same Android phone as Block Crazy. A desktop computer is not a runtime dependency. The phone-side companion app is the executor; ChatGPT is the planner/orchestrator.

## Important integration boundary

A ChatGPT conversation cannot directly tap or inspect another Android app. A phone-side bridge and an explicitly authorized communication path are required. Do not claim live control until the bridge has actually been implemented, connected, and tested.

## Proposed components

1. **Android companion app**
   - Foreground service / user-visible connection state.
   - Android Accessibility Service for UI automation, subject to Android and game restrictions.
   - MediaProjection only if visual screen inspection is needed and the user grants capture permission.
   - Local job queue, pause/stop controls, execution log, and recovery after interruption.
2. **Blueprint protocol**
   - Versioned JSON blueprint with coordinates, block identifiers, dimensions, validation, and progress.
   - ChatGPT produces plans; the companion validates and executes them.
3. **ChatGPT-to-phone bridge**
   - Preferred design: authenticated outbound connection initiated by the phone to a relay/service, because inbound connections to a phone are unreliable behind mobile networks/NAT.
   - The companion must never expose an unauthenticated control endpoint.
   - If no suitable connected action/relay is available, provide an explicit import/export workflow rather than pretending the chat can reach the phone.
4. **Game adapter**
   - First investigate whether the game exposes accessible UI controls or editable world files.
   - Start with a harmless 5x5 platform proof-of-concept.
   - Prefer direct world-data editing only if the format is understood and safe; otherwise use accessibility-driven taps.
   - Do not assume Minecraft APIs, mod support, or direct memory access.

## Development and delivery

- Source code lives in this GitHub repository.
- GitHub Actions can build an Android APK in the cloud, so a PC is not required for routine builds.
- Install and test the APK on the user's phone.
- GitHub is source control/build infrastructure, not the live phone-control channel.

## Milestones

1. Confirm exact app identity/package and Android version.
2. Establish a phone-side proof of control using Accessibility on a harmless test screen.
3. Inspect Block Crazy's UI and determine whether block placement can be automated reliably.
4. Implement the blueprint executor and 5x5 in-game test.
5. Add the authenticated ChatGPT bridge and progress reporting.
6. Expand to buildings, roads, districts, and full city plans.

## Safety and reliability requirements

- User explicitly enables Accessibility and screen-capture permissions.
- Visible start, pause, stop, and emergency-stop controls.
- No destructive file modification without backup and explicit confirmation.
- Rate limits, coordinate bounds, retries, and execution checkpoints.
- Report uncertainty and failures; never report a build as complete unless verified in-game.
