# SkipEasyCombat

These instructions apply to this repository, including when it is opened without the parent mod workspace.
The workspace `AGENTS.md` one folder up still governs releases, packaging, Git identity and communication.

## Venolio

Tasks, history and test lists: the **SkipEasyCombat board** in the author's Venolio app (space Local
files, page Starsector mods), database `9bfa29f6-4650-4529-b063-49b0290ab361`. Working rules and
game API notes: **Claude Information** (database `403b0ef6-5c01-4432-a3d3-5e6384ec98c2`), starting
with "Start here: working on Starsector mods through Venolio". Ticket ids start with SEC; find a ticket
by its title. The Venolio tools (`mcp__venolio__*`) are deferred: load them with ToolSearch first.

## Build

`./gradlew releaseZip` compiles against the game and LunaLib (`gradle.properties` names the game
folder), runs the checks and writes `SkipEasyCombat.zip` in this folder.

## Rules

- No code from More Military Missions: its archive has no licence. Only the idea is shared.
- No skip option when the enemy has a Tesseract (author, 2026-12-26).
- Nothing of this mod goes into the save: transient scripts only.

## Layout

- `src/skipeasycombat/SkipEasyCombatModPlugin` - entry point: loads ships.json, adds the transient script.
- `SkipScript` - watches each frame for the pre-battle screen. `SkipOption` - the option, the picker, the checks.
- `DialogWrapper` - stands in for the fleet dialog while the option shows, passes everything else on.
- `Grading` - strength of a ship and a side, never-skip rules, bounty and quest detection.
- `VanillaPursuit` - the game's autoresolved pursuit, copied, plus `destroyAll`: no enemy ship gets away (author, 2026-12-26).
- `data/config/skipeasycombat/ships.json` - hand-set ratings and the never-skip list.
- `design/ship-strength.html` - the dropped stats formula. Not used.
