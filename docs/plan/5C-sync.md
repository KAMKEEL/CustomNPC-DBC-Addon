# 5C Sync

**Status:** Built and merged into `phase-5`. The owner reviews it with 5A to 5D.
**Depends on:** 5.0
**Branch:** `p5/sync`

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
- Nothing is sent until something starts `core/Content`, which is 5B.
- The dedicated server run compares records after join, change and delete (`SyncedRecords`).
