# 5C Sync

**Status:** In progress: Claude Code (the client that did 5.0 and 5A), since 2026-12-30.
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

## Design note (from 5.0)
- On the server, implement `core/record/RecordReceiver` per player, or one for all: call `all(store.all())` on join, then `store.listen` it. The store is `core/Content.records()`, started by 5B.
- On the client, `Content.CLIENT`, fed by the packet handlers; screens and drawing read it through `Content.CLIENT_RESOLVER`, which 5A adds.
- A packet holds `RecordCodec.write`'s tree. Encoding it as bytes is yours; keep whole numbers and decimals apart.
- Send through `network/DBCNetwork` and register the packets as server only (`registerClientOnly`).
- Changes may arrive in any order; the mirror does not care.
