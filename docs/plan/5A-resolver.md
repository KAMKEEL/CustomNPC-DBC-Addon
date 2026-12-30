# 5A Resolver

**Status:** Built and merged into `phase-5`. The owner reviews it with 5B to 5D.
**Depends on:** 5.0
**Branch:** `p5/resolver`

## Goal
Given records, answer every value: inherited, overridden or added.

## Why
Everything on top reads through this.

## Where to look
- [`record-rules.md`](record-rules.md), [`crystal-assets.md`](crystal-assets.md), the contracts from 5.0.

## Work
- Parents, embedding, precedence, list edits, loop checks, the race check.
- Missing parents disable children. The three kinds of deletion and the deletion records.

## Test
- Unit tests only; no game needed. Cover every line of `record-rules.md`.

## Done when
- Every rule has a test.

## Result
- `core/record/InheritingResolver`, the server's through `Content.resolver()` once 5B starts it, the client's as `Content.CLIENT_RESOLVER`.
- `RecordStore` now also refuses loops through embedded records.
- The race check is a line in `problems`, on a value named `race`; 5F1 may move it.
- `OwnFieldsResolver` can be deleted once no item uses it.
