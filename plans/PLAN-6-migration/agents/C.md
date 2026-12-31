# PLAN-6-C: conversion (milestones 7, 8, 9)

Branch `p6/conversion`, off `phase-6`, checked out in the worktree `p6-conversion-3eec4f`. How it works is in `migration/AGENT.md` (`src/core/java/kamkeel/npcdbc/migration`).

## Decided
- Form timers and heat (MAIN, 2026-12-31): the conversion writes no old player file, so they wait in each profile slot's player data (`carriedTimer`, `carriedHeat`) until the slot is played with records live; `form/CarriedState` then moves them into the player's tags, where a tag that holds something wins.
- 1.2.1's current aura is the `aura` selection. Its selected aura is kept in `own.selectedAura`, which nothing reads.
- A selected custom form wins over a selected DBC form, which then goes to `own.selectedDbcForm`: with a custom form selected, DBC's own ascend is off.
- A selected outline is also owned, as 2.0 expects and 1.2.1 had no unlocking.
- Which player file is read follows CustomNPC+'s `DatFormat`; `Conversion.run` takes it as a parameter.
- What has no old number gets an ID derived from its file, so a later run knows it again, also if deleted.

## For the rollout
- Nothing calls `Conversion.run`. The place is marked in `WorldStorage.start`, before `numbers.assign`; records and deletions must be loaded.
- The report is only returned. Saving or showing it is still to decide.
- A player file that exists is never converted over, so a player who played 2.0 before the conversion keeps 2.0's data.

## Not kept, each reported
- `requiredForm` of race 12: 1.2.1 never compared it.
- Skill costs above level 10.
- Kept in the file but limited when read: overlay alpha above 1.

## Not converted, because 2.0 still reads it from the old files
Bonuses, flight settings, DBC's own values.

## Gaps
- No 1.2.1 world has an overlay script, and 1.2.1 has no way to create one short of code, so no world was added. A hand-built case in `ReadingTest` covers the format.
- `core/legacy` and `storage`: the conversion added `FilePlayerStore.saved`.

## Traps
- After a partial recompile `build` can fail with "The mixin processor wrote no refmap"; `./gradlew compileDbcJava --rerun` fixes it.

## State
Milestones 7, 8 and 9 are done: `17cb2d9c`, `8274b78d` and `ebffa7ea` on `p6/conversion`, reviewed, not pushed or merged.

- On `ebffa7ea`: `test` and `build` pass, `suite.sh` passes (211 unit tests, the 1.2.1 worlds, screens, dedicated server and join, 0 errors), `formplay:s_combat` passes with and without CustomNPC+.
- Only unit tests move carried timers and heat into a player; no game run plays a converted world. Milestone 10 should convert one and play a timed form.
- In a new test checkout, start no game run while the preparation build is still going; the first single-player run then sat at the menu, as A saw.
