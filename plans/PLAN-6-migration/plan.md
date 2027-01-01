---
id: PLAN-6
title: Migration of 1.2.1 data
status: finished
owner: somehussar
agent: PLAN-6-MAIN
created: 2026-12-31
started: 2026-12-31
finished: 2027-01-01
superseded-by:
parent:
depends-on: []
touches: [core, storage, dbc, main]
---
# PLAN-6: Migration of 1.2.1 data

Every world saved by 1.2.1 loads in 2.0 with the same values. What must be moved, and how, is described in `docs/data-model.md` on the code branch; the numbers and keys follow `docs/record-rules.md` and `core/legacy`. The design is being made with the owner.

## Milestones
1. ✅ Design approved by the owner
2. ✅ Every definition field has a place, used or not: `formMagicData`, overlay scripts, categories, tags, menu names
3. ✅ A player's progress (mastery, colours) is kept apart from what they own
4. ✅ Player data per profile slot, behind a hook for profile control and management
5. ✅ Form wheel entries for DBC forms, and the selected DBC form
6. ✅ The number table and its option
7. ✅ Definition conversion, checked field by field on the 1.2.1 worlds (add a 1.2.1 world for any field they lack)
8. ✅ Player conversion with every profile slot, checked for references and counts
9. ✅ Damaged worlds, a second run changing nothing, the report of what stayed unresolved
10. ✅ Converted forms tried in the game (by the automated runs; by hand is in open-checks); `DECISIONS.md` and `record-rules.md` updated
11. ✅ Record forms draw each player's own form colours
12. ✅ Record forms resize the player's hitbox as the old forms do (asked by the owner 2027-01-01; C)
13. ✅ Record forms link mastery when a player's data is loaded, as 1.2.1 does (asked by the owner 2027-01-01; C)
14. ✅ The converter tried on a 1.2.1 world of the owner's, one it did not grow up with (asked by the owner 2027-01-01; C)

## Result, 2027-01-01
The owner's own 1.2.1 world converted with nothing skipped or unread and needed no code change (milestone 14, `agents/C.md`). Transforming it by keys or wheel and another player's view were not checked.

All of it is on `phase-6` (last merge `4c9860d3`, pushed). Nothing converts a real world by itself yet: only the fixtures call the conversion, on the 1.2.1 test worlds.

The owner closed the hand test for now: without editors, trying record forms means editing files. The converted world was checked by the automated runs only.

Still needed before records can replace the old system: editors, commands and script methods that write records; `ConditionForm` reading record state; NPCs and effects on records; without CustomNPC+ the built-in overlays and ki bar colour of record forms; mind of custom skills counted by DBC.

## Scope
Conversion code and the storage it needs. Not here: backup, first start and rollout (just before release); moving NPCs, ability conditions, effects and the script API to records (their own phases, each adding its conversion). Until then the old system stays as it is.

## Decided by the owner, 2026-12-31
- Write the conversion now, to find parity gaps early.
- Data is migrated cleanly and handled better than in 1.2.1, not copied in its old shape.
- Profile slots are handled by DBC, with hooks so CustomNPC+ or Scribe can take over, at least permissions.
- Legacy APIs get numbers for content made only in 2.0 too, under the old rules for numbers. An option controls it (default on), possibly a second one limiting it to migrated worlds (default on; may be overcomplicating).
- Player form colours get a place, designed better than 1.2.1's.
- `formMagicData` gets a place, though nothing uses it without CustomNPC+ or Scribe.
- Cleaning up `DBCData` belongs to a later cleanup phase, with the modern Java sweep.

## Design (approved by the owner 2026-12-31)
- **Progress apart from ownership:** a player file holds what is owned and, separately, data per record (mastery level, own colours). Removing or lacking a form no longer drops them.
- **Colours:** only the parts a player set (body, three body colours, fur, hair, eye), no `-1` for unset, keyed by record ID.
- **Unused data** (`formMagicData`, overlay scripts, categories, tags, menu names) is typed and saved, and read by nothing until its consumer exists.
- **Numbers:** one option, `migrated` (default), `always` or `never`, instead of two. Migrated records keep their old numbers in every mode.
- **Profiles:** a profile is not a record. A player's data (what they own, mastery, selections, wheel) is kept once per profile slot. DBC keeps the data of each slot. Control and management go through one hook, so CustomNPC+ or Scribe can take over all of it: which slot is active, listing, creating, switching, copying and deleting slots, and who may do each. CustomNPC+ is its first user. Without it, the other slots are kept but can't be chosen until something provides that.

## Items
The code branch of this phase is `phase-6`, off `phase-5`. Each letter works on its own branch and merges are MAIN's.

| Letter | Milestones | Branch | Files |
| --- | --- | --- | --- |
| A, definitions | 2, 6 | `p6/definitions` | the content records in `core` (form, overlay, aura, outline, skill), their codec and record store, `core/legacy`, the number table and its option |
| B, player data | 3, 4, 5 | `p6/player-data` | `core/player`, player files in `storage`, `hook/Hooks`, the form wheel, the profile wiring in `main` |
| C, conversion | 7, 8, 9 | `p6/conversion` | the conversion code and its tests; starts after A and B are merged |
| REVIEW | every commit | none | reads only |

Both may add to `core/AGENT.md`; keep it short, MAIN resolves it. Anything else both would touch: ask MAIN first.
