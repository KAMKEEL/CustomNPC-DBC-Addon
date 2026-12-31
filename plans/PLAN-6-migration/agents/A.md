# PLAN-6-A: definitions (milestones 2 and 6)

Branch `p6/definitions`, off `phase-6`, checked out in the worktree `p6-definitions-ebc705`. How it works is in `core/AGENT.md` ("Numbers", "Kept, read by nothing") and `storage/AGENT.md`.

## Gaps found beyond the plan's list
- Outline `innerAlpha`, `outerAlpha`.
- A skill's `s_id`, the name scripts use: now `Skill.stringId`. The record's `name` stays the display name.

## Decided while building
- A script's `console` is kept. Its type marker (always Janino) is not: the converter's field check maps it to nothing.
- The number table is `<world>/npcdbc/numbers.json`; `Content.numbers()` returns it. Overlays have no numbers.

## For milestone 7
- Call `NumberTable.migrate` with every old number and each old `lastID` before putting a record; the place is marked in `WorldStorage.start`. `LegacyKeys.knownIds` and `keyOf` give the numbers, and the missing IDs still count for `last`.
- Write what the records default otherwise: outline alphas (1.2.1 reads a missing one as 0), aura and outline `menuName` (missing: ""), `magicDataOverride` (true without a `formMagicData` block, false with a block that lacks `Override`).
- A dev world in mode `always` that got 2.0 records before its conversion makes `migrate` throw: report it, don't fail the start.

## For the script phase
With CustomNPC+ the old editors keep counting from their own `lastID` after a conversion, as the table does for new record files, so one number can mean two things. Solve before any script method reads the table.

## State
Milestones 2 and 6 are done: `1331e2b6` and `8b3ffcbf` on `p6/definitions`, reviewed, not pushed or merged.

- `./gradlew test` and `build` pass. `worldtest.sh` passes on the second commit's code: no item differences, no `npcdbc` file changed, no `numbers.json` written.
- Its player-data differences are those the testing guide names, plus `jrmcStatusEff` and `npcdbcFormTimers` in the third run, which this branch does not write; no run on `phase-6` was made to compare.
- Not tried in a real game: a world with numbers being given (`Content Numbers = always`); unit tests cover it.
- A new test checkout's first game run had no fixtures mod and sat at the menu until the time limit; the second run was fine.
