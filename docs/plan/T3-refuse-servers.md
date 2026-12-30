# T3 Refuse DBC servers without our mod

**Status:** Committed, final test run pending. `checkRemote` in `CustomNpcPlusDBC`, unit test `NetworkCheckTest`, and `release.sh` has the mix `noaddon`. The player sees Forge's own "Mod rejections" message.
**Depends on:** nothing
**Branch:** `phase-4`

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
