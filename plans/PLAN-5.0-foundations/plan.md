---
id: PLAN-5.0
title: Foundations
status: finished
owner: somehussar
agent: unrecorded
created: 2026-12-29
started: 2026-12-29
finished: 2026-12-30
superseded-by:
parent: PLAN-5
depends-on: [PLAN-T6]
touches: [core, dbc]
---
# 5.0 Foundations

**Notes:** Done: reviewed by the owner on 2026-12-30.
**Depends on:** T6 and the owner's review
**Branch:** `p5/foundations`

## Milestones
1. ✅ Crystal trial
2. ✅ Packet interface
3. ✅ Contracts in core
4. ✅ Owner's review

## Goal
Contracts in place, so that 5A to 5D can be built without talking to each other. One owner; it blocks the rest of phase 5.

## Why
Parallel work needs agreed interfaces first.

## Where to look
- `docs/plan/crystal-assets.md`, `docs/record-rules.md`.
- `src/core/java/kamkeel/npcdbc/core/` and its `AGENT.md`; `src/dbc/java/kamkeel/npcdbc/network/` and its `AGENT.md`.
- `DBCPacketHandler.Instance`: about 123 uses in 43 files.

## Work
- **Crystal trial.** Does `CgAssetData` work on 1.7.10, in the client and a dedicated server: merge, list edits, value origin, undo, with a type of ours? If yes it is the resolver and `CgAssetYaml` the file format; if not, we write our own resolver and use JSON. Write the answer into `DECISIONS.md`.
- **Packet interface.** Code stops calling `DBCPacketHandler.Instance` directly. No behaviour change.
- **Contracts in `core`:** record, permanent ID, reference, resolver, record store, player store and sync, each with an in-memory version for tests.
- A short design note per item 5A to 5D in its file.

## Test
- Unit tests for the in-memory versions.
- `combat.sh` and `suite.sh`: identical to before.

## Done when
- Each of 5A to 5D can be built and unit tested against the contracts alone, and the owner has reviewed.

## Result
- Crystal trial: records are resolved by our own code (`DECISIONS.md`, `crystal-assets.md`).
- Packets are sent through `network/DBCNetwork` and `PacketSender`.
- Contracts: `core/record` and `core/player`, described in the core `AGENT.md`. `ContentKind` gained `OVERLAY`.
- Deleting records, with all three choices and deletion records, is in `RecordStore` already.
