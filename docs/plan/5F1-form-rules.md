# 5F1 Form rules

**Status:** Not started. Nobody has taken it.
**Depends on:** 5E2, 5E3
**Branch:** `p5/form-rules`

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
