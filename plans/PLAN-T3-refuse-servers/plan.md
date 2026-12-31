---
id: PLAN-T3
title: Refuse DBC servers without our mod
status: finished
owner: somehussar
agent: unrecorded
created: 2026-12-29
started: 2026-12-29
finished: 2026-12-29
superseded-by:
parent: PLAN-4
depends-on: []
touches: [dbc]
---
# T3 Refuse DBC servers without our mod

**Notes:** Done, tested 2026-12-29. `checkRemote` in `CustomNpcPlusDBC`, unit test `NetworkCheckTest`, and `release.sh` has the mix `noaddon`. The player sees Forge's own "Mod rejections" message.
**Depends on:** nothing
**Branch:** `phase-4`

## Milestones
1. ✅ Refuse a DBC server without the mod
2. ✅ Changelog line
3. ✅ Tested with release.sh

## Goal
Joining a server that has DBC but not this mod shows a message instead of a crash.

## Why
DBC's config packet is then read with extra data of ours that the server never wrote. 1.2.1 does the same. The owner chose this fix.

## Where to look
- `src/dbc/java/kamkeel/npcdbc/CustomNpcPlusDBC.java`: add a `@NetworkCheckHandler`.
- It must still allow: a server without DBC (decide nothing new there), and a server with this mod of the same version, with or without CustomNPC+.
- Check how the handler replaces Forge's default version check, so two versions of our mod are still refused as before.

## Work
- Refuse a server whose mod list has DBC (`jinryuudragonblockc`; confirm the ID) but not `npcdbc`.
- Add a changelog line.

## Test
- `release.sh`: all four mixes behave as before.
- By hand or in a new mode of `obfgame.py`: a server with DBC and without our jar is refused with a readable message.

## Done when
- Both tests pass.
