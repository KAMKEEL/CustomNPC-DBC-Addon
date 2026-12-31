---
id: PLAN-5F1
title: Form rules
status: finished
owner: somehussar
agent: unrecorded
created: 2026-12-29
started: 2026-12-31
finished: 2026-12-31
superseded-by:
parent: PLAN-5
depends-on: [PLAN-5E2, PLAN-5E3]
touches: [core/form]
---
# 5F1 Form rules

**Notes:** Merged into `phase-5`; the owner reviews after 5F.
**Depends on:** 5E2, 5E3
**Branch:** `p5/form-rules`

## Milestones
1. ✅ Form record and maths
2. ✅ Numbers match the old code
3. ✅ Unit tests

## Goal
The form record and its maths, as pure code.

## Why
Numbers must match the old system before anything transforms.

## Where to look
- `src/main/java/kamkeel/npcdbc/data/form/`, `src/main/java/kamkeel/npcdbc/controllers/FormController.java`, `src/main/java/kamkeel/npcdbc/util/DBCUtils.java`, `src/main/java/kamkeel/npcdbc/data/PlayerDBCInfo.java`.
- `data-model.md`, the Forms section.

## Work
- Record, requirements, parent and child forms, stacking, multipliers, mastery.
- Record numbers from today's code first, then make the new code give the same.
- Scripts that reach into internal classes such as `DBCUtils` are unsupported; the public `api` package must not change.

## Test
- Unit tests against the recorded numbers.

## Done when
- The same inputs give the same numbers.

## Built
- `core/form/`: `RecordForm` and the maths in `FormMasteryRules`, `FormStats`, `FormUpkeep` and `FormTransitions`. The old form code calls the same functions, except `FormTransitions.stacked`: `TransformController.getStackForm` keeps its own loop, and `stacked` is for records (5F2a).
- The numbers were recorded from the old code with the fixtures mode `formnumbers`, and it gives the same tables with the old code calling `core`.

## Left to later items
- 5F2a: nothing reads a form record yet. `stateAfterAscend` is only unit tested, because 1.2.1 never keeps what it computes.
- 5F3: the need for a tail comes from the hair type (`ssj4`, `oozaru`).
- Phase 6: scripts can store NaN or infinite numbers in an old form, which a record refuses. A Kaioken multiplier that a record doesn't set means DBC's own.

## Found in 1.2.1 and kept
Each is for the owner to keep or fix.

- The DBC state an ascend sets is lost, because the update to the client reads the saved state again. The same happens to the SSJ4 reset on a descend that keeps a custom form.
- A form with a ki drain timer of 0 crashes the game when it drains.
- `FormMastery.setMulti`, which scripts call, lacks `break`s: setting damage negation also sets movement speed, tail cut chance, power point cost and destroyer ki damage.
- The form change event tests `currentForm != 1` where -1 means no form.
- A new form has `isUsingGlobal` off for Kaioken multipliers, one saved without that data has it on.
