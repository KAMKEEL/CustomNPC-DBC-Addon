# 5A Resolver

**Status:** Not started. Nobody has taken it.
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
