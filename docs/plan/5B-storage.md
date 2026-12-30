# 5B Storage

**Status:** Not started. Nobody has taken it.
**Depends on:** 5.0
**Branch:** `p5/storage`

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
