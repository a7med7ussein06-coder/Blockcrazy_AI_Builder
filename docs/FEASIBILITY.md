# Feasibility Investigation

## Why this phase comes first

The project targets Block Crazy on Android. Similar demonstrations in Minecraft do not prove that Block Crazy has the same modding, scripting, command, or world-editing capabilities.

## Questions to answer

### Game identity
- Exact Play Store title and developer
- Package/application ID
- Installed version
- Whether the game is online or offline during building

### World access
- Does the game provide official world export/import?
- Are worlds stored as files accessible to the user?
- Is the file format documented or independently understood?
- Can a copied world be restored after an experiment?

### Automation
- Can the game be controlled through Android accessibility services?
- Can touch input be automated reliably on the user's device?
- Can the camera, movement, hotbar, and block placement be observed and verified?
- Are there game rules or terms that restrict automation?

### Device constraints
- Android version and device model
- Available storage and memory
- Whether a computer is available (optional, not assumed)
- Whether the user is willing to use a local helper app or Android debugging setup

## Candidate implementation routes

1. **Official import/API** — preferred if the game supports it.
2. **World-file editing** — only if the format is accessible, understood, and safely testable on a copy.
3. **Android UI automation** — fallback; likely slower and more fragile because it depends on screen geometry and game state.
4. **Hybrid** — AI creates a blueprint, deterministic code validates it, and an execution adapter performs the actual build.

## First proof of concept

Build a small 5×5 flat platform in a test world. The proof must demonstrate:
- predictable placement order,
- correct block selection,
- recovery from a missed tap,
- a way to detect completion,
- no damage to the user's main city/world.

## Current conclusion

No execution method has been verified yet. Do not promise direct AI control until one of the routes above passes a real test.
