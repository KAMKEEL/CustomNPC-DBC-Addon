---
id: PLAN-5B
title: Storage
status: finished
owner: somehussar
agent: unrecorded
created: 2026-12-29
started: 2026-12-30
finished: 2026-12-30
superseded-by:
parent: PLAN-5
depends-on: [PLAN-5.0]
touches: [storage]
---
# 5B Storage

**Notes:** Built and checked by Claude Code on 2026-12-30, merged into `phase-5`, reviewed (approved 2026-12-30).
**Depends on:** 5.0
**Branch:** `p5/storage`

## Milestones
1. ✅ Record and player files
2. ✅ Safe writes, backups, damaged files
3. ✅ Unit and world tests

## Goal
Records and player data survive on disk.

## Why
Player data goes into our own file, behind an interface Scribe can take over.

## Where to look
- The store contracts from 5.0; `data-model.md` for how 1.2.1 lays data out (nothing of it is read or changed here).

## Work
- Record files under the world's `npcdbc/` folder, one file per player.
- Safe writes with backups; reload.
- A broken file is reported, never overwritten or deleted.
- Player data keeps what the file holds about records that are missing right now.

## Test
- Unit tests with temporary folders, including truncated and broken files.
- A world with and without the new files: all old files stay byte for byte. `worldtest.sh` only compares `customnpcs/` between its own runs, so add the player and level files.

## Done when
- Write, restart, read gives the same values; damaged files cost nothing else.

## From 5C (sync)
- Start a new store for each server, before players join, and reload it with `unload` and `load`. `network/RecordSync` listens to a store from the first join, so a second `Content.start` while players are online reaches nobody.
- The fixtures' `SyncedRecords` puts `fx_` records into whatever store the dedicated test server has; with your store they are saved into that test world.

## Design note (from 5.0)
- Records: extend `core/record/RecordStore`, override `save`, `erase` and `saveDeletion`, and read with `load` and `restoreDeletion`, deletions first. `load` throws for a record that breaks a rule or has an ID that is loaded already (a copied file): report it and leave its file alone. A reload is `unload` for all, then `load`.
- A deletion file holds the whole `Deletion`: write its `fields` through a `ContentRecord` and `RecordCodec`.
- This item owns the live objects: call `core/Content.start` when a server starts with `new InheritingResolver(store)`, made before anything else listens to the store, and `stop` when it stops.
- A file holds `RecordCodec.write`'s tree as JSON. Reading with Gson's defaults turns every number into a Double: read numbers yourself so that whole ones arrive as Long.
- File names are yours; `ResourceKey` is safe as a path below its kind's folder.
- Players: implement `core/player/PlayerStore`, keyed by the player's UUID. Its contract: hand out copies, drop deleted records (`PlayerRecords.forget`), keep missing ones.
- The interface to Minecraft (world folder, save and load events) goes in `dbc`; the file code can stay in `core` with a plain `java.io.File`, and is then unit testable.

## Result
- `storage/FileRecordStore`, `FilePlayerStore` and `WorldStorage` in `core`, described in the storage `src/core/java/kamkeel/npcdbc/storage/AGENT.md`. `core/player/PlayerCodec` is the player file's content.
- Stores start, with 5A's `InheritingResolver`, when a server starts and stop when it has stopped.
- 18 unit tests in `StorageTest`. `worldtest.sh` passed on 2026-12-30: no item differences, the `npcdbc/` files unchanged, the damaged one reported. Old game and CustomNPC+ files change as the game rewrites them; that storage leaves them alone is not shown byte for byte.

## Left for later
- `WorldStorage.reload` has no command yet (5E1).
- `PlayerStore.save` can throw (damaged file, full disk): whoever saves for a player handles it.
- Not tested: Linux. 5C's dedicated server run saves, changes and deletes records in the file store, but reads nothing back after a restart.
