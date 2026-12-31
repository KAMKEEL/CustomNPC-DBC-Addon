# PLAN-6-MAIN notes

## Gap analysis, 2026-12-31 (read in the code, nothing run)

Records already hold and use: forms (rules, stats, links, stacks, mastery links, looks), auras, outlines, overlays without scripts, skill definitions, and a player's unlocks, mastery, selections, form wheel of records, heat and timers (under new tags).

No place yet: categories, tags, aura and outline `menuName`, `formMagicData`, overlay scripts, player form colours, DBC entries in the form wheel, `SelectedDBCForm`, profile slots. NPC data, ability stats and conditions, effects, bonuses, abilities and script numbers stay with the old system.

Blockers:
1. Record player files are per UUID: all profile slots would share them.
2. NPCs, conditions and scripts hold int IDs that only the old controllers resolve. No ID table is saved; `core/legacy/LegacyKeys` has no caller.
3. `PlayerRecords.set` grants the record and `remove` drops its values; 1.2.1 keeps mastery of forms a player no longer has.
4. Player form colours have no home; `isCustomizable` does nothing for records.
5. With CustomNPC+, `Content System = auto` means `old`, so migrated data is unused until the switch changes.
6. Record skills are only used by their command; their mind cost is not counted.

Values some records clamp on read (aura size, alpha and intensity, outline ranges, overlay alpha, furType, skill maxLevel) can differ from old out-of-range values. The migrator must write `formSize`, `keepOriginalSize`, aura `type` and `copyDBCSuperformColors` explicitly.

Small stale things seen: `core/AGENT.md` says lists have no `Field`; the `Content System` config comment says only player outlines follow it.

## Issues already noted in earlier plans, 2026-12-31 (asked for by the owner)

Before data can be copied completely:
- Profile slots, mastery without ownership, the number table, player form colours (above).
- Mastery: a character reset that keeps masteries drops the level with the form (5F2a); 1.2.1 saves a linked level for a form the player lacks, records do not (5F4).
- `formMagicData` has no place in a record (PLAN-5, 5F4).
- Scripts can store NaN or infinite numbers in an old form, which a record refuses (5F1).

Before records can replace the old system (not needed for a copy):
- Mind of skill records is not counted by DBC, so it can be spent twice (5D, left by the owner).
- Record forms: no hitbox scaling; without CustomNPC+ no built-in overlays or ki bar colour; a player's own colours not applied (5F3).
- No phase reconnects the legacy script methods to records (PLAN-5, Later).
- Form wheel holds no DBC forms; no client menu for skills.
- The owner has not tested record forms yet (open-checks).

Migrate as stored, rework later: mastery links "one way / two way"; the possible destroyer ki damage bug; values that `FormMastery.setMulti` wrote into other fields for lack of `break`s (5F1).

## Also before records can replace the old system (read 2026-12-31, not run)
- `ConditionForm` checks a player's old `currentForm` and `unlockedForms`, which nothing updates while records are live: abilities would judge by the state at the switch.
- Old editors, commands and scripts keep writing old data, which players then don't see.

## State, 2026-12-31
Design approved; storage gaps are being built. Code branch `phase-6` is local only, cut from `phase-5` at `fbfebe0a`. Helpers: PLAN-6-REVIEW `local_cf31e55b-1440-412e-9f59-b791cb5163ec`, A `local_6fa8b027-45b4-4d8a-ba5d-33cd5f978bc0`, B `local_70ecf5e7-7b99-4ae6-a206-d7d51059e08c`. Next for MAIN: check their diffs and tests, merge into `phase-6`, run the checks, ask the owner before pushing code.

A and B are done. Trial merge `p6/merge-check` (`84470a03`, checkout `../npcdbc-p6-merge`): build, 188 unit tests, suite, worldtest and formplay with and without CustomNPC+ pass. The `jrmcStatusEff` and `npcdbcFormTimers` differences show on `phase-6` too. The owner approved: `phase-6` is at `84470a03` and pushed. Still to do: make `worktree.sh` build the fixtures classes (`-Pfixtures` must be set), since a fresh checkout's first run hangs without them.

2026-12-31: the owner said "Do all steps, i trust you": build the rest of PLAN-6 and merge and push `phase-6` as each part passes, without asking between. C is `local_e024c5e5-9c01-4580-a905-c60fba754e6a`.

2026-12-31: milestones 2 to 9 are on `phase-6` (`d41cebf8`, pushed), with the converted-world fixtures. Milestone 10 waits for the owner to try the kept world (`../npcdbc-p6c`, world `s_convert`, see `agents/C.md`). Open parity gap seen there: record forms don't draw a player's own form colours.

2026-12-31: milestone 11 (own form colours) is on `phase-6`, pushed. Open: a record form does not resize the hitbox (the owner accepted that in 5F3, not yet asked again); seeing another player's colours is untried; one `convertplay` run ended with two mastery values too high (16.27 for 10.54 and 13.5), not reproduced, cause unknown.
