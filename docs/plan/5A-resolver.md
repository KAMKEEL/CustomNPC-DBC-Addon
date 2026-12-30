# 5A Resolver

**Status:** In progress: Claude Code, since 2026-12-30.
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

## Design note (from 5.0)
- Implement `core/record/Resolver` over a `RecordSource`; it replaces `OwnFieldsResolver`. Nothing else should need to change.
- Also add the client's resolver, `Content.CLIENT_RESOLVER`, over `Content.CLIENT`: `Content.resolver()` is the server's.
- Fill a `Resolved.Node`: walk the parents up, then apply each record's `Fields` from the root down. `from` is the record that set the value.
- Embeds: resolve the target, then apply each layer's overrides root first (`Embed` says when earlier layers drop out). Detect loops through embeds.
- A missing parent or a parent loop: `enabled` false, with a line in `problems`. A missing embed target: leave the slot out and report it; the record stays enabled.
- The race check ("same race or none") is a `problems` line until 5F1 defines the race field.
- Deletion and deletion records are already in `RecordStore`; test them with your resolver: a record must resolve the same before and after its parent is deleted with `PROMOTE` or `TO_GRANDPARENT`, apart from `from`.
- A cache is yours to decide; `RecordSource.listen` tells you what changed, on the server and the client.
