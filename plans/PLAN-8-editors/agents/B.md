# PLAN-8-B: what an editor needs from records (milestone 3)

## Where it stands, paused by the owner 2027-01-02
- Written, **not committed**: PLAN-8-REVIEW has not answered, so no commit has passed. Everything is uncommitted in `.claude/worktrees/p8-fields-009cb7` (branch `p8/fields`, still at `6f272a9b`). Milestone 3 stays unmarked.
- The three commits as patches, in MAIN's side-session notes folder: `B-1-edit-changes.patch` (reset, edit, remove, reorder a record's own changes), `B-2-races.patch` (race list and race looks), `B-3-field-descriptions.patch` (rows and `RecordCheck`).
- Full `./gradlew build` passed on all three together (unit tests, `standaloneTest`, `checkJar`). Commits 1 and 2 were never built alone: do that when committing. Nothing was run in the game.

## To resume
1. Get REVIEW's verdict, fix, commit the three in order, each built.
2. Send C (`p8/requests`) the hash of the `RecordCheck` commit; it connects it in `dbc/network/RecordRequests.run`, and already refuses only `problems(after)` minus `problems(before)`.

## Decided, and why
- `RecordCheck.problems(ContentRecord)` reads no store. Targets of references and embeds aren't checked.
- Limits are the old editors', narrowed to what reading keeps (outline size 5, not 10; kaioken size 0 to 5). `FieldDef` holds them; `Field` reading stays wider.
- A race removes a value by writing what an unset one reads as; no new value kind, so the file format is unchanged.
- Races are one text value of names (`races`) plus `anyRace`; 1.2.1's `race` counts while neither is set.
- Relied on from the plan's "Proposed": override entries naming races by name; the separate "Any race".
- The diff and three-way merge for save are C's.

## Traps
- An exhaustive `switch` expression over an enum fails `checkJar` (`MatchException` has no Java 8 stand-in): give it a `default`.
- `EntryChange` places by `after`: anything that drops a placed change must move what was placed behind it (`Fields.Builder.resetEntry`).

## Not done
- Race looks are read only; drawing, sizing and upkeep (`FormUpkeepHandler`, `PlayerForms` tail rule) still use `appearance()`. Needs a work item.
- For D: a child record currently inherits its parent's `name` and `menuName`, which the trial's comment assumes it doesn't for forms.

## What CrystalGUI or CrystalGraphics could own (asked 2027-01-02, owner: CrystalGraphics may add what we need)
None of my code calls Crystal. I did not search Crystal's current source for this, and did not open its `CLAUDE.md` / `AGENTS.md`: "overlaps" below rests on our own notes (`docs/plan/crystal-assets.md`, tried 2026-12-29, and `agents/A.md`). Check before building or dropping anything. Paths are under `src/core/java/kamkeel/npcdbc/core`, uncommitted in `p8/fields`.

| Ours | Where | What of Crystal's could own it |
| --- | --- | --- |
| Description of each field: label, category, group, control, limits, options, list entry rows | `record/FieldDef`, `<Kind>Defs` | CrystalGUI's `ConfigDescriptor` and configurator |
| `Field` telling its type and default | `record/Field` | `CgType` and defaults of `com.crystalgraphics.asset` |
| Checking values against type, limits and options; whole numbers (Crystal's `integral` lets a typed fraction through) | `record/RecordCheck` | Constraints on `ConfigDescriptor` or `CgType` |
| Reset to inherited, and editing or removing a list entry, on a record's own changes | `record/Fields.Builder` | `CgAssetData`'s edits, which also return their inverse (we have no undo) |
| Reordering an inherited list, moving only what moved | `Fields.Builder.orderEntries` | `CgAssetData`, which threw "keeps its parent's place" when tried |
| Variants laid over the resolved values (race looks), a value or embed taken away | `form/RecordForm.raceLooks`, `record/RecordValues.over`, `record/Resolved.Node` | `CgAssetData`'s inline `children` and `remove` |
| Multiselect kept as text with commas (races, disabled overlay types, face parts) | `FieldDef.Control.RACES` and `NAMES` | A set-valued type and its control |
| Colour that may be none (-1), without alpha | `FieldDef.Control.COLOR`, `RecordCheck` | Colour picker (already asked for in `agents/A.md`) |
| Costs per level as `name.1` to `name.10` | `FieldDef.Control.COSTS` | Array control with a label and an origin per entry (in `agents/A.md`) |

What `crystal-assets.md` found missing, which Crystal would have to add before it could replace the record side: a record's permanent ID apart from its path, one record embedded in another with overrides, deleting a parent, moving an inherited entry, and a lost inherited entry reported rather than failing or turning into a new one. `DECISIONS.md` has us resolving records ourselves.

## REVIEW's verdict, arrived while paused (2027-01-02): to fix on resume
This replaces "REVIEW has not answered" above. Nothing was fixed or rebuilt.
1. **Fix before commit 1,** `Fields.Builder.collapse`: a REMOVE followed by an ADD of the same ID folds into the ADD and loses the removal. IDs are reused by attributes and tags. With a parent entry `a`: remove, add, edit gives "already has the entry a" and loses the value; remove, add, remove brings the inherited one back. Keep the REMOVE when an ADD follows (`resetEntry` drops both, `removeEntry` of the re-added one keeps the REMOVE; `orderEntries` collapses too), and let the random test re-add removed IDs.
2. **Fix before commit 2:** `FormUpkeepHandler` (about line 114) and `PlayerForms.tailCutChance` (about 262) still ask the general look for the tail while `FormBook` asks the race's. Use `appearance(data.Race)`, or call it a known bug in `core/AGENT.md`. Both files are in `dbc`: ask MAIN.
3. Minor, commit 2: a child's own `race` under a parent with `races` is ignored without a problem, and "a parent has the same race or none" is checked only on `race`. Say so in `core/AGENT.md`.
4. Minor, commit 3: `RecordCheck` also refuses a child's EDIT of an inherited race entry that only overrides its embed, which resolves fine. Flag ADD only, or document it.

Not mine: in C's `RecordMerge`, about 1% of merges without a conflict end with "no longer has the entry X to place Y behind" (the entry only lands elsewhere).
