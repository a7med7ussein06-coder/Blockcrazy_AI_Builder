# BlockCrazy AI Builder

A research and development project exploring ways to turn natural-language building plans into repeatable construction actions in the Android game Block Crazy.

## Project goal

Let a player describe a building or city feature, convert that description into a structured block layout, preview it, and then execute it in-game with as little manual block placement as possible.

## Important constraint

We have not yet verified that the target game exposes a modding API, world-file format, import/export feature, or safe automation interface. The project will not assume that direct world editing is possible. The first milestone is a feasibility investigation on the exact Android game/version and device.

## Planned workflow

1. Describe — the user gives a building brief and constraints.
2. Plan — an AI planner produces a structured, grid-based blueprint.
3. Validate — a local deterministic engine checks dimensions, block IDs, bounds, and placement order.
4. Preview — show the footprint and construction layers before execution.
5. Execute — use the safest supported route: official import/API if available; otherwise carefully tested Android UI automation.
6. Verify — compare the resulting screen/world state with the plan and report errors.

## Architecture (initial proposal)

- specs/ — project requirements and feasibility findings.
- blueprints/ — example machine-readable building plans.
- schemas/ — JSON schema for blueprint files.
- docs/ — architecture, device setup, and test notes.
- Future Android companion app / local execution service, selected only after feasibility testing.

## Current status

Phase 0 — feasibility and requirements. No game-control implementation is claimed to exist yet.

## Safety and reliability

- Never run destructive actions without a preview and user confirmation.
- Keep a recoverable copy of any editable project/world data before testing.
- Prefer official game features and documented interfaces.
- UI automation is fragile: screen layout, camera angle, hotbar selection, and touch timing must be calibrated and verified.

## Next steps

1. Identify the exact game listing, package name, version, and available build/import features.
2. Determine whether the game stores worlds in accessible files and whether those files are documented.
3. Test Android interaction options on the user's device.
4. Select an implementation route based on evidence, then build a tiny proof of concept (for example, a 5 by 5 platform).
