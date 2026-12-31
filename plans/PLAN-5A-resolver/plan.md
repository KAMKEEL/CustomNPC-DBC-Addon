---
id: PLAN-5A
title: Resolver
status: finished
owner: somehussar
agent: unrecorded
created: 2026-12-29
started: 2026-12-30
finished: 2026-12-30
superseded-by:
parent: PLAN-5
depends-on: [PLAN-5.0]
touches: [core]
---
# 5A Resolver

**Notes:** Built and merged into `phase-5`. Reviewed (approved 2026-12-30).
**Depends on:** 5.0
**Branch:** `p5/resolver`

## Milestones
1. ✅ Inheritance, embedding and list edits
2. ✅ Deletion kinds
3. ✅ Unit tests

## Goal
Given records, answer every value: inherited, overridden or added.

## Why
Everything on top reads through this.

## Where to look
- `docs/record-rules.md`, `docs/plan/crystal-assets.md`, the contracts from 5.0.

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
