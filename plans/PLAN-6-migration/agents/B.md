# PLAN-6-B notes

## Decided
- A character reset clears a player's own form colours, as 1.2.1's `resetChar` does (MAIN, 2026-12-31). Colours stay when a form is only removed or not owned.
- Data saved before any profile slot was named goes to the first one named, so 2.0 files from before slots, and players of a server that gets CustomNPC+ later, keep it in the slot they play.

## Limits, for MAIN
- A CustomNPC+ profile rollback restores its slots, not DBC's records of them.
- A temporary clone (negative slot) is gone from CustomNPC+ after a restart, while DBC keeps its data until a slot with that number is made again.

## Done
- Milestones 3, 4 and 5 are on `p6/player-data`, ending at `f1f33464`, reviewed, not merged or pushed.
- Checked at that head: build, suite (179 unit tests) and servertest clean, formplay:s_combat with and without CustomNPC+. Combat before and after differ only by the new mixin; worldtest has no item or `npcdbc` file differences (run one commit earlier; only fixtures changed since).
- Milestone 5 is storage and sync only: no screen or request puts a DBC form on the wheel yet, and DBC's ascend does not read the selection. Form colours are not applied to drawing.

## Traps
- CustomNPC+ locks a profile until its save thread finishes, so a switch in the tick of a create or clone is refused. A fixture needs a tick between profile changes.
- A first fixtures run in a fresh checkout hung before our mod loaded; `./gradlew fixturesClasses downgradeFixturesClasses` first fixed it.
- On Windows the scripts in `tools/testing/` need `PYTHON=py`.
