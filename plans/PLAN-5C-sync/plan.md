---
id: PLAN-5C
title: Sync
status: finished
owner: somehussar
agent: unrecorded
created: 2026-12-29
started: 2026-12-30
finished: 2026-12-30
superseded-by:
parent: PLAN-5
depends-on: [PLAN-5.0]
touches: [dbc/network]
---
# 5C Sync

**Notes:** Built and merged into `phase-5`. Reviewed (approved 2026-12-30).
**Depends on:** 5.0
**Branch:** `p5/sync`

## Milestones
1. ✅ Records sent on join, change and delete
2. ✅ Dedicated server comparison

## Goal
Clients hold the same records as the server.

## Why
Screens and drawing run on the client.

## Where to look
- `src/dbc/java/kamkeel/npcdbc/network/AGENT.md`: what the server may trust and the size limits.
- The sync contract from 5.0.

## Work
- All records on join, changes after that, removal on delete.
- Server to client only. The server takes nothing a client sends about records.

## Test
- Unit tests for splitting and joining.
- A dedicated server run that compares both sides, as the `SYNC` lines of `suite.sh` do today.

## Done when
- Both sides list the same records after join, change and delete.

## Result
- `network/RecordSync` and `RecordsPacket`, content encoded by `core/record/RecordMessages`; see the network `AGENT.md`.
- The stores come from 5B; checked together with it on 2026-12-30.
- The dedicated server run compares records after join, change and delete (`SyncedRecords`).
